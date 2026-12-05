package net.portalmod.mixin.glacier;

import net.glacier.common.OrbitRiderPoseCollisionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps an authorized Orbit Cube rider's physical crouch request intact while preventing only the supporting platform from invalidating. */
@Mixin(value = Entity.class, priority = 2000)
public abstract class OrbitRiderCrouchPoseMixin {
    @Inject(
            method = "canEnterPose(Lnet/minecraft/entity/Pose;)Z",
            at = @At("HEAD"),
            require = 0
    )
    private void glacier$beginOrbitRiderPoseFit(Pose requestedPose,
                                                CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof PlayerEntity)
                || (requestedPose != Pose.CROUCHING && requestedPose != Pose.STANDING)) {
            return;
        }

        PlayerEntity player = (PlayerEntity)self;
        Entity platform = OrbitRiderSupportTracker.getSupportedPlatform(player);

        // A STANDING fit can be queried while Shift is still physically held as part of vanilla's pose fallback.
        boolean suppressPlatform = platform != null
                && (requestedPose == Pose.CROUCHING
                || OrbitRiderSupportTracker.isCrouchRequestedBy(player, platform));
        // No supported Orbit platform means there is no collision exception to scope.
        // Avoid allocating pose records and retaining world/entity refs on every
        // ordinary crouch/stand check (frequent even without an active Orbit Cube).
        if (suppressPlatform) {
            OrbitRiderPoseCollisionContext.enter(player, platform, requestedPose);
        }
    }

    @Inject(
            method = "canEnterPose(Lnet/minecraft/entity/Pose;)Z",
            at = @At("RETURN"),
            require = 0
    )
    private void glacier$endOrbitRiderPoseFit(Pose requestedPose,
                                              CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity)(Object)this;
        if (self instanceof PlayerEntity
                && (requestedPose == Pose.CROUCHING || requestedPose == Pose.STANDING)) {
            OrbitRiderPoseCollisionContext.exit((PlayerEntity)self, requestedPose);
        }
    }

    @ModifyVariable(
            method = "setPose(Lnet/minecraft/entity/Pose;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Pose glacier$preserveOrbitRiderCrouch(Pose requestedPose) {
        Entity self = (Entity)(Object)this;
        if (requestedPose != Pose.STANDING || !(self instanceof PlayerEntity)) {
            return requestedPose;
        }

        PlayerEntity player = (PlayerEntity)self;
        Entity platform = OrbitRiderSupportTracker.getSupportedPlatform(player);
        if (platform != null
                && OrbitRiderSupportTracker.isCrouchRequestedBy(player, platform)) {
            return Pose.CROUCHING;
        }
        return requestedPose;
    }
}
