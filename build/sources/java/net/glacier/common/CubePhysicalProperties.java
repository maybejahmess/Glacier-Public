package net.glacier.common;

import net.glacier.collision.ModelCubeCollisionDimensions;
import net.glacier.compat.GravityModCompat;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.BoulderCube;

/** Shared physical properties for PortalMod/Glacier cubes. */
public final class CubePhysicalProperties {
    public static final double NORMAL_CUBE_WIDTH = 0.8D;
    public static final double NORMAL_CUBE_WEIGHT = 1.0D;
    public static final double NORMAL_HOLD_DISTANCE = 1.5D;

    public static final String WEIGHT_NBT_KEY = "GlacierCubeWeight";
    public static final double MIN_WEIGHT = 0.25D;
    public static final double MAX_WEIGHT = 10.0D;
    private static final double MIN_SCALE = 0.05D;
    private static final double MAX_SCALE = 16.0D;

    /* PortalMod builds its held ray from a fresh player-look direction each tick. */
    /* Held heaviness is based on linear size rather than literal volume. */
    private static final double HEAVY_DIRECTION_FOLLOW_STRENGTH = 1.40D;
    private static final double HEAVY_DIRECTION_FOLLOW_EXPONENT = 1.50D;
    private static final double MIN_HEAVY_DIRECTION_FOLLOW_FRACTION = 0.18D;
    private static final double HEAVY_ORIGIN_FOLLOW_STRENGTH = 0.75D;
    private static final double HEAVY_ORIGIN_FOLLOW_EXPONENT = 1.25D;
    private static final double MIN_HEAVY_ORIGIN_FOLLOW_FRACTION = 0.30D;
    private static final double MAX_HEAVY_ORIGIN_SMOOTH_DELTA = 1.5D;
    private static final double MAX_HEAVY_RELEASE_TOLERANCE = 2.0D;
    private static final double HEAVY_RELEASE_TOLERANCE_PER_EXTRA_SCALE = 0.5D;
    private static final double HOLD_DISTANCE_PER_EXTRA_SCALE = NORMAL_CUBE_WIDTH * 0.5D;
    private static final double EXTRA_FORWARD_CLEARANCE_PER_EXTRA_SCALE = 0.25D;
    private static final double MAX_EXTRA_FORWARD_CLEARANCE = 0.5D;
    private static final double MIN_HOLD_DISTANCE = 0.75D;
    private static final double PORTALMOD_NORMAL_CENTER_OFFSET_Y = NORMAL_CUBE_WIDTH * 0.5D;
    private static final double PORTALMOD_THROW_STRENGTH = 0.3D;
    private static final double MIN_HEAVY_THROW_STRENGTH = 0.035D;
    private static final double MAX_LIGHT_THROW_STRENGTH = 1.20D;

    private CubePhysicalProperties() {
    }

    /** Returns the live model/collision width, including Resize and Copy forms. */
    public static double getPhysicalWidth(Cube cube) {
        if (cube == null) {
            return NORMAL_CUBE_WIDTH;
        }

        double width = cube.getBbWidth();
        if (cube instanceof ModelCubeCollisionDimensions) {
            double provided = ((ModelCubeCollisionDimensions)cube).glacier$getModelCollisionWidth();
            if (Double.isFinite(provided) && provided > 0.0D) {
                width = provided;
            }
        }

        if (!Double.isFinite(width) || width <= 0.0D) {
            return NORMAL_CUBE_WIDTH;
        }
        return width;
    }

    /** Returns the live model/collision height, including Resize and Copy forms. */
    public static double getPhysicalHeight(Cube cube) {
        if (cube == null) {
            return NORMAL_CUBE_WIDTH;
        }

        double height = cube.getBbHeight();
        if (cube instanceof ModelCubeCollisionDimensions) {
            double provided = ((ModelCubeCollisionDimensions)cube).glacier$getModelCollisionHeight();
            if (Double.isFinite(provided) && provided > 0.0D) {
                height = provided;
            }
        }

        if (!Double.isFinite(height) || height <= 0.0D) {
            return NORMAL_CUBE_WIDTH;
        }
        return height;
    }

