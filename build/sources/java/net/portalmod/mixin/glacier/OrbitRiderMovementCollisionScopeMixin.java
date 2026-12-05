package net.portalmod.mixin.glacier;

import net.glacier.common.OrbitRiderMovementCollisionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opens a balanced scope around normal alternate-gravity rider movement. */
@Mixin(value = Entity.class, priority = 2100)
public abstract class OrbitRiderMovementCollisionScopeMixin {
    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("HEAD")
    )
    private void glacier$beginOrbitRiderMovement(MoverType moverType,
                                                  Vector3d movement,
                                                  CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof PlayerEntity) || !GravityModCompat.isNonDownGravity(self)) {
            return;
        }

        PlayerEntity player = (PlayerEntity)self;
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            OrbitRiderMovementCollisionContext.exit(player);
            return;
        }
        Entity platform = OrbitRiderSupportTracker.getSupportedPlatform(player);
        if (platform != null) {
            OrbitRiderMovementCollisionContext.enter(player, platform);
        }
    }

    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("RETURN")
    )
    private void glacier$endOrbitRiderMovement(MoverType moverType,
                                                Vector3d movement,
                                                CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (self instanceof PlayerEntity) {
            OrbitRiderMovementCollisionContext.exit((PlayerEntity)self);
        }
    }
}
