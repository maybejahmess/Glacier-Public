package net.portalmod.mixin.glacier;

import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces vanilla's static-block sneak-edge rollback with a clamp against the exact orbiting cube that currently supports the player. */
@Mixin(value = PlayerEntity.class, priority = 2000)
public abstract class OrbitRiderSneakEdgeMixin {
    private static final double CROUCH_EDGE_OVERLAP = 0.05D;
    private static final double STANDING_EDGE_OVERLAP = 0.001D;
    private static final double BELOW_TOP_TOLERANCE = 0.35D;
    private static final double ABOVE_TOP_TOLERANCE = 0.55D;
    private static final double MAX_STICKY_HORIZONTAL_GAP = 0.55D;
    private static final double JUMP_OFF_SPEED = 0.16D;

    @Inject(
            method = "maybeBackOffFromEdge(Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/entity/MoverType;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$replaceStaticSneakEdgeMovement(Vector3d requestedMovement,
                                                         MoverType moverType,
                                                         CallbackInfoReturnable<Vector3d> cir) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            return;
        }
        if (moverType != MoverType.SELF && moverType != MoverType.PLAYER) {
            return;
        }

        Entity platform = OrbitRiderSupportTracker.getSupportedPlatform(player);
        Cube staticModelSupport = null;
        boolean trackedOrbitSupport = platform != null
                && platform.level == player.level
                && platform.isAlive()
                && OrbitRiderSupportTracker.shouldProtectEdgeBy(player, platform);
        if (!trackedOrbitSupport) {
            if (!player.isShiftKeyDown()) {
                return;
            }
            Cube modelSupport = ModelCubeCollisionResolver.findSupportingModelCube(player, 0.10D);
            if (modelSupport == null) {
                modelSupport = ModelCubeCollisionResolver.findSneakEdgeSupportingModelCube(
                        player, 0.10D, CROUCH_EDGE_OVERLAP + 0.025D);
            }
            if (modelSupport == null) {
                return;
            }
            staticModelSupport = modelSupport;
            platform = modelSupport;
        }

        /* Use Glacier's simpler edge handling instead of Gravity Mod's rollback. */
        if (GravityModCompat.isNonDownGravity(player) && trackedOrbitSupport) {
            boolean crouching = OrbitRiderSupportTracker.isCrouchRequestedBy(player, platform);
            if (crouching) {
                GravityModCompat.setBackedOffMoveDelta(player, requestedMovement);
                cir.setReturnValue(requestedMovement);
            }
            return;
        }

        // Model-Cube support needs a real entity-platform version of vanilla's sneak edge backoff.
        if (staticModelSupport != null && player.isShiftKeyDown()) {
            Vector3d clamped = ModelCubeCollisionResolver.clampSneakMovementToModelSupport(
                    player, staticModelSupport, requestedMovement);
            GravityModCompat.setBackedOffMoveDelta(player, clamped);
            cir.setReturnValue(clamped);
            return;
        }

        // Active moving Orbit support keeps its established carry clamp below.
        Vector3d upAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        Vector3d rightAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

        AxisAlignedBB platformBox = platform instanceof Cube
                && ModelCubeCollisionProfiles.usesModelCollision(platform)
                ? ModelCubeCollisionResolver.getPhysicalBounds((Cube)platform)
                : platform.getBoundingBox();
        AxisAlignedBB playerBox = player.getBoundingBox();
        double standingGap = minimumProjection(playerBox, upAxis)
                - maximumProjection(platformBox, upAxis);
        if (standingGap < -BELOW_TOP_TOLERANCE
                || standingGap > ABOVE_TOP_TOLERANCE) {
            return;
        }

        Vector3d localMovement = GravityModCompat.worldToLocal(player, requestedMovement);
        if (localMovement.y > JUMP_OFF_SPEED) {
            return;
        }

        if (projectionOverlap(platformBox, playerBox, rightAxis) < -MAX_STICKY_HORIZONTAL_GAP
                || projectionOverlap(platformBox, playerBox, forwardAxis) < -MAX_STICKY_HORIZONTAL_GAP) {
            return;
        }

        boolean crouching = trackedOrbitSupport
                ? OrbitRiderSupportTracker.isCrouchRequestedBy(player, platform)
                : player.isShiftKeyDown();
        double requiredOverlap = crouching
                ? CROUCH_EDGE_OVERLAP
                : STANDING_EDGE_OVERLAP;
        AxisAlignedBB targetBox = playerBox.move(requestedMovement);
        Vector3d correction = edgeCorrection(
                platformBox, targetBox, rightAxis, requiredOverlap);
        targetBox = targetBox.move(correction);
        correction = correction.add(edgeCorrection(
                platformBox, targetBox, forwardAxis, requiredOverlap));

        Vector3d clampedMovement = requestedMovement.add(correction);
        GravityModCompat.setBackedOffMoveDelta(player, clampedMovement);
        cir.setReturnValue(clampedMovement);
    }

    private static Vector3d normalizedAxis(Vector3d axis, Vector3d fallback) {
        return axis.lengthSqr() < 0.000001D ? fallback : axis.normalize();
    }

    private static Vector3d edgeCorrection(AxisAlignedBB platformBox,
                                           AxisAlignedBB playerBox,
                                           Vector3d axis,
                                           double requiredOverlap) {
        double maximumCenterOffset = Math.max(0.0D,
                projectionRadius(platformBox, axis)
                        + projectionRadius(playerBox, axis)
                        - requiredOverlap);
        double centerOffset = playerBox.getCenter()
                .subtract(platformBox.getCenter())
                .dot(axis);
        double clampedOffset = Math.max(-maximumCenterOffset,
                Math.min(maximumCenterOffset, centerOffset));
        return axis.scale(clampedOffset - centerOffset);
    }

    private static double projectionOverlap(AxisAlignedBB first,
                                            AxisAlignedBB second,
                                            Vector3d axis) {
        double centerDistance = Math.abs(first.getCenter()
                .subtract(second.getCenter()).dot(axis));
        return projectionRadius(first, axis)
                + projectionRadius(second, axis)
                - centerDistance;
    }

    private static double minimumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) - projectionRadius(box, axis);
    }

    private static double maximumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) + projectionRadius(box, axis);
    }

    private static double projectionRadius(AxisAlignedBB box, Vector3d axis) {
        return Math.abs(axis.x) * box.getXsize() * 0.5D
                + Math.abs(axis.y) * box.getYsize() * 0.5D
                + Math.abs(axis.z) * box.getZsize() * 0.5D;
    }
}
