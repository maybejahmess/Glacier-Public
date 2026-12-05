package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.turret.TurretEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Disables turret combat without freezing its physical/state animation machine. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretDisabledBehaviorMixin {
    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("HEAD"), require = 0, remap = false)
    private void glacier$clearPoweredOffCombatBeforeTick(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (glacier$isPoweredOff(turret)) glacier$clearCombatState(turret);
    }

    @Inject(method = "updateTargetEntity()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$stopDisabledTurretTargetScan(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!glacier$isPoweredOff(turret)) return;
        glacier$clearCombatState(turret);
        ci.cancel();
    }

    @Inject(method = "targetAcquired(Lnet/minecraft/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$rejectDisabledTurretTarget(LivingEntity target, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!glacier$isPoweredOff(turret)) return;
        glacier$clearCombatState(turret);
        ci.cancel();
    }

    @Inject(method = "shoot()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$stopDisabledTurretFire(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!glacier$isPoweredOff(turret)) return;
        glacier$clearCombatState(turret);
        ci.cancel();
    }

    @Inject(method = "shouldShoot()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$disabledTurretShouldNotShoot(CallbackInfoReturnable<Boolean> cir) {
        if (glacier$isPoweredOff((TurretEntity)(Object)this)) cir.setReturnValue(false);
    }

    @Inject(method = "canShoot()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$disabledTurretCannotShoot(CallbackInfoReturnable<Boolean> cir) {
        if (glacier$isPoweredOff((TurretEntity)(Object)this)) cir.setReturnValue(false);
    }

    @Inject(method = "hasTarget()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$disabledTurretHasNoTarget(CallbackInfoReturnable<Boolean> cir) {
        if (glacier$isPoweredOff((TurretEntity)(Object)this)) cir.setReturnValue(false);
    }

    @Inject(method = "shouldLaserMove()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$disabledTurretLaserDoesNotMove(CallbackInfoReturnable<Boolean> cir) {
        if (glacier$isPoweredOff((TurretEntity)(Object)this)) cir.setReturnValue(false);
    }

    @Inject(method = "shouldLaserEase()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$disabledTurretLaserDoesNotEase(CallbackInfoReturnable<Boolean> cir) {
        if (glacier$isPoweredOff((TurretEntity)(Object)this)) cir.setReturnValue(false);
    }

    @Unique
    private static boolean glacier$isPoweredOff(TurretEntity turret) {
        return CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret);
    }

    @Unique
    private static void glacier$clearCombatState(TurretEntity turret) {
        if (turret.targetEntity != null) {
            // targetLost also moves SHOOTING turrets into their normal closing animation instead of leaving the arms permanently open.
            turret.targetLost();
        }
        turret.targetEntity = null;
        turret.previousTargetEntity = null;
        turret.lastLaserPos = Vector3d.ZERO;
        turret.turretToTarget = Vector3d.ZERO;
    }
}
