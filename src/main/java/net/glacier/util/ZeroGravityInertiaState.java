package net.glacier.util;

import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Transient linear inertia for Glacier zero-gravity Cubes. */
public final class ZeroGravityInertiaState {
    private static final double EPSILON_SQR = 1.0E-10D;
    private static final double COMPONENT_EPSILON = 1.0E-7D;
    private static final Map<Cube, Vector3d> MOTION =
            Collections.synchronizedMap(new WeakHashMap<>());

    private ZeroGravityInertiaState() {}

    /**
     * Returns the motion that should enter this zero-gravity tick.  Component-only
     * shrinkage is treated as passive drag/ground-friction loss and replaced with
     * the last authoritative inertial vector.  A changed direction or added speed
     * is treated as a real interaction and becomes the new inertial vector.
     */
    public static Vector3d prepare(Cube cube, Vector3d currentMotion) {
        Vector3d current = sanitise(currentMotion);
        if (cube == null) return current;
        if (cube.isPassenger() || cube.isFizzling()) {
            clear(cube);
            return current;
        }

        Vector3d stored;
        synchronized (MOTION) {
            stored = MOTION.get(cube);
        }
        if (stored == null || stored.lengthSqr() <= EPSILON_SQR) {
            if (current.lengthSqr() > EPSILON_SQR) commit(cube, current);
            return current;
        }

        if (current.lengthSqr() <= EPSILON_SQR || isPassiveLoss(stored, current)) {
            return stored;
        }

        if (!approximatelyEqual(stored, current)) {
            commit(cube, current);
        }
        return current;
    }

    /** Makes a deliberate interaction/collision result the new inertial motion. */
    public static void commit(Cube cube, Vector3d motion) {
        if (cube == null) return;
        Vector3d value = sanitise(motion);
        synchronized (MOTION) {
            if (value.lengthSqr() <= EPSILON_SQR) {
                MOTION.remove(cube);
            } else {
                MOTION.put(cube, value);
            }
        }
    }

    /** Gives another controller ownership and forgets the previous free-flight vector. */
    public static void clear(Cube cube) {
        if (cube == null) return;
        synchronized (MOTION) {
            MOTION.remove(cube);
        }
    }

    private static boolean isPassiveLoss(Vector3d previous, Vector3d current) {
        return componentOnlyLost(previous.x, current.x)
                && componentOnlyLost(previous.y, current.y)
                && componentOnlyLost(previous.z, current.z)
                && (Math.abs(current.x) + COMPONENT_EPSILON < Math.abs(previous.x)
                    || Math.abs(current.y) + COMPONENT_EPSILON < Math.abs(previous.y)
                    || Math.abs(current.z) + COMPONENT_EPSILON < Math.abs(previous.z));
    }

    private static boolean componentOnlyLost(double previous, double current) {
        if (Math.abs(current) <= COMPONENT_EPSILON) return true;
        if (Math.abs(previous) <= COMPONENT_EPSILON) return false;
        if (Math.signum(previous) != Math.signum(current)) return false;
        return Math.abs(current) <= Math.abs(previous) + COMPONENT_EPSILON;
    }

    private static boolean approximatelyEqual(Vector3d first, Vector3d second) {
        return Math.abs(first.x - second.x) <= COMPONENT_EPSILON
                && Math.abs(first.y - second.y) <= COMPONENT_EPSILON
                && Math.abs(first.z - second.z) <= COMPONENT_EPSILON;
    }

    private static Vector3d sanitise(Vector3d value) {
        if (value != null && Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z)) {
            return value;
        }
        return Vector3d.ZERO;
    }
}
