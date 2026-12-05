package net.glacier.compat;

import net.minecraft.entity.Entity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/** Optional bridge to MysteryMayhem's Gravity Mod. */
public final class GravityModCompat {
    private static final String MOD_ID = "gravitymod";
    private static final String GRAVITY_API_CLASS =
            "uk.co.mysterymayhem.gravitymod.capability.GravityAPI";
    private static final String GRAVITY_DIRECTION_CLASS =
            "uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection";
    private static final String GRAVITY_CAPABILITY_INTERFACE_CLASS =
            "uk.co.mysterymayhem.gravitymod.capability.IGravityCapability";
    private static final String PORTAL_MOD_COLLISION_HELPER_CLASS =
            "uk.co.mysterymayhem.gravitymod.util.PortalModCollisionHelper";
    private static final String CUBE_PHYSICS_CLASS =
            "uk.co.mysterymayhem.gravitymod.util.CubePhysics";

    private static Boolean available;
    private static Method getDirectionMethod;
    private static Method getStrengthMethod;
    private static Method setStrengthMethod;
    private static Method adjustVecMethod;
    private static Method inverseAdjustVecMethod;
    private static Method setDirectionMethod;
    private static Method fromDirectionMethod;
    private static Method getFacingEquivalentMethod;
    private static Method getBackedOffMoveDeltaMethod;
    private static Method setBackedOffMoveDeltaMethod;
    private static Method additionalCollisionsMethod;
    private static Field intendedMoveDeltaField;
    private static Field allowedMoveDeltaField;
    private static Object downDirection;
    private static Double minStrengthLimit;
    private static Double maxStrengthLimit;

    // Optional bridge to Gravity Mod's newer cube rigid-body/model-collision implementation.
    // This is deliberately reflection-only so Glacier remains compatible with older Gravity Mod builds.
    private static Boolean cubePhysicsBridgeAvailable;
    private static Method cubeControlsMethod;
    private static Method cubeOrientationOfMethod;
    private static Method cubeBodyAxisXMethod;
    private static Method cubeBodyAxisYMethod;
    private static Method cubeBodyAxisZMethod;
    private static Method cubeAngularVelocityGetterMethod;
    private static Method cubeAngularVelocitySetterMethod;
    private static Field cubeAngularVelocityField;
    private static boolean cubeAngularAccessResolved;
    private static final Map<Entity, CubeControlSnapshot> CUBE_CONTROL_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    private GravityModCompat() {}

    public static Vector3d localToWorld(Entity entity, Vector3d localVector) {
        if (entity == null || localVector == null || !isAvailable()) {
            return localVector == null ? Vector3d.ZERO : localVector;
        }

        try {
            Object direction = getDirectionMethod.invoke(null, entity);
            Object transformed = adjustVecMethod.invoke(direction, localVector);
            return transformed instanceof Vector3d ? (Vector3d) transformed : localVector;
        } catch (Throwable ignored) {
            disable();
            return localVector;
        }
    }

    public static Vector3d worldToLocal(Entity entity, Vector3d worldVector) {
        if (entity == null || worldVector == null || !isAvailable()) {
            return worldVector == null ? Vector3d.ZERO : worldVector;
        }

        try {
            Object direction = getDirectionMethod.invoke(null, entity);
            Object transformed = inverseAdjustVecMethod.invoke(direction, worldVector);
            return transformed instanceof Vector3d ? (Vector3d) transformed : worldVector;
        } catch (Throwable ignored) {
            disable();
            return worldVector;
        }
    }




    /** Mirrors Gravity Mod EntityMixin#gravitymod$effectiveMoveDelta. */
    public static Vector3d getEffectiveMoveDelta(Entity entity, Vector3d fallback) {
        if (entity == null || !isAvailable()) {
            return fallback == null ? Vector3d.ZERO : fallback;
        }

        try {
            if (getBackedOffMoveDeltaMethod != null) {
                Object backedOff = getBackedOffMoveDeltaMethod.invoke(entity);
                if (backedOff instanceof Vector3d) {
                    return (Vector3d) backedOff;
                }
            }

            Field field = findVectorField(
                    intendedMoveDeltaField,
                    "gravitymod$intendedMoveDelta",
                    "intendedMoveDelta"
            );
            if (field != null) {
                intendedMoveDeltaField = field;
            }
            if (field != null) {
                Object intended = field.get(entity);
                if (intended instanceof Vector3d) {
                    return (Vector3d) intended;
                }
            }
        } catch (Throwable ignored) {
            intendedMoveDeltaField = null;
        }

        return fallback == null ? Vector3d.ZERO : fallback;
    }

