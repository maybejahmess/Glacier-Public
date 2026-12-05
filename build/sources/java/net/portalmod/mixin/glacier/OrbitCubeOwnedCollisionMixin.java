package net.portalmod.mixin.glacier;

import net.glacier.common.OrbitRiderPushSuppressionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.glacier.event.CubeTagPhysicsHandler;
import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses two narrow push relationships used by the Orbit Cube system: 1. */
@Mixin(Entity.class)
public abstract class OrbitCubeOwnedCollisionMixin {
    private static final double DOWN_RIDER_BELOW_TOP_TOLERANCE = 0.30D;
    private static final double DOWN_RIDER_ABOVE_TOP_TOLERANCE = 0.40D;
    private static final double DOWN_RIDER_HORIZONTAL_GAP_TOLERANCE = 0.10D;
    private static final double ALT_RIDER_BELOW_TOP_TOLERANCE = 0.60D;
    private static final double ALT_RIDER_ABOVE_TOP_TOLERANCE = 0.60D;
    private static final double ALT_RIDER_HORIZONTAL_GAP_TOLERANCE = 0.35D;

    @Inject(method = "push(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void glacier$ignoreOwnedOrbitCubePush(Entity other, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (OrbitRiderPushSuppressionContext.shouldSuppress(self, other)
                || OrbitCube.shouldIgnoreOwnerOrbiterCollision(self, other)
                || CubeTagPhysicsHandler.shouldIgnoreTaggedOrbitPush(self, other)
                || glacier$isSupportedOrbitRiderPair(self, other)) {
            ci.cancel();
        }
    }

    private static boolean glacier$isSupportedOrbitRiderPair(Entity first, Entity second) {
        PlayerEntity rider;
        Cube platform;

        if (first instanceof PlayerEntity && second instanceof Cube) {
            rider = (PlayerEntity)first;
            platform = (Cube)second;
        } else if (second instanceof PlayerEntity && first instanceof Cube) {
            rider = (PlayerEntity)second;
            platform = (Cube)first;
        } else {
            return false;
        }

        if (rider.level != platform.level
                || !rider.isAlive()
                || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            return false;
        }

        if (OrbitRiderSupportTracker.isSupportedBy(rider, platform)) {
            return true;
        }

        // Cube#tick can run before OrbitCube#tick refreshes rider support, and its crowd-push check runs in the rider's gravity frame.
        if (!OrbitCube.isOwnedOrbitingEntity(platform)
                || !glacier$isStandingOnPlatform(rider, platform)) {
            return false;
        }

        OrbitRiderSupportTracker.markSupported(rider, platform);
        return true;
    }

    private static boolean glacier$isStandingOnPlatform(PlayerEntity rider,
                                                          Cube platform) {
        Vector3d upAxis = glacier$normalizedAxis(
                GravityModCompat.localToWorld(
                        rider, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        Vector3d rightAxis = glacier$normalizedAxis(
                GravityModCompat.localToWorld(
                        rider, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = glacier$normalizedAxis(
                GravityModCompat.localToWorld(
                        rider, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

        AxisAlignedBB platformBox = platform.getBoundingBox();
        AxisAlignedBB riderBox = rider.getBoundingBox();
        boolean alternateGravity = GravityModCompat.isNonDownGravity(rider);
        double belowTolerance = alternateGravity
                ? ALT_RIDER_BELOW_TOP_TOLERANCE
                : DOWN_RIDER_BELOW_TOP_TOLERANCE;
        double aboveTolerance = alternateGravity
                ? ALT_RIDER_ABOVE_TOP_TOLERANCE
                : DOWN_RIDER_ABOVE_TOP_TOLERANCE;
        double horizontalGapTolerance = alternateGravity
                ? ALT_RIDER_HORIZONTAL_GAP_TOLERANCE
                : DOWN_RIDER_HORIZONTAL_GAP_TOLERANCE;

        double standingGap = glacier$minimumProjection(riderBox, upAxis)
                - glacier$maximumProjection(platformBox, upAxis);
        if (standingGap < -belowTolerance || standingGap > aboveTolerance) {
            return false;
        }

        return glacier$projectionOverlap(platformBox, riderBox, rightAxis)
                >= -horizontalGapTolerance
                && glacier$projectionOverlap(platformBox, riderBox, forwardAxis)
                >= -horizontalGapTolerance;
    }

    private static Vector3d glacier$normalizedAxis(Vector3d axis,
                                                    Vector3d fallback) {
        return axis == null || axis.lengthSqr() < 0.000001D
                ? fallback
                : axis.normalize();
    }

    private static double glacier$projectionOverlap(AxisAlignedBB first,
                                                     AxisAlignedBB second,
                                                     Vector3d axis) {
        double centerDistance = Math.abs(first.getCenter()
                .subtract(second.getCenter()).dot(axis));
        return glacier$projectionRadius(first, axis)
                + glacier$projectionRadius(second, axis)
                - centerDistance;
    }

    private static double glacier$minimumProjection(AxisAlignedBB box,
                                                     Vector3d axis) {
        return box.getCenter().dot(axis) - glacier$projectionRadius(box, axis);
    }

    private static double glacier$maximumProjection(AxisAlignedBB box,
                                                     Vector3d axis) {
        return box.getCenter().dot(axis) + glacier$projectionRadius(box, axis);
    }

    private static double glacier$projectionRadius(AxisAlignedBB box,
                                                    Vector3d axis) {
        return Math.abs(axis.x) * box.getXsize() * 0.5D
                + Math.abs(axis.y) * box.getYsize() * 0.5D
                + Math.abs(axis.z) * box.getZsize() * 0.5D;
    }
}
