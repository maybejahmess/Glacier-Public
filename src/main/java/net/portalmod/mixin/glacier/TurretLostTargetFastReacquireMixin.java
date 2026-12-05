package net.portalmod.mixin.glacier;

import net.minecraft.entity.LivingEntity;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PortalMod's stock turret waits for the full LOST_TARGET animation to finish before returning to SHOOTING. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretLostTargetFastReacquireMixin {
    @Inject(method = "targetAcquired(Lnet/minecraft/entity/LivingEntity;)V", at = @At("TAIL"), require = 0)
    private void glacier$shootImmediatelyWhenLostTargetIsReacquired(LivingEntity entity, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!turret.level.isClientSide && turret.getState() == TurretState.LOST_TARGET && turret.targetEntity != null) {
            turret.setState(TurretState.SHOOTING);
        }
    }
}
