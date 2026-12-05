package net.portalmod.mixin.glacier;

import net.glacier.common.OrbitRiderPushSuppressionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Guards PortalMod's actual Cube#tick crowd-push call. */
@Mixin(value = Cube.class, priority = 2200)
public abstract class OrbitCubeRiderCrowdPushMixin {
    private static final double RIDER_BELOW_FACE_TOLERANCE = 0.60D;
    private static final double RIDER_ABOVE_FACE_TOLERANCE = 0.60D;
    private static final double RIDER_TANGENTIAL_GAP_TOLERANCE = 0.40D;

    @Redirect(
            method = "tick()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/common/sorted/cube/Cube;push(Lnet/minecraft/entity/Entity;)V"
            ),
            require = 1
    )
    private void glacier$skipOwnedPlatformRiderCrowdPush(Cube platform,
                                                         Entity candidate) {
        if (candidate instanceof PlayerEntity
                && (OrbitRiderPushSuppressionContext.shouldSuppress(platform, candidate)
                    || glacier$isAuthorizedRider((PlayerEntity)candidate, platform))) {
            return;
        }
        platform.push(candidate);
    }

    private static boolean glacier$isAuthorizedRider(PlayerEntity rider,
                                                      Cube platform) {
        if (rider == null || platform == null
                || rider.level != platform.level
                || !rider.isAlive() || !platform.isAlive()) {
            return false;
        }

        if (OrbitRiderSupportTracker.isSupportedBy(rider, platform)) {
            return true;
        }

        if (!OrbitCube.isOwnedOrbitingEntity(platform)
                || !glacier$isOnGravityRelativeFace(rider, platform)) {
            return false;
        }

        // Cube#tick may run before the Orbit controller refreshes support.
        OrbitRiderSupportTracker.markSupported(rider, platform);
        return true;
    }

    private static boolean glacier$isOnGravityRelativeFace(PlayerEntity rider,
                                                            Cube platform) {
        Vector3d up = glacier$axis(GravityModCompat.localToWorld(
                rider, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        Vector3d right = glacier$axis(GravityModCompat.localToWorld(
                rider, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forward = glacier$axis(GravityModCompat.localToWorld(
                rider, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

        AxisAlignedBB riderBox = rider.getBoundingBox();
        AxisAlignedBB platformBox = platform.getBoundingBox();
        double faceGap = glacier$minimumProjection(riderBox, up)
                - glacier$maximumProjection(platformBox, up);
        if (faceGap < -RIDER_BELOW_FACE_TOLERANCE
                || faceGap > RIDER_ABOVE_FACE_TOLERANCE) {
            return false;
        }

        return glacier$projectionOverlap(platformBox, riderBox, right)
                >= -RIDER_TANGENTIAL_GAP_TOLERANCE
                && glacier$projectionOverlap(platformBox, riderBox, forward)
                >= -RIDER_TANGENTIAL_GAP_TOLERANCE;
    }

    private static Vector3d glacier$axis(Vector3d axis, Vector3d fallback) {
        return axis == null || axis.lengthSqr() < 1.0E-7D
                ? fallback
                : axis.normalize();
    }

    private static double glacier$minimumProjection(AxisAlignedBB box,
                                                     Vector3d axis) {
        return box.getCenter().dot(axis) - glacier$projectionRadius(box, axis);
    }

    private static double glacier$maximumProjection(AxisAlignedBB box,
                                                     Vector3d axis) {
        return box.getCenter().dot(axis) + glacier$projectionRadius(box, axis);
    }

    private static double glacier$projectionOverlap(AxisAlignedBB first,
                                                     AxisAlignedBB second,
                                                     Vector3d axis) {
        return Math.min(glacier$maximumProjection(first, axis),
                        glacier$maximumProjection(second, axis))
                - Math.max(glacier$minimumProjection(first, axis),
                           glacier$minimumProjection(second, axis));
    }

    private static double glacier$projectionRadius(AxisAlignedBB box,
                                                    Vector3d axis) {
        return Math.abs(axis.x) * box.getXsize() * 0.5D
                + Math.abs(axis.y) * box.getYsize() * 0.5D
                + Math.abs(axis.z) * box.getZsize() * 0.5D;
    }
}
