package net.glacier.compat;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;

/**
 * Keeps Glacier zero-gravity linear flight authoritative while Gravity Mod owns
 * the rigid-body contact/rotation solve.  The bridge is active only during the
 * current Cube tick and only for the matching Gravity Mod rigid-body step.
 */
public final class ZeroGravityLinearMotionBridge {
    private static final ThreadLocal<TickMotion> ACTIVE_TICK = new ThreadLocal<>();
    private static final ThreadLocal<Entity> ACTIVE_RIGID_STEP = new ThreadLocal<>();
    private static final ThreadLocal<Vector3d> ACTIVE_ANGULAR_VELOCITY = new ThreadLocal<>();

    private ZeroGravityLinearMotionBridge() {}

    public static void begin(Entity cube, Vector3d desiredMotion) {
        if (cube == null || desiredMotion == null) {
            return;
        }
        ACTIVE_TICK.set(new TickMotion(cube, sanitise(desiredMotion)));
    }

    public static void end(Entity cube) {
        TickMotion active = ACTIVE_TICK.get();
        if (active != null && active.cube == cube) {
            ACTIVE_TICK.remove();
        }
    }

    public static void enterRigidStep(Entity cube) {
        TickMotion tick = ACTIVE_TICK.get();
        if (cube == null || tick == null || tick.cube != cube) return;
        ACTIVE_RIGID_STEP.set(cube);
        Vector3d angularVelocity = GravityModCompat.getCubeAngularVelocity(cube);
        if (angularVelocity != null) ACTIVE_ANGULAR_VELOCITY.set(angularVelocity);
    }

    public static void exitRigidStep(Entity cube) {
        Entity active = ACTIVE_RIGID_STEP.get();
        if (active == cube) {
            Vector3d before = ACTIVE_ANGULAR_VELOCITY.get();
            if (before != null) {
                preserveAngularMomentum(cube, before);
            }
            ACTIVE_ANGULAR_VELOCITY.remove();
            ACTIVE_RIGID_STEP.remove();
        }
    }

    private static void preserveAngularMomentum(Entity cube, Vector3d before) {
        // Do not gate this on Entity horizontal/verticalCollision. CubePhysics can keep those
        // vanilla flags asserted after the impact that created the tumble. A real torque still
        // wins below when it changes the angular axis or increases spin; aligned loss/zeroing is
        // passive damping/friction and is removed for Glacier zero-gravity cubes.
        if (before.lengthSqr() <= 1.0E-12D) return;
        Vector3d after = GravityModCompat.getCubeAngularVelocity(cube);
        if (after == null) return;
        if (after.lengthSqr() <= 1.0E-12D) {
            GravityModCompat.setCubeAngularVelocity(cube, before);
            return;
        }

        double beforeLength = before.length();
        double afterLength = after.length();
        double alignment = before.dot(after) / (beforeLength * afterLength);
        if (Double.isFinite(alignment) && alignment > 0.995D
                && afterLength + 1.0E-7D < beforeLength) {
            GravityModCompat.setCubeAngularVelocity(cube, before);
        }
    }

    /** Movement Gravity Mod should feed into its rigid-body solve for this step. */
    public static Vector3d rigidStepMovement(Vector3d fallback) {
        TickMotion tick = ACTIVE_TICK.get();
        Entity rigid = ACTIVE_RIGID_STEP.get();
        if (tick != null && rigid == tick.cube) {
            return tick.motion;
        }
        return sanitise(fallback);
    }

    private static Vector3d sanitise(Vector3d value) {
        if (value != null
                && Double.isFinite(value.x)
                && Double.isFinite(value.y)
                && Double.isFinite(value.z)) {
            return value;
        }
        return Vector3d.ZERO;
    }

    private static final class TickMotion {
        final Entity cube;
        final Vector3d motion;

        TickMotion(Entity cube, Vector3d motion) {
            this.cube = cube;
            this.motion = motion;
        }
    }
}
