package net.portalmod.common.sorted.cube.glacier;

import net.glacier.compat.PehkuiCompat;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public abstract class AbstractResizeCube extends Cube {
    private static final double MAX_RESIZE_RAY_DISTANCE = 64.0D;

    // Higher = faster response; snap threshold below handles micro-jitter.
    private static final float SCALE_LERP = 0.35F;

    // Keep Pehkui delay low so resizing responds quickly.
    private static final int PEHKUI_TICK_DELAY = 1;

    // PortalMod's normal cube hold distance is about 1.5 blocks.
    private static final double BASE_HOLD_DISTANCE = 1.5D;
    private static final double NORMAL_CUBE_RADIUS = 0.4D;

    // BUGGY resize safety: when the cube grows near the floor, keep its scaled hitbox from being pushed down into solid collision blocks.
    private static final double GROUND_SAFETY_CLEARANCE = 0.02D;

    // Wall/ceiling safety: after the resize cube grows or its held offset changes.
    private static final double SOLID_SAFETY_CLEARANCE = 0.02D;
    private static final int SOLID_COLLISION_RESOLVE_ITERATIONS = 4;

    private float storedScale;
    private boolean initializedScale = false;

    private boolean grabInitialized = false;
    private double grabDistance = 4.0D;
    private float grabScale = 1.0F;

    public AbstractResizeCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        this.storedScale = getDefaultScale();
    }

    protected abstract float getMinimumScale();
    protected abstract float getDefaultScale();
    protected abstract float getMaximumScale();

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide || this.isFizzling()) return;
        if (!PehkuiCompat.isLoaded()) return;

        if (IcePickConfig.isFunctionalityDisabled(this)) {
            this.grabInitialized = false;
            float currentScale = PehkuiCompat.getScale(this, this.storedScale);
            if (!this.initializedScale || Math.abs(currentScale - getDefaultScale()) > 0.001F) {
                applyScale(getDefaultScale(), 0);
                keepHitboxAboveGround();
                keepHitboxOutOfSolidCollision();
            }
            this.initializedScale = true;
            return;
        }

        if (!initializedScale) {
            applyScale(this.storedScale, 0);
            initializedScale = true;
        }

        updateGravityMotionScale();

        if (this.isPassenger() && this.getVehicle() instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) this.getVehicle();

            if (!grabInitialized) {
                // Superliminal-style rule: On pickup, do not resize immediately.
                this.grabScale = PehkuiCompat.getScale(this, this.storedScale);
                this.grabScale = clamp(this.grabScale, getMinimumScale(), getMaximumScale());
                this.grabDistance = Math.max(0.25D, getLookDistance(player));
                this.grabInitialized = true;
                applyScale(this.grabScale, 0);
                keepHitboxAboveGround();
                keepHitboxOutOfSolidCollision();
                syncHeldOffset(player, this.grabScale);
                return;
            }

            double currentDistance = Math.max(0.25D, getLookDistance(player));
            float targetScale = (float) (this.grabScale * (currentDistance / this.grabDistance));
            targetScale = clamp(targetScale, getMinimumScale(), getMaximumScale());

            float currentScale = PehkuiCompat.getScale(this, this.storedScale);
            float nextScale = lerp(currentScale, targetScale, SCALE_LERP);

            // Snap when very close to prevent endless micro-jitter.
            if (Math.abs(nextScale - targetScale) < 0.003F) {
                nextScale = targetScale;
            }

            applyScale(nextScale, PEHKUI_TICK_DELAY);
            keepHitboxAboveGround();
            keepHitboxOutOfSolidCollision();
            syncHeldOffset(player, nextScale);
        } else {
            this.grabInitialized = false;
        }
    }

    private void syncHeldOffset(PlayerEntity player, float scale) {
        /* PortalMod's rideTick now receives the cube-specific hold distance from TestElementCubeHoldPhysicsMixin. */
    }

    private double getLookDistance(PlayerEntity player) {
        // Dedicated-server safe replacement for player.pick(...).
        Vector3d eye = player.getEyePosition(1.0F);
        Vector3d view = player.getViewVector(1.0F).normalize();
        Vector3d end = eye.add(view.scale(MAX_RESIZE_RAY_DISTANCE));

        RayTraceResult result = this.level.clip(new RayTraceContext(
                eye,
                end,
                RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE,
                player
        ));

        if (result != null && result.getType() != RayTraceResult.Type.MISS) {
            return Math.max(0.25D, eye.distanceTo(result.getLocation()));
        }

        // If looking into open air, keep current grab distance instead of snapping huge.
        return this.grabInitialized ? this.grabDistance : 4.0D;
    }

    private void applyScale(float scale, int delay) {
        this.storedScale = clamp(scale, getMinimumScale(), getMaximumScale());
        PehkuiCompat.setScale(this, this.storedScale, delay);
        updateGravityMotionScale();
    }

    /** Pehkui's MOTION scale inherits the BASE resize scale. */
    private void updateGravityMotionScale() {
        if (!PehkuiCompat.isLoaded()) return;

        float currentBaseScale = PehkuiCompat.getScale(this, this.storedScale);
        // Pehkui BASE scales Entity#move on every gravity direction, including normal DOWN.
        float rawMotionScale = currentBaseScale > 1.0E-4F
                ? 1.0F / currentBaseScale
                : 1.0F;
        PehkuiCompat.setMotionScale(this, rawMotionScale, 0);
    }

    private void keepHitboxAboveGround() {
        Vector3d correction = GravityAwareCubeMotion.getGravitySurfaceCorrection(
                this, GROUND_SAFETY_CLEARANCE);
        if (correction.lengthSqr() <= 1.0E-12D) {
            return;
        }

        Vector3d pos = this.position().add(correction);
        this.setPos(pos.x, pos.y, pos.z);
        syncPositionHistory(pos, false);
    }

    private void keepHitboxOutOfSolidCollision() {
        if (this.level == null) return;

        for (int i = 0; i < SOLID_COLLISION_RESOLVE_ITERATIONS; i++) {
            AxisAlignedBB box = this.getBoundingBox();
            if (box == null) return;

            Vector3d correction = getSmallestSolidCollisionCorrection(box);
            if (correction == null) return;

            Vector3d pos = this.position().add(correction);
            this.setPos(pos.x, pos.y, pos.z);
            syncPositionHistory(pos, false);
        }
    }

    private Vector3d getSmallestSolidCollisionCorrection(AxisAlignedBB box) {
        double bestDistance = Double.POSITIVE_INFINITY;
        Vector3d bestCorrection = null;

        int minX = MathHelper.floor(box.minX - SOLID_SAFETY_CLEARANCE);
        int maxX = MathHelper.floor(box.maxX + SOLID_SAFETY_CLEARANCE);
        int minY = MathHelper.floor(box.minY - SOLID_SAFETY_CLEARANCE);
        int maxY = MathHelper.floor(box.maxY + SOLID_SAFETY_CLEARANCE);
        int minZ = MathHelper.floor(box.minZ - SOLID_SAFETY_CLEARANCE);
        int maxZ = MathHelper.floor(box.maxZ + SOLID_SAFETY_CLEARANCE);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos blockPos = new BlockPos(x, y, z);
                    BlockState blockState = this.level.getBlockState(blockPos);
                    VoxelShape collisionShape = blockState.getCollisionShape(this.level, blockPos);

                    if (collisionShape.isEmpty()) continue;

                    for (AxisAlignedBB localCollisionBox : collisionShape.toAabbs()) {
                        AxisAlignedBB collisionBox = localCollisionBox.move(blockPos);
                        if (!box.intersects(collisionBox)) continue;

                        CollisionPush push = getSmallestPushOut(box, collisionBox);
                        if (push != null && push.distance < bestDistance) {
                            bestDistance = push.distance;
                            bestCorrection = push.vector;
                        }
                    }
                }
            }
        }

        return bestCorrection;
    }

    private CollisionPush getSmallestPushOut(AxisAlignedBB box, AxisAlignedBB collisionBox) {
        CollisionPush best = null;

        best = chooseSmallerPush(best, new Vector3d(-(box.maxX - collisionBox.minX + SOLID_SAFETY_CLEARANCE), 0.0D, 0.0D));
        best = chooseSmallerPush(best, new Vector3d(collisionBox.maxX - box.minX + SOLID_SAFETY_CLEARANCE, 0.0D, 0.0D));
        best = chooseSmallerPush(best, new Vector3d(0.0D, -(box.maxY - collisionBox.minY + SOLID_SAFETY_CLEARANCE), 0.0D));
        best = chooseSmallerPush(best, new Vector3d(0.0D, collisionBox.maxY - box.minY + SOLID_SAFETY_CLEARANCE, 0.0D));
        best = chooseSmallerPush(best, new Vector3d(0.0D, 0.0D, -(box.maxZ - collisionBox.minZ + SOLID_SAFETY_CLEARANCE)));
        best = chooseSmallerPush(best, new Vector3d(0.0D, 0.0D, collisionBox.maxZ - box.minZ + SOLID_SAFETY_CLEARANCE));

        return best;
    }

    private CollisionPush chooseSmallerPush(CollisionPush current, Vector3d vector) {
        double distance = Math.abs(vector.x) + Math.abs(vector.y) + Math.abs(vector.z);
        if (distance <= 0.0D) return current;
        if (current == null || distance < current.distance) {
            return new CollisionPush(vector, distance);
        }
        return current;
    }

    private static class CollisionPush {
        private final Vector3d vector;
        private final double distance;

        private CollisionPush(Vector3d vector, double distance) {
            this.vector = vector;
            this.distance = distance;
        }
    }

    private void clearMotionHistory() {
        Vector3d pos = this.position();
        syncPositionHistory(pos, true);
    }

    /** Synchronizes interpolation history after a resize-position correction. */
    private void syncPositionHistory(Vector3d pos, boolean clearMotion) {
        this.xo = pos.x;
        this.yo = pos.y;
        this.zo = pos.z;
        this.xOld = pos.x;
        this.yOld = pos.y;
        this.zOld = pos.z;
        if (clearMotion) {
            this.setDeltaMovement(Vector3d.ZERO);
            this.fallDistance = 0.0F;
        }
    }

    private static float lerp(float current, float target, float amount) {
        return current + (target - current) * amount;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putFloat("GlacierResizeScale", this.storedScale);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains("GlacierResizeScale")) {
            this.storedScale = clamp(nbt.getFloat("GlacierResizeScale"), getMinimumScale(), getMaximumScale());
        } else {
            this.storedScale = getDefaultScale();
        }

        this.initializedScale = false;
        this.grabInitialized = false;
    }

    @Override
    public boolean startRiding(Entity entity, boolean force) {
        boolean result = super.startRiding(entity, force);
        if (result && !this.level.isClientSide && PehkuiCompat.isLoaded()) {
            this.grabInitialized = false;
            applyScale(this.storedScale, 0);
            clearMotionHistory();
        }
        return result;
    }

    @Override
    public void stopRiding() {
        super.stopRiding();
        this.grabInitialized = false;

        // Drop cleanly without carrying resize/tick velocity into release.
        clearMotionHistory();
    }
}