    /** Restores Gravity Mod's private original movement snapshot after Glacier pre-clips a player against the exact model OBB. */
    public static void setIntendedMoveDelta(Entity entity, Vector3d movement) {
        if (entity == null || movement == null || !isAvailable()) {
            return;
        }

        try {
            Field field = findVectorField(
                    intendedMoveDeltaField,
                    "gravitymod$intendedMoveDelta",
                    "intendedMoveDelta"
            );
            if (field == null) {
                return;
            }
            intendedMoveDeltaField = field;
            field.set(entity, movement);
        } catch (Throwable ignored) {
            intendedMoveDeltaField = null;
        }
    }

    private static Field findVectorField(Field cached,
                                         String exactName,
                                         String suffix) throws Exception {
        if (cached != null) {
            return cached;
        }
        Field field = null;
        try {
            field = Entity.class.getDeclaredField(exactName);
        } catch (NoSuchFieldException missingExactName) {
            for (Field candidate : Entity.class.getDeclaredFields()) {
                if (candidate.getName().endsWith(suffix)
                        && Vector3d.class.isAssignableFrom(candidate.getType())) {
                    field = candidate;
                    break;
                }
            }
        }
        if (field != null) {
            field.setAccessible(true);
        }
        return field;
    }

    /** Calls Gravity Mod's own PortalModCollisionHelper#additionalCollisions for the entity's current direction. */
    @SuppressWarnings("unchecked")
    public static Stream<VoxelShape> getAdditionalCollisions(Entity entity,
                                                              Vector3d movement) {
        if (entity == null || movement == null || !isAvailable()
                || additionalCollisionsMethod == null || getDirectionMethod == null) {
            return Stream.empty();
        }

        try {
            Object direction = getDirectionMethod.invoke(null, entity);
            Object result = additionalCollisionsMethod.invoke(
                    null, entity, movement, direction);
            return result instanceof Stream
                    ? (Stream<VoxelShape>) result
                    : Stream.empty();
        } catch (Throwable ignored) {
            additionalCollisionsMethod = null;
            return Stream.empty();
        }
    }

    /** Gravity Mod stores the final collide() result in a private mixin field so its move-return velocity repair can use it. */
    public static void setAllowedMoveDelta(Entity entity, Vector3d movement) {
        if (entity == null || movement == null || !isAvailable()) {
            return;
        }

        try {
            Field field = allowedMoveDeltaField;
            if (field == null) {
                try {
                    field = Entity.class.getDeclaredField(
                            "gravitymod$allowedMoveDelta");
                } catch (NoSuchFieldException missingExactName) {
                    for (Field candidate : Entity.class.getDeclaredFields()) {
                        if (candidate.getName().endsWith("allowedMoveDelta")
                                && Vector3d.class.isAssignableFrom(candidate.getType())) {
                            field = candidate;
                            break;
                        }
                    }
                }
                if (field == null) {
                    return;
                }
                field.setAccessible(true);
                allowedMoveDeltaField = field;
            }
            field.set(entity, movement);
        } catch (Throwable ignored) {
            allowedMoveDeltaField = null;
        }
    }

    /** True when Gravity Mod is present and the entity uses one of its five alternate directions. */
    public static boolean isNonDownGravity(Entity entity) {
        if (entity == null || !isAvailable() || getDirectionMethod == null
                || downDirection == null) {
            return false;
        }

        try {
            Object direction = getDirectionMethod.invoke(null, entity);
            return direction != null && !downDirection.equals(direction);
        } catch (Throwable ignored) {
            disable();
            return false;
        }
    }

