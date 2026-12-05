package net.portalmod.common.sorted.cube.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.glacier.util.RedirectionCubeConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

import java.util.Optional;
import net.portalmod.common.sorted.cube.Cube;

/** PortalMod-style cube entity for Thermal Discouragement Beam redirection. */
public class RedirectionCube extends Cube {
    private static final double VISUAL_MODEL_HALF_WIDTH = 0.405D;
    private static final double VISUAL_MODEL_HALF_HEIGHT = 0.405D;
    private static final double VISUAL_MODEL_EDGE_INSET = 0.065D;
    /* The updated redirection and Schrödinger cube textures now match PortalMod's normal cube UV orientation. */
    private static final double VISUAL_MODEL_YAW_OFFSET_DEGREES = 0.0D;

    private static final DataParameter<Integer> LASER_DISTANCE_DATA =
            EntityDataManager.defineId(RedirectionCube.class, DataSerializers.INT);
    private static final DataParameter<Integer> HYPERFLUID_BEND_DISTANCE_DATA =
            EntityDataManager.defineId(RedirectionCube.class, DataSerializers.INT);

    private int activeTicks = 0;

    public RedirectionCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LASER_DISTANCE_DATA, RedirectionCubeConfig.DEFAULT_LASER_DISTANCE);
        this.entityData.define(HYPERFLUID_BEND_DISTANCE_DATA, (int)RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE);
    }

    @Override
    public void tick() {
        super.tick();
        this.activeTicks = Math.max(this.activeTicks - 1, 0);
        if (!this.level.isClientSide) {
            // Forge persistent data is not client-synchronized.
            int range = this.getPersistentData().contains(RedirectionCubeConfig.LASER_RANGE_NBT, 99)
                    ? RedirectionCubeConfig.sanitizeRuntimeLaserDistance(
                            this.getPersistentData().getInt(RedirectionCubeConfig.LASER_RANGE_NBT))
                    : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE;
            int bend = this.getPersistentData().contains(RedirectionCubeConfig.HYPERFLUID_BEND_NBT, 99)
                    ? (int)Math.round(RedirectionCubeConfig.sanitizeRuntimeBendDistance(
                            this.getPersistentData().getDouble(RedirectionCubeConfig.HYPERFLUID_BEND_NBT)))
                    : (int)RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
            if (this.entityData.get(LASER_DISTANCE_DATA) != range) this.entityData.set(LASER_DISTANCE_DATA, range);
            if (this.entityData.get(HYPERFLUID_BEND_DISTANCE_DATA) != bend) this.entityData.set(HYPERFLUID_BEND_DISTANCE_DATA, bend);
        }
    }

    public int getConfiguredLaserDistance() {
        return RedirectionCubeConfig.sanitizeRuntimeLaserDistance(this.entityData.get(LASER_DISTANCE_DATA));
    }

    public void setConfiguredLaserDistance(int blocks) {
        int value = RedirectionCubeConfig.sanitizeRuntimeLaserDistance(blocks);
        this.getPersistentData().putInt(RedirectionCubeConfig.LASER_RANGE_NBT, value);
        if (!this.level.isClientSide) this.entityData.set(LASER_DISTANCE_DATA, value);
    }

    public int getConfiguredHyperfluidBendDistance() {
        return (int)Math.round(RedirectionCubeConfig.sanitizeRuntimeBendDistance(
                this.entityData.get(HYPERFLUID_BEND_DISTANCE_DATA)));
    }

    public void setConfiguredHyperfluidBendDistance(int blocks) {
        int value = Math.max(1, blocks);
        this.getPersistentData().putInt(RedirectionCubeConfig.HYPERFLUID_BEND_NBT, value);
        if (!this.level.isClientSide) this.entityData.set(HYPERFLUID_BEND_DISTANCE_DATA, value);
    }

    public RedirectionCube getConnection() {
        return this;
    }

    public void markActive() {
        if (!IcePickConfig.isFunctionalityDisabled(this)) {
            this.activeTicks = 3;
        }
    }

    public void setLaserTouchTimer(int ticks) {
        if (!IcePickConfig.isFunctionalityDisabled(this)) {
            this.activeTicks = Math.max(this.activeTicks, ticks);
        }
    }

    public boolean isActive() {
        return !IcePickConfig.isFunctionalityDisabled(this) && this.activeTicks > 0;
    }

    public boolean isTouchingLaser() {
        return isActive();
    }

    /** Legacy/cardinal helper kept for existing code and debug behavior. */
    public Direction getLaserDirection() {
        Vector3d direction = getLaserDirectionVector();
        return Direction.getNearest(direction.x, direction.y, direction.z);
    }

    /** Continuous Portal Cubed-style redirect direction. */
    public Vector3d getLaserDirectionVector() {
        GravityModCompat.CubeRigidTransform rigid = getLaserRigidTransform();
        Vector3d worldDirection = laserModelLocalToWorld(new Vector3d(0.0D, 0.0D, 1.0D), rigid);
        return worldDirection.lengthSqr() < 0.000001D
                ? new Vector3d(0.0D, 0.0D, 1.0D)
                : worldDirection.normalize();
    }

    public Vector3d getLaserVisualCenterPosition() {
        return getLaserVisualCenterPosition(getLaserRigidTransform());
    }

    private Vector3d getLaserVisualCenterPosition(GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableRigidTransform(rigid)) {
            return rigid.center;
        }
        Vector3d localCenterOffset = new Vector3d(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        return this.position().add(GravityModCompat.localToWorld(this, localCenterOffset));
    }

    public Vector3d getLaserOutputPosition(Vector3d direction) {
        Vector3d dir = direction.lengthSqr() <= 0.000001D ? getLaserDirectionVector() : direction.normalize();

        /* Output from the rotating visible cube model edge, not the entity center and not the static axis-aligned hitbox. */
        return getLaserModelSurfacePoint(dir);
    }

    /** Raycasts against an approximate rotated visual cube model instead of Minecraft's static axis-aligned entity hitbox. */
    public Optional<Vector3d> clipLaserModel(Vector3d worldStart, Vector3d worldEnd) {
        GravityModCompat.CubeRigidTransform rigid = getLaserRigidTransform();
        Vector3d center = getLaserVisualCenterPosition(rigid);
        Vector3d localStart = worldToLaserModelLocal(worldStart.subtract(center), rigid);
        Vector3d localEnd = worldToLaserModelLocal(worldEnd.subtract(center), rigid);

        Optional<Vector3d> localHit = clipLocalBox(
                localStart,
                localEnd,
                getLaserModelHalfWidth(),
                getLaserModelHalfHeight(),
                getLaserModelHalfWidth());

        return localHit.map(local -> {
            Vector3d localDirection = localEnd.subtract(localStart);
            if (localDirection.lengthSqr() > 0.000001D) {
                local = local.add(localDirection.normalize().scale(VISUAL_MODEL_EDGE_INSET));
            }
            return laserModelLocalToWorld(local, rigid).add(center);
        });
    }

    public Vector3d getLaserModelSurfacePoint(Vector3d worldDirection) {
        GravityModCompat.CubeRigidTransform rigid = getLaserRigidTransform();
        Vector3d dir = worldDirection.lengthSqr() <= 0.000001D
                ? laserModelLocalToWorld(new Vector3d(0.0D, 0.0D, 1.0D), rigid).normalize()
                : worldDirection.normalize();
        Vector3d localDir = worldToLaserModelLocal(dir, rigid);

        double t = Double.POSITIVE_INFINITY;
        double halfWidth = getLaserModelHalfWidth();
        double halfHeight = getLaserModelHalfHeight();

        if (Math.abs(localDir.x) > 0.000001D) {
            t = Math.min(t, halfWidth / Math.abs(localDir.x));
        }
        if (Math.abs(localDir.y) > 0.000001D) {
            t = Math.min(t, halfHeight / Math.abs(localDir.y));
        }
        if (Math.abs(localDir.z) > 0.000001D) {
            t = Math.min(t, halfWidth / Math.abs(localDir.z));
        }

        Vector3d center = getLaserVisualCenterPosition(rigid);
        if (!Double.isFinite(t)) {
            return center;
        }

        Vector3d localSurface = localDir.scale(Math.max(0.0D, t - VISUAL_MODEL_EDGE_INSET));
        return center.add(laserModelLocalToWorld(localSurface, rigid));
    }

    private double getLaserModelHalfWidth() {
        /* Hitbox is 0.8 wide, but the visible redirection cube body/black model pieces sit slightly inside that debug box. */
        return VISUAL_MODEL_HALF_WIDTH;
    }

    private double getLaserModelHalfHeight() {
        return VISUAL_MODEL_HALF_HEIGHT;
    }

    private Vector3d worldToLaserModelLocal(Vector3d vector, GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableRigidTransform(rigid)) {
            Vector3d bodyLocal = rigidWorldToLocal(vector, rigid);
            return rotateY(bodyLocal, -Math.toRadians(VISUAL_MODEL_YAW_OFFSET_DEGREES));
        }
        Vector3d gravityLocal = GravityModCompat.worldToLocal(this, vector);
        return rotateY(gravityLocal, -getLaserModelYawRadians());
    }

    private Vector3d laserModelLocalToWorld(Vector3d vector, GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableRigidTransform(rigid)) {
            Vector3d bodyLocal = rotateY(vector, Math.toRadians(VISUAL_MODEL_YAW_OFFSET_DEGREES));
            return rigidLocalToWorld(bodyLocal, rigid);
        }
        Vector3d gravityLocal = rotateY(vector, getLaserModelYawRadians());
        return GravityModCompat.localToWorld(this, gravityLocal);
    }

    private double getLaserModelYawRadians() {
        return Math.toRadians(getLaserVisualYawDegrees() + VISUAL_MODEL_YAW_OFFSET_DEGREES);
    }

    private GravityModCompat.CubeRigidTransform getLaserRigidTransform() {
        return GravityModCompat.isCubePhysicsControlling(this)
                ? GravityModCompat.getCubeRigidTransform(this)
                : null;
    }

    private static boolean isUsableRigidTransform(GravityModCompat.CubeRigidTransform rigid) {
        return rigid != null
                && Double.isFinite(rigid.axisX.lengthSqr()) && rigid.axisX.lengthSqr() > 0.000001D
                && Double.isFinite(rigid.axisY.lengthSqr()) && rigid.axisY.lengthSqr() > 0.000001D
                && Double.isFinite(rigid.axisZ.lengthSqr()) && rigid.axisZ.lengthSqr() > 0.000001D;
    }

    private static Vector3d rigidLocalToWorld(Vector3d local, GravityModCompat.CubeRigidTransform rigid) {
        Vector3d axisX = rigid.axisX.normalize();
        Vector3d axisY = rigid.axisY.normalize();
        Vector3d axisZ = rigid.axisZ.normalize();
        return axisX.scale(local.x).add(axisY.scale(local.y)).add(axisZ.scale(local.z));
    }

    private static Vector3d rigidWorldToLocal(Vector3d world, GravityModCompat.CubeRigidTransform rigid) {
        Vector3d axisX = rigid.axisX.normalize();
        Vector3d axisY = rigid.axisY.normalize();
        Vector3d axisZ = rigid.axisZ.normalize();
        return new Vector3d(world.dot(axisX), world.dot(axisY), world.dot(axisZ));
    }

    /** PortalMod cubes can leave yRot and body yaw desynced when dropped from a player's hands. */
    public float getLaserVisualYawDegrees() {
        return Float.isFinite(this.yBodyRot) ? this.yBodyRot : this.yRot;
    }

    /** Called by Glacier's cube-drop rotation fixer when a held cube is released. */
    public void syncDroppedLaserRotationToVisual() {
        float yaw = getLaserVisualYawDegrees();
        this.yRot = yaw;
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.hasImpulse = true;
    }

    private static Vector3d rotateY(Vector3d vector, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double x = vector.x * cos - vector.z * sin;
        double z = vector.x * sin + vector.z * cos;
        return new Vector3d(x, vector.y, z);
    }

    private static Optional<Vector3d> clipLocalBox(Vector3d start, Vector3d end,
                                                   double halfX, double halfY, double halfZ) {
        Vector3d delta = end.subtract(start);
        double[] range = new double[] {0.0D, 1.0D};

        if (!clipSlab(start.x, delta.x, -halfX, halfX, range)) return Optional.empty();
        if (!clipSlab(start.y, delta.y, -halfY, halfY, range)) return Optional.empty();
        if (!clipSlab(start.z, delta.z, -halfZ, halfZ, range)) return Optional.empty();

        return Optional.of(start.add(delta.scale(range[0])));
    }

    private static boolean clipSlab(double start, double delta, double min, double max, double[] range) {
        if (Math.abs(delta) < 0.000001D) {
            return start >= min && start <= max;
        }

        double near = (min - start) / delta;
        double far = (max - start) / delta;
        if (near > far) {
            double swap = near;
            near = far;
            far = swap;
        }

        range[0] = Math.max(range[0], near);
        range[1] = Math.min(range[1], far);
        return range[0] <= range[1];
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.REDIRECTION_CUBE.get());
    }
}