    /** Linear size relative to a normal 0.8-block storage cube. */
    public static double getLinearScale(Cube cube) {
        return clamp(getPhysicalWidth(cube) / NORMAL_CUBE_WIDTH, MIN_SCALE, MAX_SCALE);
    }

    /** Native slider default derived from the cube's current physical size. */
    public static double getDefaultWeight(Cube cube) {
        if (cube instanceof BoulderCube) {
            return clamp(BoulderCube.DEFAULT_WEIGHT, MIN_WEIGHT, MAX_WEIGHT);
        }
        return clamp(getLinearScale(cube), MIN_WEIGHT, MAX_WEIGHT);
    }

    /** Returns the synchronized explicit override, or the size-derived default. */
    public static double getWeight(Cube cube) {
        if (cube == null) {
            return NORMAL_CUBE_WEIGHT;
        }

        if (cube instanceof CubeWeightState) {
            float configured = ((CubeWeightState)cube).glacier$getConfiguredWeight();
            if (Float.isFinite(configured) && configured > 0.0F) {
                return clamp(configured, MIN_WEIGHT, MAX_WEIGHT);
            }
        }

        // Backward compatibility for any entities that received a direct Forge persistent-data override before the synchronized slider existed.
        CompoundNBT persistent = cube.getPersistentData();
        if (persistent != null && persistent.contains(WEIGHT_NBT_KEY, 99)) {
            double explicit = persistent.getDouble(WEIGHT_NBT_KEY);
            if (Double.isFinite(explicit) && explicit > 0.0D) {
                double clamped = clamp(explicit, MIN_WEIGHT, MAX_WEIGHT);
                if (cube instanceof CubeWeightState) {
                    ((CubeWeightState)cube).glacier$setConfiguredWeight((float)clamped);
                }
                persistent.remove(WEIGHT_NBT_KEY);
                return clamped;
            }
        }

        return getDefaultWeight(cube);
    }

    public static boolean hasWeightOverride(Cube cube) {
        return cube instanceof CubeWeightState
                && ((CubeWeightState)cube).glacier$getConfiguredWeight() > 0.0F;
    }

    /** Stores an explicit synchronized weight in the Ice Pick slider range. */
    public static void setWeight(Cube cube, double weight) {
        if (cube == null || !(cube instanceof CubeWeightState) || !Double.isFinite(weight)) {
            return;
        }
        ((CubeWeightState)cube).glacier$setConfiguredWeight(
                (float)clamp(weight, MIN_WEIGHT, MAX_WEIGHT));
        cube.getPersistentData().remove(WEIGHT_NBT_KEY);
    }

    /** Clears the explicit override and returns the cube to its current native default. */
    public static void clearWeight(Cube cube) {
        if (cube instanceof CubeWeightState) {
            ((CubeWeightState)cube).glacier$setConfiguredWeight(0.0F);
        }
        if (cube != null) {
            cube.getPersistentData().remove(WEIGHT_NBT_KEY);
        }
    }

    public static void saveWeight(Cube cube, CompoundNBT nbt) {
        if (cube == null || nbt == null) return;
        if (hasWeightOverride(cube)) nbt.putDouble(WEIGHT_NBT_KEY, getWeight(cube));
        else nbt.remove(WEIGHT_NBT_KEY);
    }

    public static void loadWeight(Cube cube, CompoundNBT nbt) {
        if (cube == null || nbt == null) return;
        if (nbt.contains(WEIGHT_NBT_KEY, 99)) setWeight(cube, nbt.getDouble(WEIGHT_NBT_KEY));
        else clearWeight(cube);
    }

    /** Replaces PortalMod's hard-coded 1.5-block look-vector multiplier only for Cubes. */
    public static double getHoldDistance(Cube cube) {
        double scale = getLinearScale(cube);
        double extraScale = Math.max(0.0D, scale - 1.0D);
        double extraForwardClearance = Math.min(
                MAX_EXTRA_FORWARD_CLEARANCE,
                extraScale * EXTRA_FORWARD_CLEARANCE_PER_EXTRA_SCALE
        );
        return Math.max(
                MIN_HOLD_DISTANCE,
                NORMAL_HOLD_DISTANCE
                        + extraScale * HOLD_DISTANCE_PER_EXTRA_SCALE
                        + extraForwardClearance
        );
    }

