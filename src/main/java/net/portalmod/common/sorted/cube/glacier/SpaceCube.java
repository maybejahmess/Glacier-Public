package net.portalmod.common.sorted.cube.glacier;

import net.glacier.common.CubeBuoyancyState;
import net.glacier.compat.ZeroGravityLinearMotionBridge;
import net.glacier.init.ItemInit;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.IcePickConfig;
import net.glacier.util.PortalGunThrowState;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.portal.ITeleportable2;
import net.portalmod.common.sorted.gel.RepulsionGelBlock;
import net.portalmod.common.sorted.gel.AbstractGelBlock;

/** PortalMod cube copy with Glacier zero-drag behavior added. */
public class SpaceCube extends Cube {
    private static final double DROPPER_DOWNFORCE = 0.180D;
    private static final double DROPPER_EXIT_SPEED = -0.240D;
    private static final int PORTAL_MOMENTUM_GRACE_TICKS = 14;
    private static final double PORTAL_MIN_EXIT_SPEED = 0.22D;
    private static final double PORTAL_PUSH_OUT_SPEED = 0.24D;
    private static final double REPULSION_GEL_SCAN_INFLATE = 0.35D;
    private static final double REPULSION_GEL_SHAPE_TOUCH_EPSILON = 0.10D;

    private int portalMomentumGraceTicks = 0;
    private Vector3d lastNonZeroMotion = Vector3d.ZERO;
    private BlockPos lastPortalPos = null;

