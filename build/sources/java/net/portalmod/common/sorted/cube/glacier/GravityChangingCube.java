package net.portalmod.common.sorted.cube.glacier;

import net.glacier.GlacierConfig;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

/** PortalMod cube copy with Glacier gravity-direction behavior added. */
public class GravityChangingCube extends Cube {
    private static final double CONTACT_GRAVITY_STRENGTH = 0.12D;
    private static final double SUCTION_GRAVITY_STRENGTH = 0.22D;
    private static final double DROPPER_EXIT_SPEED = -0.34D;
    private static final int DROPPER_EXIT_TICKS = 8;
    private static final int DROPPER_EXIT_SCAN_DISTANCE = 3;
    private static final int DROPPER_EXIT_RETRIGGER_COOLDOWN_TICKS = 45;
    private static final double MAX_GRAVITY_SPEED = 1.35D;
    private static final double SURFACE_SCAN_DISTANCE = 5.0D;
    private static final double WALL_STOP_NORMAL_EPSILON = 0.015D;

    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_WHITELIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity_whitelist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_BLACKLIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity_blacklist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_NESTED_WHITELIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity/whitelist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_NESTED_BLACKLIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity/blacklist");

    private Direction gravityDirection = Direction.DOWN;
    private int dropperExitTicks = 0;
    private int dropperExitCooldownTicks = 0;

