package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.turret.GlacierTurretVoice;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.turret.TurretEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PortalMod TestElement hooks used to make turret voice behavior follow the actual pickup/fizzle path. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementTurretPickupVoiceMixin {
    @Inject(method = "pickUp", at = @At("RETURN"), require = 0)
    private void glacier$startTurretHeldVoice(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        if (!(self instanceof TurretEntity)) return;
        if (self.level == null || !self.level.isClientSide) return;
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;

        GlacierTurretVoice.startHeldChatter((TurretEntity) self);
    }

    @Inject(method = "rideTick", at = @At("RETURN"), require = 0)
    private void glacier$tickTurretHeldVoice(CallbackInfo ci) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        if (!(self instanceof TurretEntity)) return;
        if (self.level == null || !self.level.isClientSide) return;

        GlacierTurretVoice.tickHeldChatter((TurretEntity) self, self.getVehicle() instanceof PlayerEntity);
    }

    @Inject(method = "stopRiding", at = @At("HEAD"), require = 0)
    private void glacier$stopTurretHeldVoice(CallbackInfo ci) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        if (!(self instanceof TurretEntity)) return;
        if (self.level == null || !self.level.isClientSide) return;

        GlacierTurretVoice.stopHeldChatter((TurretEntity) self);
    }

    @Inject(method = "fizzleTick", at = @At("HEAD"), require = 0)
    private void glacier$tickTurretFizzleVoiceBeforeKill(CallbackInfo ci) {
        TestElementEntity self = (TestElementEntity)(Object)this;
        if (!(self instanceof TurretEntity)) return;
        if (self.level == null || !self.level.isClientSide) return;

        TurretEntity turret = (TurretEntity) self;
        if (GlacierTurretVoice.tickFizzleVoice(turret)) {
            // This runs before PortalMod checks fizzleTicks > maxFizzleTime.
            turret.maxFizzleTime = Math.max(turret.maxFizzleTime, turret.getFizzleTicks() + 10);
        }
    }
}