    public SpaceCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        this.setNoGravity(true);
        ResourceLocation id = entityType.getRegistryName();
        if (id != null && id.getPath().contains("space_cube")) {
            IcePickConfig.setFlag(this, IcePickConfig.ZERO_GRAVITY, true);
        }
    }

    /** Subclasses such as Copy Cube can temporarily bypass Space Cube physics while still reusing OrbitCube's controller implementation. */
    protected boolean useSpaceCubePhysics() {
        return IcePickConfig.isZeroGravity(this);
    }

    /** Exposes the active native Space-Cube profile to the Ice Pick physics hook. */
    public final boolean hasNativeSpaceCubePhysics() {
        return useSpaceCubePhysics();
    }

    @Override
    public void tick() {
        if (!useSpaceCubePhysics()) {
            this.setNoGravity(IcePickConfig.isZeroGravity(this));
            super.tick();
            return;
        }

        IcePickConfig.enforceZeroGravityPhysics(this);

        Vector3d preTickMotion = ZeroGravityInertiaState.prepare(this, this.getDeltaMovement());
        if (!preTickMotion.equals(this.getDeltaMovement())) {
            this.setDeltaMovement(preTickMotion);
        }
        this.setOnGround(false);
        if (preTickMotion.lengthSqr() > 0.0004D) {
            this.lastNonZeroMotion = preTickMotion;
        }

        boolean nearPortalBeforeTick = isInsideOrNearPortal();

        // Only push a stocked Space/Orbit Cube out while the actual PortalMod Cube Dropper chamber is open.
        if (!this.isFizzling() && !this.isPassenger()
                && CubeDropperStateHelper.isInsideOpenDropper(this)) {
            if (preTickMotion.y > DROPPER_EXIT_SPEED) {
                preTickMotion = new Vector3d(
                        preTickMotion.x,
                        Math.min(preTickMotion.y - DROPPER_DOWNFORCE, DROPPER_EXIT_SPEED),
                        preTickMotion.z);
                this.setDeltaMovement(preTickMotion);
                ZeroGravityInertiaState.commit(this, preTickMotion);
                this.lastNonZeroMotion = preTickMotion;
            }
        }

        ZeroGravityLinearMotionBridge.begin(this, preTickMotion);
        try {
            super.tick();
        } finally {
            ZeroGravityLinearMotionBridge.end(this);
        }

        IcePickConfig.enforceZeroGravityPhysics(this);

        // Cube#tick has already run Glacier's fluid controller.
        if (this instanceof CubeBuoyancyState
                && ((CubeBuoyancyState)this).glacier$isBuoyancyActiveThisTick()) {
            ZeroGravityInertiaState.commit(this, this.getDeltaMovement());
            this.hasImpulse = true;
            return;
        }

        if (this.isFizzling() || this.isPassenger()) {
            ZeroGravityInertiaState.clear(this);
            return;
        }

        Vector3d postTickMotion = this.getDeltaMovement();

        // Native Space/Orbit physics normally stop a Cube whenever the release frame still reports floor contact.
        if (PortalGunThrowState.applyFreshMotion(this, postTickMotion)) {
            this.lastNonZeroMotion = this.getDeltaMovement();
            ZeroGravityInertiaState.commit(this, this.getDeltaMovement());
            return;
        }

        // PortalMod already performs the correct portal-to-portal velocity transform inside PortalEntity.teleportVector(...).
        if (((ITeleportable2)this).hasJustUsedPortal()) {
            Vector3d transformedMotion = postTickMotion.lengthSqr() > 0.0004D ? postTickMotion : this.lastNonZeroMotion;
            this.setDeltaMovement(transformedMotion);
            ZeroGravityInertiaState.commit(this, transformedMotion);
            this.lastNonZeroMotion = transformedMotion;
            this.portalMomentumGraceTicks = PORTAL_MOMENTUM_GRACE_TICKS;
            this.hasImpulse = true;
            return;
        }

        boolean nearPortalAfterTick = isInsideOrNearPortal();
        if (nearPortalBeforeTick || nearPortalAfterTick || this.portalMomentumGraceTicks > 0) {
            preservePortalMomentum(postTickMotion, nearPortalBeforeTick || nearPortalAfterTick);
            ZeroGravityInertiaState.commit(this, this.getDeltaMovement());
            return;
        }

        // Check real PortalMod RepulsionGelBlock contact before the normal SpaceCube collision cleanup has a chance to zero velocity.
        if (this.tryBounceOffRepulsionGel(preTickMotion, postTickMotion)) {
            return;
        }

        if (this.horizontalCollision || this.verticalCollision) {
            // Keep every unblocked component.
            Vector3d preserved = PortalGunThrowState.resolvePersistentMotion(
                    this, preTickMotion, postTickMotion);
            this.setDeltaMovement(preserved);
            ZeroGravityInertiaState.commit(this, preserved);
            if (preserved.lengthSqr() > 0.0004D) this.lastNonZeroMotion = preserved;
            this.hasImpulse = true;
        } else {
            // Open air: persistent zero-gravity inertia is authoritative until an interaction changes it.
            this.setDeltaMovement(preTickMotion);
            ZeroGravityInertiaState.commit(this, preTickMotion);
        }
    }

    /** Space cubes keep their momentum on PortalMod blue repulsion gel. */
    private boolean tryBounceOffRepulsionGel(Vector3d preTickMotion, Vector3d postTickMotion) {
        if (IcePickConfig.ignoresGels(this)) return false;
        if (this.level == null) {
            return false;
        }

        Vector3d incoming = preTickMotion;
        if (incoming.lengthSqr() < 0.0004D) {
            incoming = this.lastNonZeroMotion.lengthSqr() > 0.0004D ? this.lastNonZeroMotion : postTickMotion;
        }

        if (incoming.lengthSqr() < 0.0004D) {
            return false;
        }

        Direction normal = this.findPortalModRepulsionGelBounceNormal(incoming);
        if (normal == null) {
            return false;
        }

        // Exact reflection: same speed in, same speed out.
        Vector3d reflected = reflectVelocity(incoming, normal);
        if (reflected.lengthSqr() < 0.0004D) {
            return false;
        }

        this.setDeltaMovement(reflected);
        ZeroGravityInertiaState.commit(this, reflected);
        this.lastNonZeroMotion = reflected;
        this.fallDistance = 0.0F;
        this.hasImpulse = true;

        // Use PortalMod's own gel bounce sound.
        RepulsionGelBlock.playBounceSound(this);
        return true;
    }

    private Vector3d reflectVelocity(Vector3d velocity, Direction normalDirection) {
        Vector3d normal = Vector3d.atLowerCornerOf(normalDirection.getNormal());
        double dot = velocity.dot(normal);

        // Already moving away from the gel side; do not bounce again.
        if (dot >= -0.001D) {
            return Vector3d.ZERO;
        }

        return velocity.subtract(normal.scale(2.0D * dot));
    }

    private Direction findPortalModRepulsionGelBounceNormal(Vector3d incoming) {
        AxisAlignedBB currentBox = this.getBoundingBox().inflate(REPULSION_GEL_SHAPE_TOUCH_EPSILON);
        AxisAlignedBB travelBox = this.getBoundingBox()
                .expandTowards(incoming.normalize().scale(REPULSION_GEL_SCAN_INFLATE))
                .inflate(REPULSION_GEL_SCAN_INFLATE);

        int minX = MathHelper.floor(travelBox.minX);
        int minY = MathHelper.floor(travelBox.minY);
        int minZ = MathHelper.floor(travelBox.minZ);
        int maxX = MathHelper.floor(travelBox.maxX);
        int maxY = MathHelper.floor(travelBox.maxY);
        int maxZ = MathHelper.floor(travelBox.maxZ);

        Direction bestNormal = null;
        double bestScore = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState state = this.level.getBlockState(pos);
            if (!(state.getBlock() instanceof RepulsionGelBlock)) {
                continue;
            }

            for (Direction gelSide : Direction.values()) {
                if (!state.hasProperty(AbstractGelBlock.STATES.get(gelSide)) || !state.getValue(AbstractGelBlock.STATES.get(gelSide))) {
                    continue;
                }

                Direction normal = gelSide.getOpposite();
                Vector3d normalVector = Vector3d.atLowerCornerOf(normal.getNormal());

                // Only bounce from gel the cube is moving into.
                if (incoming.dot(normalVector) >= -0.001D) {
                    continue;
                }

                VoxelShape sideShape = AbstractGelBlock.SHAPES.get(gelSide).getShape().move(pos.getX(), pos.getY(), pos.getZ());
                if (!shapeTouchesBox(sideShape, currentBox) && !shapeTouchesBox(sideShape, travelBox)) {
                    continue;
                }

                double score = this.getBoundingBox().getCenter().distanceToSqr(
                        pos.getX() + 0.5D,
                        pos.getY() + 0.5D,
                        pos.getZ() + 0.5D
                );

                if (score < bestScore) {
                    bestScore = score;
                    bestNormal = normal;
                }
            }
        }

        return bestNormal;
    }

    private boolean shapeTouchesBox(VoxelShape shape, AxisAlignedBB box) {
        for (AxisAlignedBB shapeBox : shape.toAabbs()) {
            if (shapeBox.inflate(REPULSION_GEL_SHAPE_TOUCH_EPSILON).intersects(box)) {
                return true;
            }
        }
        return false;
    }

    private void preservePortalMomentum(Vector3d postTickMotion, boolean currentlyNearPortal) {
        Vector3d motion = postTickMotion.lengthSqr() > 0.0004D ? postTickMotion : this.getDeltaMovement();

        if (motion.lengthSqr() < 0.0004D && this.lastNonZeroMotion.lengthSqr() > 0.0004D) {
            motion = this.lastNonZeroMotion;
        }

        if (currentlyNearPortal) {
            this.portalMomentumGraceTicks = PORTAL_MOMENTUM_GRACE_TICKS;
        } else if (this.portalMomentumGraceTicks > 0) {
            this.portalMomentumGraceTicks--;
        }

        // During the short portal grace window, preserve PortalMod's transformed velocity and stop SpaceCube's no-drag collision cleanup from.
        this.setDeltaMovement(motion);
        this.lastNonZeroMotion = motion;
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
    }

    private Direction getNearestPortalFacing() {
        if (this.level == null) {
            return null;
        }

        BlockPos center = this.blockPosition();
        Direction fallback = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            ResourceLocation id = state.getBlock().getRegistryName();
            if (id == null || !id.getPath().contains("portal")) {
                continue;
            }

            double distance = pos.distSqr(center);
            if (distance < bestDistance) {
                bestDistance = distance;
                this.lastPortalPos = pos.immutable();
                fallback = getPortalFacingFromState(state);
            }
        }

        return fallback;
    }

    private Direction getPortalFacingFromState(BlockState state) {
        if (state.hasProperty(net.minecraft.state.properties.BlockStateProperties.FACING)) {
            return state.getValue(net.minecraft.state.properties.BlockStateProperties.FACING);
        }
        if (state.hasProperty(net.minecraft.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(net.minecraft.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        }
        return null;
    }

    private boolean isInsideOrNearPortal() {
        if (this.level == null) {
            return false;
        }

        BlockPos center = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            ResourceLocation id = state.getBlock().getRegistryName();
            if (id != null && id.getPath().contains("portal")) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.SPACE_CUBE.get());
    }
}
