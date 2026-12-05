package net.glacier.common;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.compat.PehkuiCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.AbstractResizeCube;
import net.portalmod.common.sorted.cube.glacier.BoulderCube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.core.math.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Holds the short-lived state for PortalMod's client-side held-Cube ride tick. */
public final class CubeHoldDistanceContext {
    private static final double PORTALMOD_HOLD_DISTANCE = 1.5D;
    private static final double DISTANCE_EPSILON = 1.0E-7D;
    private static final double RESIZE_MAX_RAY_DISTANCE = 64.0D;
    private static final float RESIZE_MIN_SCALE = 0.25F;
    private static final float RESIZE_MAX_SCALE = 1.7F;
    private static final float RESIZE_SHRINK_EPSILON = 0.015F;
    private static final int RESIZE_SHRINK_RELEASE_GUARD_TICKS = 3;
    private static final double GUARDED_RELEASE_DISTANCE = 0.999D;
    private static final double HEAVY_OUT_OF_VIEW_MIN_WEIGHT = 2.95D;
    private static final double HEAVY_OUT_OF_VIEW_DOT = 0.20D;
    private static final double FORCED_RELEASE_DISTANCE = 1.01D;

    private static final ThreadLocal<ActiveHold> ACTIVE = new ThreadLocal<>();
    private static final Map<Cube, HoldHistory> HISTORY =
            Collections.synchronizedMap(new WeakHashMap<>());

    private CubeHoldDistanceContext() {
    }

    /** Called at the very end of Cube#tick while PortalMod is holding the cube. */
    public static void armAfterCubeTick(Cube cube) {
        if (cube == null
                || cube.level == null
                || !cube.level.isClientSide
                || !cube.isPassenger()
                || !(cube.getVehicle() instanceof PlayerEntity)) {
            ActiveHold active = ACTIVE.get();
            if (active != null && active.cube == cube) {
                ACTIVE.remove();
            }
            if (cube != null) {
                synchronized (HISTORY) {
                    HoldHistory history = HISTORY.get(cube);
                    if (history != null) {
                        history.wasHeldLastCubeTick = false;
                    }
                }
            }
            return;
        }

        Entity holder = cube.getVehicle();
        HoldHistory history;
        boolean newPickup;
        synchronized (HISTORY) {
            history = HISTORY.get(cube);
            if (history == null) {
                history = new HoldHistory();
                HISTORY.put(cube, history);
            }

            newPickup = !history.wasHeldLastCubeTick
                    || history.holderEntityId != holder.getId()
                    || cube.tickCount - history.lastHeldCubeTick > 1;
            if (newPickup) {
                // Let PortalMod reach the farther target before weight lag is allowed to participate in its target-error release check.
                history.acquisitionGraceMoves = 2;
                history.heldDirection = null;
                history.heldEyeOrigin = null;
                resetResizeShrinkGuard(history);
            }
            history.holderEntityId = holder.getId();
            history.lastHeldCubeTick = cube.tickCount;
            history.wasHeldLastCubeTick = true;
        }

        updateResizeShrinkGuard(cube, (PlayerEntity)holder, history, newPickup);
        ACTIVE.set(new ActiveHold(cube, history));
    }

    /** Called only by the direct TestElementEntity#rideTick redirect. */
    public static Vec3 buildDirectPortalModHeldVector(Cube cube,
                                                       Vec3 direction,
                                                       double originalDistance) {
        if (cube == null || direction == null) {
            return direction == null ? null : direction.mul(originalDistance);
        }

        armAfterCubeTick(cube);
        double adjustedDistance = preparePortalModHoldVector(
                direction,
                originalDistance
        );
        return direction.mul(adjustedDistance);
    }

    /** Builds PortalMod's final held target from a weighted eye origin and the already weighted/distance-adjusted riding vector. */
    public static Vec3 buildDirectPortalModHeldTarget(Cube cube,
                                                       Vec3 eyeOrigin,
                                                       Vec3 ridingVector) {
        if (eyeOrigin == null) {
            return ridingVector == null ? null : ridingVector.clone();
        }
        if (cube == null || ridingVector == null) {
            return ridingVector == null ? eyeOrigin : eyeOrigin.add(ridingVector);
        }

        ActiveHold active = ACTIVE.get();
        if (active == null || active.cube != cube || !active.distanceConsumed) {
            return eyeOrigin.add(ridingVector);
        }

        Vector3d requestedOrigin = new Vector3d(eyeOrigin.x, eyeOrigin.y, eyeOrigin.z);
        Vector3d heldOrigin = CubePhysicalProperties.getHeavyHeldOrigin(
                cube,
                active.history.heldEyeOrigin,
                requestedOrigin,
                active.snapTargetOrigin
        );
        active.history.heldEyeOrigin = heldOrigin;
        return new Vec3(heldOrigin).add(ridingVector);
    }

