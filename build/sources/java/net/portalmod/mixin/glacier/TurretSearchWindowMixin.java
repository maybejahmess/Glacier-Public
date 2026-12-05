package net.portalmod.mixin.glacier;

import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server-safe turret timing fix. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretSearchWindowMixin {
    @Unique
    private static final int GLACIER_SEARCH_TICKS = 60; // 3 seconds at 20 TPS.

    @Inject(method = "animate", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$extendLostTargetSearchWindow(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.getState() != TurretState.LOST_TARGET) return;

        turret.setAnimationTicks(turret.getAnimationTicks() + 1);
        if (turret.getAnimationTicks() >= GLACIER_SEARCH_TICKS) {
            turret.animationFinished();
            turret.setAnimationTicks(0);
        }
        ci.cancel();
    }
}
