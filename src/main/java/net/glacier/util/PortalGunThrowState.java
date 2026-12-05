package net.glacier.util;

import net.glacier.compat.GravityModCompat;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;

/** Short-lived exact throw intent used while a released Cube clears its holder/floor. */
public final class PortalGunThrowState {
    private static final String TICKS = "GlacierPortalGunThrowTicks";
    private static final String X = "GlacierPortalGunThrowX";
    private static final String Y = "GlacierPortalGunThrowY";
    private static final String Z = "GlacierPortalGunThrowZ";

    private PortalGunThrowState() {
    }

    public static void mark(Cube cube, Vector3d motion) {
        if (cube == null || motion == null) return;

        // A Cube can retain floor/wall collision flags while it is a passenger.
        cube.setOnGround(false);
        cube.horizontalCollision = false;
        cube.verticalCollision = false;

        CompoundNBT data = cube.getPersistentData();
        data.putInt(TICKS, 5);
        data.putDouble(X, motion.x);
        data.putDouble(Y, motion.y);
        data.putDouble(Z, motion.z);
        if (IcePickConfig.isZeroGravity(cube)) {
            ZeroGravityInertiaState.commit(cube, motion);
        }
    }

    public static boolean isFresh(Cube cube) {
        return cube != null && cube.getPersistentData().getInt(TICKS) > 0;
    }

    public static Vector3d motion(Cube cube) {
        CompoundNBT data = cube.getPersistentData();
        return new Vector3d(data.getDouble(X), data.getDouble(Y), data.getDouble(Z));
    }


    /** Restores the exact portal-gun release vector while the Cube clears its holder/floor. */
    public static boolean applyFreshMotion(Cube cube, Vector3d actualMotion) {
        if (!isFresh(cube)) return false;

        Vector3d intendedLocal = GravityModCompat.worldToLocal(cube, motion(cube));
        Vector3d actualLocal = GravityModCompat.worldToLocal(
                cube, actualMotion == null ? cube.getDeltaMovement() : actualMotion);
        if (cube.verticalCollision && intendedLocal.y < 0.0D) {
            intendedLocal = new Vector3d(
                    intendedLocal.x,
                    Math.max(0.0D, actualLocal.y),
                    intendedLocal.z);
        }
        if (cube.horizontalCollision) {
            intendedLocal = new Vector3d(
                    actualLocal.x,
                    intendedLocal.y,
                    actualLocal.z);
        }

        cube.setDeltaMovement(GravityModCompat.localToWorld(cube, intendedLocal));
        cube.hasImpulse = true;
        tick(cube);
        return true;
    }

    /** Zero-gravity cubes keep momentum along any axis that was not actually blocked this tick. */
    public static Vector3d resolvePersistentMotion(Cube cube, Vector3d beforeTick, Vector3d afterTick) {
        if (cube == null) return afterTick == null ? Vector3d.ZERO : afterTick;
        Vector3d beforeLocal = GravityModCompat.worldToLocal(
                cube, beforeTick == null ? Vector3d.ZERO : beforeTick);
        Vector3d afterLocal = GravityModCompat.worldToLocal(
                cube, afterTick == null ? Vector3d.ZERO : afterTick);

        double x = cube.horizontalCollision ? afterLocal.x : beforeLocal.x;
        double z = cube.horizontalCollision ? afterLocal.z : beforeLocal.z;
        double y = beforeLocal.y;
        if (cube.verticalCollision) {
            y = afterLocal.y;
        }

        return GravityModCompat.localToWorld(cube, new Vector3d(x, y, z));
    }

    public static void clear(Cube cube) {
        if (cube == null) return;
        CompoundNBT data = cube.getPersistentData();
        data.remove(TICKS);
        data.remove(X);
        data.remove(Y);
        data.remove(Z);
    }

    public static void tick(Cube cube) {
        if (cube == null) return;
        CompoundNBT data = cube.getPersistentData();
        int ticks = data.getInt(TICKS);
        if (ticks <= 1) {
            clear(cube);
        } else {
            data.putInt(TICKS, ticks - 1);
        }
    }
}
