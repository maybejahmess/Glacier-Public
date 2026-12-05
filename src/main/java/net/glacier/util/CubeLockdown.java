package net.glacier.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;

import java.util.UUID;

/** Persistent universal Ice Pick states shared by supported cubes and turrets. */
public final class CubeLockdown {
    public static final String DISABLED_NBT = "GlacierDisabled";
    public static final String UNGRABBABLE_NBT = "GlacierUngrabbable";
    public static final String COLLISION_DISABLED_NBT = "GlacierCollisionDisabled";

    private static final String NBT_LOCKED = "GlacierDisableLocked";
    private static final String NBT_LOCK_OWNER = "GlacierDisableLockOwner";
    private static final String NBT_LOCK_X = "GlacierDisableLockX";
    private static final String NBT_LOCK_Y = "GlacierDisableLockY";
    private static final String NBT_LOCK_Z = "GlacierDisableLockZ";
    private static final String NBT_LOCK_YAW = "GlacierDisableLockYaw";
    private static final String NBT_LOCK_PITCH = "GlacierDisableLockPitch";
    private static final String NBT_ORIGINAL_NO_GRAVITY = "GlacierDisableOriginalNoGravity";
    private static final String NBT_ORIGINAL_NO_GRAVITY_STORED = "GlacierDisableOriginalNoGravityStored";

    private CubeLockdown() {
    }

    public static boolean isCommandElement(Entity entity) {
        return entity instanceof TestElementEntity
                && (entity instanceof Cube || entity instanceof TurretEntity)
                && entity instanceof DisabledCubeState;
    }

    public static boolean isDisabledElement(Entity entity) {
        return isCommandElement(entity) && ((DisabledCubeState)entity).glacier$isDisabled();
    }

    public static boolean isCollisionDisabledElement(Entity entity) {
        return isCommandElement(entity) && ((DisabledCubeState)entity).glacier$isCollisionDisabled();
    }

    public static boolean isUngrabbableElement(Entity entity) {
        return isCommandElement(entity) && ((DisabledCubeState)entity).glacier$isUngrabbable();
    }

    public static boolean isDisabledCube(Entity entity) {
        return isDisabledElement(entity);
    }

    public static boolean isUngrabbableCube(Entity entity) {
        return isUngrabbableElement(entity);
    }

    /** The No Collide toggle removes only entity/player collision, not blocks. */
    public static boolean hasNoEntityCollision(Entity entity) {
        return isCollisionDisabledElement(entity);
    }

    public static boolean hasNoEntityPush(Entity entity) {
        return isDisabledElement(entity) || isCollisionDisabledElement(entity) || IcePickConfig.isFrozen(entity);
    }

    public static boolean blocksOrdinaryPickup(Entity entity) {
        // Disabled/Freeze and No Collision alter behavior or physical contact, not ray selection.
        return isUngrabbableElement(entity);
    }

    public static boolean isPositionLocked(Entity entity) {
        return isDisabledElement(entity) || IcePickConfig.isFrozen(entity);
    }

    public static void setDisabledCube(Entity entity, boolean disabled) {
        if (!isCommandElement(entity)) return;

        TestElementEntity element = (TestElementEntity)entity;
        DisabledCubeState state = (DisabledCubeState)entity;
        state.glacier$setDisabled(disabled);
        if (disabled) {
            if (element instanceof TurretEntity) stopTurret((TurretEntity)element);
        } else {
            clearLock(element, true);
        }
    }

    public static void setUngrabbableCube(Entity entity, boolean ungrabbable) {
        if (!isCommandElement(entity)) return;

        DisabledCubeState state = (DisabledCubeState)entity;
        state.glacier$setUngrabbable(ungrabbable);
    }

    public static void setCollisionDisabled(Entity entity, boolean collisionDisabled) {
        if (!isCommandElement(entity)) return;

        DisabledCubeState state = (DisabledCubeState)entity;
        state.glacier$setCollisionDisabled(collisionDisabled);
    }