    /** Owns PortalMod's exact held-Cube look-vector multiplication. */
    public static double preparePortalModHoldVector(Vec3 direction,
                                                    double originalDistance) {
        ActiveHold active = ACTIVE.get();
        if (active == null || active.distanceConsumed || direction == null) {
            return originalDistance;
        }
        if (Math.abs(originalDistance - PORTALMOD_HOLD_DISTANCE) > DISTANCE_EPSILON) {
            return originalDistance;
        }

        Vector3d requestedDirection = new Vector3d(direction.x, direction.y, direction.z);
        Vector3d heldDirection = requestedDirection;
        if (requestedDirection.lengthSqr() > 1.0E-12D) {
            requestedDirection = requestedDirection.normalize();
            boolean snapToAim = active.history.acquisitionGraceMoves > 0;
            active.snapTargetOrigin = snapToAim;
            if (snapToAim) {
                /* Consume pickup grace in the confirmed PortalMod Vec3 hook. */
                active.history.acquisitionGraceMoves--;
            }
            heldDirection = CubePhysicalProperties.getHeavyHeldDirection(
                    active.cube,
                    active.history.heldDirection,
                    requestedDirection,
                    snapToAim
            );
            active.history.heldDirection = heldDirection;
            direction.x = heldDirection.x;
            direction.y = heldDirection.y;
            direction.z = heldDirection.z;
        }

        active.distanceConsumed = true;
        return CubePhysicalProperties.getHoldDistance(active.cube);
    }

    /** True only for the Entity#move immediately following the held-ray build. */
    public static boolean isExpectedHeldMove(Cube cube) {
        ActiveHold active = ACTIVE.get();
        return active != null && active.cube == cube && active.distanceConsumed;
    }

    /** Applies centre anchoring and consumes the one-use move context. */
    public static Vector3d consumeHeldMovement(Cube cube, Vector3d requestedMovement) {
        ActiveHold active = ACTIVE.get();
        if (active == null || active.cube != cube || !active.distanceConsumed) {
            return requestedMovement;
        }

        active.movementConsumed = true;
        active.centerCorrection = CubePhysicalProperties.getHeldCenterCorrection(cube);
        Vector3d centeredMovement = requestedMovement == null
                ? Vector3d.ZERO
                : requestedMovement.subtract(active.centerCorrection);
        /* Weight is already represented in PortalMod's held direction and eye origin before ridingPos is built. */
        return centeredMovement;
    }

    /** Called from Entity#move RETURN immediately before PortalMod's check. */
    public static void markHeldMoveFinished(Cube cube) {
        ActiveHold active = ACTIVE.get();
        if (active != null && active.cube == cube && active.movementConsumed) {
            active.moveFinished = true;
        }
    }

    /** Corrects only PortalMod's held-target distance check after the identified Cube move. */
    public static double adjustPortalModReleaseDistance(Vector3d from,
                                                         Vector3d to,
                                                         double rawDistance) {
        ActiveHold active = ACTIVE.get();
        if (active == null
                || !active.movementConsumed
                || !active.moveFinished
                || from == null
                || to == null
                || !Double.isFinite(rawDistance)) {
            return rawDistance;
        }

        Vector3d cubePosition = active.cube.position();
        boolean fromIsCube = approximatelySamePosition(from, cubePosition);
        boolean toIsCube = approximatelySamePosition(to, cubePosition);
        if (!fromIsCube && !toIsCube) {
            return rawDistance;
        }

        Vector3d cubeToTarget = fromIsCube
                ? from.subtract(to)
                : to.subtract(from);
        Vector3d correctedError = cubeToTarget.add(active.centerCorrection);
        double correctedDistance = correctedError.length();
        boolean guardResizeShrink = active.history.resizeShrinkReleaseGuardTicks > 0;
        boolean forceOutOfViewRelease = active.history.acquisitionGraceMoves <= 0
                && isHeavyCubeOutsideHolderView(active.cube);
        double releaseTolerance = CubePhysicalProperties.getHeldReleaseTolerance(active.cube);
        ACTIVE.remove();

        if (!Double.isFinite(correctedDistance)
                || !Double.isFinite(releaseTolerance)
                || releaseTolerance <= 0.0D) {
            return rawDistance;
        }

        /* PortalMod compares the returned distance against 1. */
        double normalizedDistance = correctedDistance / releaseTolerance;

        /* A maximum-size Resize Cube cannot immediately move to a steep downward target because its model body hits the floor. */
        if (forceOutOfViewRelease) {
            return Math.max(normalizedDistance, FORCED_RELEASE_DISTANCE);
        }
        return guardResizeShrink
                ? Math.min(normalizedDistance, GUARDED_RELEASE_DISTANCE)
                : normalizedDistance;
    }