    /** Supplies the movement returned by Glacier's custom sneak-edge clamp to Gravity Mod's alternate-gravity Entity#move implementation. */
    public static void setBackedOffMoveDelta(Entity entity, Vector3d movement) {
        if (entity == null || movement == null || !isAvailable()
                || setBackedOffMoveDeltaMethod == null) {
            return;
        }

        try {
            setBackedOffMoveDeltaMethod.invoke(entity, movement);
        } catch (Throwable ignored) {
            // This optional hook may fail independently without disabling the direction/vector bridge used by the rest of Glacier.
            setBackedOffMoveDeltaMethod = null;
        }
    }

    /** Clears Gravity Mod's temporary maybeBackOffFromEdge movement after a Glacier-only collision query. */
    public static void clearBackedOffMoveDelta(Entity entity) {
        if (entity == null || !isAvailable() || setBackedOffMoveDeltaMethod == null) {
            return;
        }

        try {
            setBackedOffMoveDeltaMethod.invoke(entity, new Object[]{null});
        } catch (Throwable ignored) {
            setBackedOffMoveDeltaMethod = null;
        }
    }



    /** Returns Gravity Mod's current direction as Minecraft's matching world direction. */
    public static Direction getDirection(Entity entity) {
        if (entity == null || !isAvailable() || getDirectionMethod == null
                || getFacingEquivalentMethod == null) {
            return Direction.DOWN;
        }

        try {
            Object gravityDirection = getDirectionMethod.invoke(null, entity);
            Object facing = getFacingEquivalentMethod.invoke(gravityDirection);
            return facing instanceof Direction ? (Direction) facing : Direction.DOWN;
        } catch (Throwable ignored) {
            getFacingEquivalentMethod = null;
            return Direction.DOWN;
        }
    }

    /** Sets one of Gravity Mod's six directions from the equivalent Minecraft Direction. */
    public static void setDirection(Entity target, Direction direction, boolean noTimeout) {
        if (target == null || direction == null || !isAvailable()
                || setDirectionMethod == null || fromDirectionMethod == null) {
            return;
        }

        try {
            Object newDirection = fromDirectionMethod.invoke(null, direction);
            Object currentDirection = getDirectionMethod.invoke(null, target);
            if (newDirection == null || newDirection.equals(currentDirection)) {
                return;
            }
            setDirectionMethod.invoke(null, target, newDirection, noTimeout);
        } catch (Throwable ignored) {
            setDirectionMethod = null;
            fromDirectionMethod = null;
        }
    }

    /** Changes gravity while preserving the entity's velocity in its local gravity frame. */
    public static void setDirectionRotatingVelocity(Entity target, Direction direction, boolean noTimeout) {
        if (target == null || direction == null || !isAvailable()
                || setDirectionMethod == null || fromDirectionMethod == null
                || getDirectionMethod == null || inverseAdjustVecMethod == null
                || adjustVecMethod == null) {
            return;
        }

        try {
            Object oldDirection = getDirectionMethod.invoke(null, target);
            Object newDirection = fromDirectionMethod.invoke(null, direction);
            if (newDirection == null || newDirection.equals(oldDirection)) {
                return;
            }

            Vector3d worldVelocity = target.getDeltaMovement();
            Object localVelocityObject = inverseAdjustVecMethod.invoke(oldDirection, worldVelocity);
            Vector3d localVelocity = localVelocityObject instanceof Vector3d
                    ? (Vector3d) localVelocityObject
                    : worldVelocity;

            setDirectionMethod.invoke(null, target, newDirection, noTimeout);

            Object rotatedVelocityObject = adjustVecMethod.invoke(newDirection, localVelocity);
            if (rotatedVelocityObject instanceof Vector3d) {
                target.setDeltaMovement((Vector3d) rotatedVelocityObject);
                target.hasImpulse = true;
            }
        } catch (Throwable ignored) {
            setDirectionMethod = null;
            fromDirectionMethod = null;
        }
    }


    /** Copies the optional Gravity Mod direction from one entity to another. */
    public static void copyDirection(Entity source, Entity target, boolean noTimeout) {
        if (source == null || target == null || !isAvailable() || setDirectionMethod == null) {
            return;
        }

        try {
            Object sourceDirection = getDirectionMethod.invoke(null, source);
            Object targetDirection = getDirectionMethod.invoke(null, target);
            if (sourceDirection == null || sourceDirection.equals(targetDirection)) {
                return;
            }
            setDirectionMethod.invoke(null, target, sourceDirection, noTimeout);
        } catch (Throwable ignored) {
            // Setter compatibility can fail independently without disabling the working vector transform bridge used by lasers and renderers.
            setDirectionMethod = null;
            downDirection = null;
        }
    }