    public GravityChangingCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        this.setNoGravity(true);
    }

    @Override
    public void tick() {
        if (IcePickConfig.isFunctionalityDisabled(this)) {
            this.setNoGravity(false);
            this.gravityDirection = Direction.DOWN;
            this.dropperExitTicks = 0;
            super.tick();
            return;
        }

        this.setNoGravity(true);
        super.tick();
        this.setNoGravity(true);

        /* Keep the visual gravity direction updated even while the cube is being held by PortalMod's pickup system. */
        this.updateVisualGravityDirection();

        if (!this.isFizzling() && !this.isPassenger()) {
            if (this.dropperExitCooldownTicks > 0) {
                this.dropperExitCooldownTicks--;
            }

            /* Cube dropper escape must be a one-shot nudge, not a state that refreshes every tick while the cube remains under the dropper. */
            if (this.dropperExitTicks <= 0
                    && this.dropperExitCooldownTicks <= 0
                    && this.isActuallyExitingCubeDropper()) {
                this.dropperExitTicks = DROPPER_EXIT_TICKS;
                this.dropperExitCooldownTicks = DROPPER_EXIT_RETRIGGER_COOLDOWN_TICKS;
            }

            if (this.dropperExitTicks > 0) {
                this.dropperExitTicks--;
                this.gravityDirection = Direction.DOWN;
                this.fallDistance = 0.0F;

                Vector3d motion = this.getDeltaMovement();
                double y = Math.min(motion.y, DROPPER_EXIT_SPEED);
                this.setDeltaMovement(motion.x * 0.15D, y, motion.z * 0.15D);
                return;
            }

            if (this.isTouchingSurface()) {
                this.fallDistance = 0.0F;
                this.setDeltaMovement(Vector3d.ZERO);
                return;
            }

            Direction nearbySurface = this.findNearestSolidSurfaceDirection();
            boolean activelySucking = nearbySurface != null;

            if (activelySucking) {
                this.gravityDirection = nearbySurface;
                this.fallDistance = 0.0F;
            } else if (this.isOnGround()) {
                this.gravityDirection = Direction.DOWN;
            }

            Vector3d normal = Vector3d.atLowerCornerOf(this.gravityDirection.getNormal());
            double strength = activelySucking ? SUCTION_GRAVITY_STRENGTH : CONTACT_GRAVITY_STRENGTH;
            Vector3d motion = this.getDeltaMovement().add(normal.scale(strength));

            if (motion.length() > MAX_GRAVITY_SPEED) {
                motion = motion.normalize().scale(MAX_GRAVITY_SPEED);
            }

            this.setDeltaMovement(motion);
            this.fallDistance = 0.0F;
        }
    }


    /** Updates the direction used by the renderer without applying movement. */
    private void updateVisualGravityDirection() {
        if (this.isFizzling()) {
            return;
        }

        Direction nearbySurface = this.findNearestSolidSurfaceDirection();

        if (nearbySurface != null) {
            this.gravityDirection = nearbySurface;
            return;
        }

        if (this.isOnGround()) {
            this.gravityDirection = Direction.DOWN;
        }
    }

    /** When the gravity cube reaches a wall/floor/ceiling, stop immediately. */
    private boolean isTouchingSurface() {
        if (this.horizontalCollision || this.verticalCollision || this.isOnGround()) {
            return true;
        }

        Direction current = this.gravityDirection;
        Vector3d normal = Vector3d.atLowerCornerOf(current.getNormal());
        AxisAlignedBB probe = this.getBoundingBox().move(normal.scale(WALL_STOP_NORMAL_EPSILON));
        return !this.level.noCollision(this, probe);
    }

    /** Cube droppers only need a short forced-down escape when the cube is actually being ejected through the dropper chute. */
    private boolean isActuallyExitingCubeDropper() {
        if (this.isOnGround() || this.horizontalCollision) {
            return false;
        }

        Vector3d motion = this.getDeltaMovement();
        if (motion.y > 0.08D) {
            return false;
        }

        AxisAlignedBB box = this.getBoundingBox();
        double centerX = (box.minX + box.maxX) * 0.5D;
        double centerZ = (box.minZ + box.maxZ) * 0.5D;
        int columnX = MathHelper.floor(centerX);
        int columnZ = MathHelper.floor(centerZ);
        BlockPos base = this.blockPosition();

        for (int y = 1; y <= DROPPER_EXIT_SCAN_DISTANCE; y++) {
            BlockPos pos = new BlockPos(columnX, base.getY() + y, columnZ);
            if (isCubeDropperBlock(this.level.getBlockState(pos))) {
                return true;
            }
        }

        return false;
    }

    private boolean isCubeDropperBlock(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        /* Config/datapack immunity: if a block is listed/tagged here, Gravity Changing Cubes ignore it as a gravity-direction target. */
        if (GlacierConfig.isGravityChangeImmunityBlacklisted(id)
                || isGravityChangeImmunityDatapackBlacklisted(state)) {
            return false;
        }

        if (GlacierConfig.isGravityChangeImmunityWhitelisted(id)
                || isGravityChangeImmunityDatapackWhitelisted(state)) {
            return true;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();
        return isPortalModNamespace(namespace) && (path.contains("cube_dropper") || path.contains("dropper"));
    }

    /** Blocks the gravity cube should ignore as suction/pull targets. */
    private boolean isGravityPullBlacklistedBlock(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        /* Flip gravity_change_immunity list behavior back to the tag names. */
        if (GlacierConfig.isGravityChangeImmunityBlacklisted(id)
                || isGravityChangeImmunityDatapackBlacklisted(state)) {
            return false;
        }

        if (GlacierConfig.isGravityChangeImmunityWhitelisted(id)
                || isGravityChangeImmunityDatapackWhitelisted(state)) {
            return true;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();

        // PortalMod cube droppers only.
        if (isPortalModNamespace(namespace) && (path.contains("cube_dropper") || path.contains("dropper"))) {
            return true;
        }

        // All platform beams.
        if (path.contains("platform_beam") || (path.contains("platform") && path.contains("beam"))) {
            return true;
        }

        // All frame blocks/pieces from PortalMod-style mods.
        if (path.contains("frame")) {
            return true;
        }

        return false;
    }

    private boolean isGravityChangeImmunityDatapackWhitelisted(BlockState state) {
        return hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_WHITELIST_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_NESTED_WHITELIST_TAG);
    }

    private boolean isGravityChangeImmunityDatapackBlacklisted(BlockState state) {
        return hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_BLACKLIST_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_NESTED_BLACKLIST_TAG);
    }

    private boolean hasBlockTag(BlockState state, ResourceLocation tagId) {
        if (state == null || state.getBlock() == null || tagId == null) {
            return false;
        }

        try {
            ITag<net.minecraft.block.Block> tag = BlockTags.getAllTags().getTag(tagId);
            return tag != null && tag.contains(state.getBlock());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isPortalModNamespace(String namespace) {
        return namespace != null && namespace.contains("portal");
    }

    /** Ray-cast from the cube center in each of the six directions and choose the closest hit. */
    private Direction findNearestSolidSurfaceDirection() {
        Vector3d center = this.getBoundingBox().getCenter();
        Direction closestDirection = null;
        double closestDistanceSq = SURFACE_SCAN_DISTANCE * SURFACE_SCAN_DISTANCE + 0.0001D;

        for (Direction direction : Direction.values()) {
            Vector3d normal = Vector3d.atLowerCornerOf(direction.getNormal());
            Vector3d end = center.add(normal.scale(SURFACE_SCAN_DISTANCE));

            BlockRayTraceResult result = this.level.clip(new RayTraceContext(
                    center,
                    end,
                    RayTraceContext.BlockMode.COLLIDER,
                    RayTraceContext.FluidMode.NONE,
                    this
            ));

            if (result.getType() == RayTraceResult.Type.BLOCK) {
                BlockState hitState = this.level.getBlockState(result.getBlockPos());

                // Blacklisted PortalMod test-chamber pieces should never become gravity suction targets.
                if (isGravityPullBlacklistedBlock(hitState)) {
                    continue;
                }

                double distanceSq = center.distanceToSqr(result.getLocation());
                if (distanceSq < closestDistanceSq) {
                    closestDistanceSq = distanceSq;
                    closestDirection = direction;
                }
            }
        }

        return closestDirection;
    }

    public Direction getGravityDirection() {
        return this.gravityDirection == null ? Direction.DOWN : this.gravityDirection;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.GRAVITY_CHANGING_CUBE.get());
    }
}