    /** A genuinely heavy Cube is allowed to trail while it remains in front of the holder, but a fast turn may not keep dragging it behind the camera. */
    private static boolean isHeavyCubeOutsideHolderView(Cube cube) {
        if (cube == null
                || (!(cube instanceof BoulderCube)
                    && !(CubePhysicalProperties.isThreeXOrLarger(cube))
                    && CubePhysicalProperties.getWeight(cube) < HEAVY_OUT_OF_VIEW_MIN_WEIGHT)
                || !(cube.getVehicle() instanceof PlayerEntity)) {
            return false;
        }

        PlayerEntity holder = (PlayerEntity)cube.getVehicle();
        Vector3d eye = holder.getEyePosition(1.0F);
        Vector3d view = holder.getViewVector(1.0F);
        if (view == null || view.lengthSqr() <= 1.0E-12D) {
            return false;
        }

        net.minecraft.util.math.AxisAlignedBB physicalBounds =
                ModelCubeCollisionResolver.getPhysicalBounds(cube);
        Vector3d center = physicalBounds != null
                ? physicalBounds.getCenter()
                : cube.getBoundingBox().getCenter();
        Vector3d eyeToCube = center.subtract(eye);
        if (eyeToCube.lengthSqr() <= 0.25D) {
            return false;
        }
        return view.normalize().dot(eyeToCube.normalize()) < HEAVY_OUT_OF_VIEW_DOT;
    }

    private static void updateResizeShrinkGuard(Cube cube,
                                                 PlayerEntity holder,
                                                 HoldHistory history,
                                                 boolean newPickup) {
        if (!isDynamicResizeCube(cube) || !PehkuiCompat.isLoaded()) {
            resetResizeShrinkGuard(history);
            return;
        }

        float currentScale = clampResizeScale(PehkuiCompat.getScale(
                cube,
                (float)CubePhysicalProperties.getLinearScale(cube)
        ));
        double currentDistance = getResizeLookDistance(cube, holder, history);

        if (newPickup || !history.resizeGrabInitialized) {
            history.resizeGrabInitialized = true;
            history.resizeGrabScale = currentScale;
            history.resizeGrabDistance = Math.max(0.25D, currentDistance);
            history.resizeShrinkReleaseGuardTicks = 0;
            return;
        }

        float targetScale = clampResizeScale((float)(
                history.resizeGrabScale
                        * (currentDistance / history.resizeGrabDistance)
        ));
        boolean activelyShrinking = targetScale
                < currentScale - RESIZE_SHRINK_EPSILON;
        if (activelyShrinking) {
            history.resizeShrinkReleaseGuardTicks =
                    RESIZE_SHRINK_RELEASE_GUARD_TICKS;
        } else if (history.resizeShrinkReleaseGuardTicks > 0) {
            history.resizeShrinkReleaseGuardTicks--;
        }
    }

    private static boolean isDynamicResizeCube(Cube cube) {
        if (cube instanceof AbstractResizeCube) {
            return true;
        }
        return cube instanceof CopyCubeBase
                && ((CopyCubeBase)cube).glacier$isCopiedResizeHoldProfile();
    }

    private static double getResizeLookDistance(Cube cube,
                                                 PlayerEntity holder,
                                                 HoldHistory history) {
        if (cube == null || cube.level == null || holder == null) {
            return history.resizeGrabInitialized
                    ? history.resizeGrabDistance
                    : 4.0D;
        }

        Vector3d eye = holder.getEyePosition(1.0F);
        Vector3d view = holder.getViewVector(1.0F).normalize();
        Vector3d end = eye.add(view.scale(RESIZE_MAX_RAY_DISTANCE));
        RayTraceResult result = cube.level.clip(new RayTraceContext(
                eye,
                end,
                RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE,
                holder
        ));

        if (result != null && result.getType() != RayTraceResult.Type.MISS) {
            return Math.max(0.25D, eye.distanceTo(result.getLocation()));
        }
        return history.resizeGrabInitialized
                ? history.resizeGrabDistance
                : 4.0D;
    }

    private static void resetResizeShrinkGuard(HoldHistory history) {
        history.resizeGrabInitialized = false;
        history.resizeGrabDistance = 4.0D;
        history.resizeGrabScale = 1.0F;
        history.resizeShrinkReleaseGuardTicks = 0;
    }

    private static float clampResizeScale(float value) {
        return Math.max(RESIZE_MIN_SCALE, Math.min(RESIZE_MAX_SCALE, value));
    }

    private static boolean approximatelySamePosition(Vector3d first, Vector3d second) {
        return first.subtract(second).lengthSqr() <= 1.0E-10D;
    }

    private static final class ActiveHold {
        private final Cube cube;
        private final HoldHistory history;
        private boolean distanceConsumed;
        private boolean movementConsumed;
        private boolean moveFinished;
        private boolean snapTargetOrigin;
        private Vector3d centerCorrection = Vector3d.ZERO;

        private ActiveHold(Cube cube, HoldHistory history) {
            this.cube = cube;
            this.history = history;
        }
    }

    private static final class HoldHistory {
        private int holderEntityId = Integer.MIN_VALUE;
        private int lastHeldCubeTick = Integer.MIN_VALUE;
        private int acquisitionGraceMoves;
        private boolean wasHeldLastCubeTick;
        private Vector3d heldDirection;
        private Vector3d heldEyeOrigin;
        private boolean resizeGrabInitialized;
        private double resizeGrabDistance = 4.0D;
        private float resizeGrabScale = 1.0F;
        private int resizeShrinkReleaseGuardTicks;
    }
}