    /**
     * Returns Gravity Mod's authoritative rigid-body orientation for a cube without invoking
     * Gravity Mod's model-collision helper. Glacier only observes the rigid body and lays its
     * own authored MBC profile onto those axes; Gravity Mod keeps complete ownership of its
     * CubeModelCollisionHelper and rigid-body solver.
     */
    public static CubeRigidTransform getCubeRigidTransform(Entity cube) {
        if (cube == null || !isAvailable() || !ensureCubePhysicsBridge()) {
            return null;
        }
        try {
            Object body = cubeOrientationOfMethod.invoke(null, cube);
            if (body == null) {
                return null;
            }
            Object axisX = cubeBodyAxisXMethod.invoke(body);
            Object axisY = cubeBodyAxisYMethod.invoke(body);
            Object axisZ = cubeBodyAxisZMethod.invoke(body);
            if (!(axisX instanceof Vector3d)
                    || !(axisY instanceof Vector3d)
                    || !(axisZ instanceof Vector3d)) {
                return null;
            }

            // Match Gravity Mod's centreOf()/modelHalfHeight() math without calling its MBC.
            // Both systems use PortalMod's visible 13px cube body scaled from the live entity
            // height, including Resize/Pehkui variants.
            double halfHeight = (13.0D / 16.0D)
                    * (Math.max(1.0E-4D, cube.getBbHeight()) / 0.8D) * 0.5D;
            Vector3d center = cube.position().add(localToWorld(
                    cube, new Vector3d(0.0D, halfHeight, 0.0D)));

            return new CubeRigidTransform(
                    center,
                    (Vector3d)axisX,
                    (Vector3d)axisY,
                    (Vector3d)axisZ
            );
        } catch (Throwable ignored) {
            // Orientation is read-only compatibility data. A missed snapshot simply falls back
            // to Glacier's established yaw/gravity-frame body for this query.
            return null;
        }
    }


    /** Reads Gravity Mod's active rigid-body angular velocity when that API is available. */
    public static Vector3d getCubeAngularVelocity(Entity cube) {
        Object body = getCubeRigidBody(cube);
        if (body == null) return null;
        resolveCubeAngularAccess(body.getClass());
        try {
            if (cubeAngularVelocityGetterMethod != null) {
                Object value = cubeAngularVelocityGetterMethod.invoke(body);
                return value instanceof Vector3d ? (Vector3d)value : null;
            }
            if (cubeAngularVelocityField != null) {
                Object value = cubeAngularVelocityField.get(body);
                return value instanceof Vector3d ? (Vector3d)value : null;
            }
        } catch (Throwable ignored) {
            clearCubeAngularAccess();
        }
        return null;
    }

    /** Writes Gravity Mod's active rigid-body angular velocity without touching its orientation/contact solver. */
    public static boolean setCubeAngularVelocity(Entity cube, Vector3d angularVelocity) {
        if (cube == null || angularVelocity == null) return false;
        Object body = getCubeRigidBody(cube);
        if (body == null) return false;
        resolveCubeAngularAccess(body.getClass());
        try {
            if (cubeAngularVelocitySetterMethod != null) {
                cubeAngularVelocitySetterMethod.invoke(body, angularVelocity);
                return true;
            }
            if (cubeAngularVelocityField != null) {
                cubeAngularVelocityField.set(body, angularVelocity);
                return true;
            }
        } catch (Throwable ignored) {
            clearCubeAngularAccess();
        }
        return false;
    }