    public static void beforeEntityTick(Entity entity) {
        if (!isCommandElement(entity)) return;

        TestElementEntity element = (TestElementEntity)entity;
        if (!isPositionLocked(element)) {
            clearLock(element, true);
            return;
        }

        if (element.isPassenger() && element.getVehicle() instanceof PlayerEntity) {
            clearLock(element, true);
            return;
        }

        ensureLockCaptured(element);
        restoreLockedTransform(element);
    }

    public static void afterEntityTick(Entity entity) {
        if (!isCommandElement(entity) || !isPositionLocked(entity)) return;

        TestElementEntity element = (TestElementEntity)entity;
        if (element.isPassenger() && element.getVehicle() instanceof PlayerEntity) return;

        ensureLockCaptured(element);
        restoreLockedTransform(element);
    }

    private static void stopTurret(TurretEntity turret) {
        turret.targetEntity = null;
        turret.previousTargetEntity = null;
        turret.lastLaserPos = Vector3d.ZERO;
        turret.turretToTarget = Vector3d.ZERO;
        turret.setAnimationTicks(0);
        if (turret.getState() != TurretState.RESTING) turret.setState(TurretState.RESTING);
    }

    private static void ensureLockCaptured(TestElementEntity element) {
        CompoundNBT data = element.getPersistentData();
        UUID entityId = element.getUUID();
        boolean validOwner = data.hasUUID(NBT_LOCK_OWNER) && entityId.equals(data.getUUID(NBT_LOCK_OWNER));
        if (data.getBoolean(NBT_LOCKED) && validOwner) return;

        if (!data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            data.putBoolean(NBT_ORIGINAL_NO_GRAVITY, IcePickConfig.originalNoGravity(element));
            data.putBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED, true);
        }

        data.putBoolean(NBT_LOCKED, true);
        data.putUUID(NBT_LOCK_OWNER, entityId);
        data.putDouble(NBT_LOCK_X, element.getX());
        data.putDouble(NBT_LOCK_Y, element.getY());
        data.putDouble(NBT_LOCK_Z, element.getZ());
        data.putFloat(NBT_LOCK_YAW, element.yRot);
        data.putFloat(NBT_LOCK_PITCH, element.xRot);
    }

    private static void restoreLockedTransform(TestElementEntity element) {
        CompoundNBT data = element.getPersistentData();
        if (!data.getBoolean(NBT_LOCKED)) return;

        double x = data.getDouble(NBT_LOCK_X);
        double y = data.getDouble(NBT_LOCK_Y);
        double z = data.getDouble(NBT_LOCK_Z);
        float yaw = data.getFloat(NBT_LOCK_YAW);
        float pitch = data.getFloat(NBT_LOCK_PITCH);

        element.setNoGravity(true);
        element.setDeltaMovement(Vector3d.ZERO);
        element.fallDistance = 0.0F;
        element.setPos(x, y, z);
        element.xOld = x;
        element.yOld = y;
        element.zOld = z;
        element.xo = x;
        element.yo = y;
        element.zo = z;
        element.yRot = yaw;
        element.yRotO = yaw;
        element.xRot = pitch;
        element.xRotO = pitch;
        element.yBodyRot = yaw;
        element.yBodyRotO = yaw;
        element.yHeadRot = yaw;
        element.yHeadRotO = yaw;
        element.hasImpulse = true;
    }

    private static void clearLock(TestElementEntity element, boolean restoreNoGravity) {
        CompoundNBT data = element.getPersistentData();
        if (restoreNoGravity && data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            element.setNoGravity(IcePickConfig.isZeroGravity(element)
                    || data.getBoolean(NBT_ORIGINAL_NO_GRAVITY));
        }

        data.remove(NBT_LOCKED);
        data.remove(NBT_LOCK_OWNER);
        data.remove(NBT_LOCK_X);
        data.remove(NBT_LOCK_Y);
        data.remove(NBT_LOCK_Z);
        data.remove(NBT_LOCK_YAW);
        data.remove(NBT_LOCK_PITCH);
        data.remove(NBT_ORIGINAL_NO_GRAVITY);
        data.remove(NBT_ORIGINAL_NO_GRAVITY_STORED);
    }
}