    /** Returns the intentional difference between PortalMod's normal bottom-anchored Cube position and Glacier's physical-centre anchor. */
    public static Vector3d getHeldCenterCorrection(Cube cube) {
        if (cube == null || cube.getBoundingBox() == null) {
            return Vector3d.ZERO;
        }

        Vector3d actualCenterOffset = GravityModCompat.localToWorld(
                cube,
                new Vector3d(0.0D, getPhysicalHeight(cube) * 0.5D, 0.0D)
        );
        Vector3d portalModNormalCenterOffset = GravityModCompat.localToWorld(
                cube,
                new Vector3d(0.0D, PORTALMOD_NORMAL_CENTER_OFFSET_Y, 0.0D)
        );
        Vector3d correction = actualCenterOffset.subtract(portalModNormalCenterOffset);
        if (!Double.isFinite(correction.x)
                || !Double.isFinite(correction.y)
                || !Double.isFinite(correction.z)) {
            return Vector3d.ZERO;
        }
        return correction;
    }

    /** PortalMod lowers its holding ray by 0.4 blocks because the normal 0.8-block Cube position is at the bottom of its box. */
    public static Vector3d centerHeldMovementOnCube(Cube cube, Vector3d requestedMovement) {
        if (cube == null || requestedMovement == null || cube.getBoundingBox() == null) {
            return requestedMovement;
        }
        return requestedMovement.subtract(getHeldCenterCorrection(cube));
    }

    /** Slows the direction of PortalMod's own held look vector. */
    public static Vector3d getHeavyHeldDirection(Cube cube,
                                                  Vector3d previousDirection,
                                                  Vector3d requestedDirection,
                                                  boolean snapToRequested) {
        if (requestedDirection == null || requestedDirection.lengthSqr() <= 1.0E-12D) {
            return previousDirection == null ? Vector3d.ZERO : previousDirection;
        }

        Vector3d requested = requestedDirection.normalize();
        if (snapToRequested || previousDirection == null
                || previousDirection.lengthSqr() <= 1.0E-12D) {
            return requested;
        }

        double weight = getHeldResponseWeight(cube);
        if (weight <= NORMAL_CUBE_WEIGHT + 1.0E-6D) {
            return requested;
        }

        Vector3d previous = previousDirection.normalize();
        double excessWeight = Math.max(0.0D, weight - NORMAL_CUBE_WEIGHT);
        double followFraction = 1.0D / (1.0D + HEAVY_DIRECTION_FOLLOW_STRENGTH
                * Math.pow(excessWeight, HEAVY_DIRECTION_FOLLOW_EXPONENT));
        followFraction = clamp(
                followFraction,
                MIN_HEAVY_DIRECTION_FOLLOW_FRACTION,
                1.0D
        );
        return slerpDirection(previous, requested, followFraction);
    }

    /** Applies held weight to the origin of PortalMod's holding ray. */
    public static Vector3d getHeavyHeldOrigin(Cube cube,
                                               Vector3d previousOrigin,
                                               Vector3d requestedOrigin,
                                               boolean snapToRequested) {
        if (requestedOrigin == null) {
            return previousOrigin == null ? Vector3d.ZERO : previousOrigin;
        }
        if (snapToRequested || previousOrigin == null) {
            return requestedOrigin;
        }

        Vector3d delta = requestedOrigin.subtract(previousOrigin);
        if (!Double.isFinite(delta.x)
                || !Double.isFinite(delta.y)
                || !Double.isFinite(delta.z)
                || delta.lengthSqr() > MAX_HEAVY_ORIGIN_SMOOTH_DELTA
                        * MAX_HEAVY_ORIGIN_SMOOTH_DELTA) {
            return requestedOrigin;
        }

        double weight = getHeldResponseWeight(cube);
        if (weight <= NORMAL_CUBE_WEIGHT + 1.0E-6D) {
            return requestedOrigin;
        }

        double excessWeight = Math.max(0.0D, weight - NORMAL_CUBE_WEIGHT);
        double followFraction = 1.0D / (1.0D + HEAVY_ORIGIN_FOLLOW_STRENGTH
                * Math.pow(excessWeight, HEAVY_ORIGIN_FOLLOW_EXPONENT));
        followFraction = clamp(
                followFraction,
                MIN_HEAVY_ORIGIN_FOLLOW_FRACTION,
                1.0D
        );
        return previousOrigin.add(delta.scale(followFraction));
    }