    private static Object getCubeRigidBody(Entity cube) {
        if (cube == null || !isAvailable() || !ensureCubePhysicsBridge()) return null;
        try {
            return cubeOrientationOfMethod.invoke(null, cube);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void resolveCubeAngularAccess(Class<?> bodyClass) {
        if (cubeAngularAccessResolved || bodyClass == null) return;
        cubeAngularAccessResolved = true;

        for (Method method : bodyClass.getDeclaredMethods()) {
            String name = method.getName().toLowerCase(java.util.Locale.ROOT);
            boolean angularName = name.contains("omega")
                    || name.contains("spinvelocity")
                    || (name.contains("angular") && name.contains("vel"));
            if (!angularName) continue;
            try {
                method.setAccessible(true);
            } catch (Throwable ignored) {}
            if (method.getParameterCount() == 0 && Vector3d.class.isAssignableFrom(method.getReturnType())) {
                cubeAngularVelocityGetterMethod = method;
            } else if (method.getParameterCount() == 1
                    && Vector3d.class.isAssignableFrom(method.getParameterTypes()[0])) {
                cubeAngularVelocitySetterMethod = method;
            }
        }

        for (Field field : bodyClass.getDeclaredFields()) {
            String name = field.getName().toLowerCase(java.util.Locale.ROOT);
            if (!Vector3d.class.isAssignableFrom(field.getType())
                    || !(name.contains("angular") || name.contains("omega") || name.contains("spinvelocity"))) {
                continue;
            }
            try {
                field.setAccessible(true);
                cubeAngularVelocityField = field;
                break;
            } catch (Throwable ignored) {}
        }
    }

    private static void clearCubeAngularAccess() {
        cubeAngularVelocityGetterMethod = null;
        cubeAngularVelocitySetterMethod = null;
        cubeAngularVelocityField = null;
        cubeAngularAccessResolved = true;
    }

    /** Invalidates the per-tick Gravity Mod ownership cache on a player/Cube dismount. */
    public static void invalidateCubePhysicsControlSnapshot(Entity cube) {
        if (cube == null) return;
        synchronized (CUBE_CONTROL_CACHE) {
            CUBE_CONTROL_CACHE.remove(cube);
        }
    }

    /** True while Gravity Mod's cube-physics system owns (or is about to own) this cube. */
    public static boolean isCubePhysicsControlling(Entity cube) {
        if (cube == null || !isAvailable() || !ensureCubePhysicsBridge()) {
            return false;
        }
        try {
            // The server ownership decision is pure but this method is queried from several
            // Glacier collision paths in one tick. Cache that read so Glacier does not hammer
            // Gravity Mod reflectively or perturb the timing of its otherwise-smooth solver.
            if (cube.level != null && !cube.level.isClientSide && cubeControlsMethod != null) {
                long gameTime = cube.level.getGameTime();
                synchronized (CUBE_CONTROL_CACHE) {
                    CubeControlSnapshot cached = CUBE_CONTROL_CACHE.get(cube);
                    if (cached != null && cached.gameTime == gameTime) {
                        return cached.controlling;
                    }
                }

                Object controls = cubeControlsMethod.invoke(null, cube);
                boolean controlling = controls instanceof Boolean && (Boolean)controls;
                synchronized (CUBE_CONTROL_CACHE) {
                    CUBE_CONTROL_CACHE.put(cube, new CubeControlSnapshot(gameTime, controlling));
                }
                return controlling;
            }

            // Clients never call controls(): Gravity Mod's synchronized rigid body is the
            // authoritative signal there. This remains observation-only.
            return cubeOrientationOfMethod.invoke(null, cube) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean ensureCubePhysicsBridge() {
        if (cubePhysicsBridgeAvailable != null) {
            return cubePhysicsBridgeAvailable;
        }
        synchronized (GravityModCompat.class) {
            if (cubePhysicsBridgeAvailable != null) {
                return cubePhysicsBridgeAvailable;
            }
            try {
                ClassLoader loader = GravityModCompat.class.getClassLoader();
                Class<?> cubePhysics = Class.forName(CUBE_PHYSICS_CLASS, false, loader);

                cubeControlsMethod = cubePhysics.getMethod("controls", Entity.class);
                cubeOrientationOfMethod = cubePhysics.getMethod("orientationOf", Entity.class);

                Class<?> cubeRigidBody = cubeOrientationOfMethod.getReturnType();
                cubeBodyAxisXMethod = cubeRigidBody.getMethod("axisX");
                cubeBodyAxisYMethod = cubeRigidBody.getMethod("axisY");
                cubeBodyAxisZMethod = cubeRigidBody.getMethod("axisZ");
                cubePhysicsBridgeAvailable = true;
            } catch (Throwable ignored) {
                disableCubePhysicsBridge();
            }
            return Boolean.TRUE.equals(cubePhysicsBridgeAvailable);
        }
    }

    private static void disableCubePhysicsBridge() {
        cubePhysicsBridgeAvailable = false;
        cubeControlsMethod = null;
        cubeOrientationOfMethod = null;
        cubeBodyAxisXMethod = null;
        cubeBodyAxisYMethod = null;
        cubeBodyAxisZMethod = null;
        cubeAngularVelocityGetterMethod = null;
        cubeAngularVelocitySetterMethod = null;
        cubeAngularVelocityField = null;
        cubeAngularAccessResolved = false;
        synchronized (CUBE_CONTROL_CACHE) {
            CUBE_CONTROL_CACHE.clear();
        }
    }

    private static final class CubeControlSnapshot {
        final long gameTime;
        final boolean controlling;

        CubeControlSnapshot(long gameTime, boolean controlling) {
            this.gameTime = gameTime;
            this.controlling = controlling;
        }
    }

    /** Immutable orientation/centre snapshot copied from Gravity Mod's active rigid body. */
    public static final class CubeRigidTransform {
        public final Vector3d center;
        public final Vector3d axisX;
        public final Vector3d axisY;
        public final Vector3d axisZ;

        private CubeRigidTransform(Vector3d center,
                                   Vector3d axisX,
                                   Vector3d axisY,
                                   Vector3d axisZ) {
            this.center = center;
            this.axisX = axisX;
            this.axisY = axisY;
            this.axisZ = axisZ;
        }
    }

    /** True when MysteryMayhem's Gravity Mod is actually loaded. */
    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** Gravity Mod 3.0.0 publishes these limits on IGravityCapability; reflect them so the GUI follows the installed build. */
    public static double getMinStrengthLimit() {
        resolveStrengthLimits();
        return minStrengthLimit == null ? 0.0D : minStrengthLimit;
    }

    /** Gravity Mod 3.0.0 publishes these limits on IGravityCapability; reflect them so the GUI follows the installed build. */
    public static double getMaxStrengthLimit() {
        resolveStrengthLimits();
        return maxStrengthLimit == null ? 10.0D : maxStrengthLimit;
    }

    private static void resolveStrengthLimits() {
        if (minStrengthLimit != null && maxStrengthLimit != null) return;
        synchronized (GravityModCompat.class) {
            if (minStrengthLimit != null && maxStrengthLimit != null) return;
            double min = 0.0D;
            double max = 10.0D;
            if (ModList.get().isLoaded(MOD_ID)) {
                try {
                    Class<?> capability = Class.forName(GRAVITY_CAPABILITY_INTERFACE_CLASS, false,
                            GravityModCompat.class.getClassLoader());
                    Object minValue = capability.getField("MIN_STRENGTH").get(null);
                    Object maxValue = capability.getField("MAX_STRENGTH").get(null);
                    if (minValue instanceof Number) min = ((Number)minValue).doubleValue();
                    if (maxValue instanceof Number) max = ((Number)maxValue).doubleValue();
                } catch (Throwable ignored) {
                    // The uploaded Gravity Mod 3.0.0 source defines 0.0D..10.0D; keep those exact limits as fallback.
                }
            }
            minStrengthLimit = min;
            maxStrengthLimit = max;
        }
    }

    /** Returns Gravity Mod's current gravity-strength multiplier, or vanilla 1.0 when unavailable. */
    public static double getStrength(Entity entity) {
        if (entity == null || !isAvailable() || getStrengthMethod == null) {
            return 1.0D;
        }
        try {
            Object value = getStrengthMethod.invoke(null, entity);
            return value instanceof Number ? ((Number)value).doubleValue() : 1.0D;
        } catch (Throwable ignored) {
            getStrengthMethod = null;
            return 1.0D;
        }
    }

    /** Sets Gravity Mod's gravity-strength multiplier without changing the current direction. */
    public static void setStrength(Entity entity, double strength) {
        if (entity == null || !Double.isFinite(strength) || !isAvailable() || setStrengthMethod == null) {
            return;
        }
        try {
            setStrengthMethod.invoke(null, entity, strength);
        } catch (Throwable ignored) {
            setStrengthMethod = null;
        }
    }

    /** Resets an entity to Gravity Mod's canonical DOWN direction. */
    public static void setDownDirection(Entity target, boolean noTimeout) {
        if (target == null || !isAvailable() || setDirectionMethod == null || downDirection == null) {
            return;
        }

        try {
            Object currentDirection = getDirectionMethod.invoke(null, target);
            if (downDirection.equals(currentDirection)) {
                return;
            }
            setDirectionMethod.invoke(null, target, downDirection, noTimeout);
        } catch (Throwable ignored) {
            // Setter compatibility can fail independently without disabling the vector conversion bridge.
            setDirectionMethod = null;
            downDirection = null;
        }
    }

    private static boolean isAvailable() {
        if (available != null) {
            return available;
        }

        synchronized (GravityModCompat.class) {
            if (available != null) {
                return available;
            }

            if (!ModList.get().isLoaded(MOD_ID)) {
                available = false;
                return false;
            }

            try {
                ClassLoader loader = GravityModCompat.class.getClassLoader();
                Class<?> gravityApi = Class.forName(GRAVITY_API_CLASS, false, loader);
                Class<?> gravityDirection = Class.forName(GRAVITY_DIRECTION_CLASS, false, loader);

                getDirectionMethod = gravityApi.getMethod("getDirection", Entity.class);
                try {
                    getStrengthMethod = gravityApi.getMethod("getStrength", Entity.class);
                    setStrengthMethod = gravityApi.getMethod("setStrength", Entity.class, double.class);
                } catch (Throwable ignored) {
                    getStrengthMethod = null;
                    setStrengthMethod = null;
                }
                adjustVecMethod = gravityDirection.getMethod("adjustVec", Vector3d.class);
                inverseAdjustVecMethod = gravityDirection.getMethod("inverseAdjustVec", Vector3d.class);
                setDirectionMethod = gravityApi.getMethod(
                        "setDirection", Entity.class, gravityDirection, boolean.class);
                fromDirectionMethod = gravityDirection.getMethod("fromDirection", Direction.class);
                getFacingEquivalentMethod = gravityDirection.getMethod("getFacingEquivalent");
                try {
                    Class<?> backedOffHolder = Class.forName(
                            "uk.co.mysterymayhem.gravitymod.util.IGravityBackedOffMoveHolder",
                            false, loader);
                    getBackedOffMoveDeltaMethod = backedOffHolder.getMethod(
                            "gravitymod$getBackedOffMoveDelta");
                    setBackedOffMoveDeltaMethod = backedOffHolder.getMethod(
                            "gravitymod$setBackedOffMoveDelta", Vector3d.class);
                } catch (Throwable ignored) {
                    getBackedOffMoveDeltaMethod = null;
                    setBackedOffMoveDeltaMethod = null;
                }
                try {
                    Class<?> collisionHelper = Class.forName(
                            PORTAL_MOD_COLLISION_HELPER_CLASS, false, loader);
                    additionalCollisionsMethod = collisionHelper.getMethod(
                            "additionalCollisions",
                            Entity.class,
                            Vector3d.class,
                            gravityDirection
                    );
                } catch (Throwable ignored) {
                    additionalCollisionsMethod = null;
                }
                downDirection = gravityDirection.getField("DOWN").get(null);
                available = true;
            } catch (Throwable ignored) {
                disable();
            }

            return Boolean.TRUE.equals(available);
        }
    }

    private static void disable() {
        available = false;
        getDirectionMethod = null;
        getStrengthMethod = null;
        setStrengthMethod = null;
        adjustVecMethod = null;
        inverseAdjustVecMethod = null;
        setDirectionMethod = null;
        fromDirectionMethod = null;
        getFacingEquivalentMethod = null;
        getBackedOffMoveDeltaMethod = null;
        setBackedOffMoveDeltaMethod = null;
        additionalCollisionsMethod = null;
        intendedMoveDeltaField = null;
        allowedMoveDeltaField = null;
        downDirection = null;
        disableCubePhysicsBridge();
    }
}