    private static Vector3d slerpDirection(Vector3d from,
                                            Vector3d to,
                                            double fraction) {
        double t = clamp(fraction, 0.0D, 1.0D);
        if (t <= 0.0D) {
            return from;
        }
        if (t >= 1.0D) {
            return to;
        }

        double dot = clamp(from.dot(to), -1.0D, 1.0D);
        if (dot > 0.9995D) {
            Vector3d linear = from.scale(1.0D - t).add(to.scale(t));
            return linear.lengthSqr() <= 1.0E-12D ? to : linear.normalize();
        }

        if (dot < -0.9995D) {
            Vector3d seed = Math.abs(from.x) < 0.75D
                    ? new Vector3d(1.0D, 0.0D, 0.0D)
                    : new Vector3d(0.0D, 1.0D, 0.0D);
            Vector3d tangent = seed.subtract(from.scale(seed.dot(from)));
            if (tangent.lengthSqr() <= 1.0E-12D) {
                tangent = new Vector3d(0.0D, 0.0D, 1.0D);
            }
            tangent = tangent.normalize();
            double angle = Math.PI * t;
            return from.scale(Math.cos(angle))
                    .add(tangent.scale(Math.sin(angle)))
                    .normalize();
        }

        double angle = Math.acos(dot);
        double sinAngle = Math.sin(angle);
        double fromScale = Math.sin((1.0D - t) * angle) / sinAngle;
        double toScale = Math.sin(t * angle) / sinAngle;
        return from.scale(fromScale).add(to.scale(toScale)).normalize();
    }

    /** Compatibility passthrough retained for older call sites and overlays. */
    public static Vector3d limitHeldMovement(Cube cube, Vector3d requestedMovement) {
        return requestedMovement;
    }

    /** Actual centred target error a held Cube may accumulate before PortalMod's normal greater-than-one release comparison fires. */
    public static double getHeldReleaseTolerance(Cube cube) {
        double extraWeight = Math.max(0.0D, getHeldResponseWeight(cube) - NORMAL_CUBE_WEIGHT);
        return clamp(
                1.0D + extraWeight * HEAVY_RELEASE_TOLERANCE_PER_EXTRA_SCALE,
                1.0D,
                MAX_HEAVY_RELEASE_TOLERANCE
        );
    }

    private static double getHeldResponseWeight(Cube cube) {
        double weight = getWeight(cube);
        if (cube instanceof BoulderCube) {
            weight *= BoulderCube.HELD_INERTIA_MULTIPLIER;
        }
        return clamp(weight, MIN_WEIGHT, MAX_WEIGHT);
    }

    /** Portal-gun left-click throw strength from the configured Cube weight. */
    public static double getPortalGunThrowStrength(Cube cube) {
        double weight = getWeight(cube);
        if (weight <= NORMAL_CUBE_WEIGHT + 1.0E-6D) {
            return clamp(
                    PORTALMOD_THROW_STRENGTH / Math.max(weight, MIN_WEIGHT),
                    PORTALMOD_THROW_STRENGTH,
                    MAX_LIGHT_THROW_STRENGTH
            );
        }
        return clamp(
                PORTALMOD_THROW_STRENGTH / weight,
                MIN_HEAVY_THROW_STRENGTH,
                PORTALMOD_THROW_STRENGTH
        );
    }

    public static boolean isThreeXOrLarger(Cube cube) {
        return getLinearScale(cube) >= 2.95D;
    }

    /** Three-times-normal weight and above owns the lethal heavy-cube crush behavior. */
    public static boolean isMaximumWeight(Cube cube) {
        return getWeight(cube) >= 2.95D;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
