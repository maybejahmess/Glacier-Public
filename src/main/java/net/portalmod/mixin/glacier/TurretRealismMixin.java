package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.turret.GlacierTurretVoice;
import net.glacier.common.sorted.turret.TurretVoiceEventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalHandler;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds Portal-style reaction voice/state triggers to all PortalMod turret variants. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretRealismMixin implements PortalHandler {
    @Unique
    private static final int GLACIER_SEARCH_TICKS = 60; // 3 seconds at 20 TPS.

    /** PortalMod only searches for 20 ticks. */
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

    /** Direct state hook for Portal-style reaction voices. */
    @Inject(method = "setState", at = @At("HEAD"), require = 0)
    private void glacier$voiceStateTransition(TurretState newState, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.level == null || !turret.level.isClientSide) return;

        TurretState oldState = turret.getState();
        TurretVoiceEventHandler.handleStateTransition(turret, oldState, newState);
    }

    @Inject(method = "targetAcquired", at = @At("TAIL"), require = 0)
    private void glacier$voiceTargetAcquired(LivingEntity entity, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.level == null || !turret.level.isClientSide) return;

        if (GlacierTurretVoice.isHeldByPlayer(turret)) {
            GlacierTurretVoice.startHeldChatter(turret);
            return;
        }

        TurretState state = turret.getState();
        if (!GlacierTurretVoice.isFallenVoiceLocked(turret)
                && state != TurretState.SHOOTING
                && state != TurretState.FALLING
                && state != TurretState.DEAD) {
            GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.ACTIVE);
        }
    }

    @Inject(method = "targetLost", at = @At("TAIL"), require = 0)
    private void glacier$voiceTargetLost(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.level == null || !turret.level.isClientSide) return;

        if (GlacierTurretVoice.isFallenVoiceLocked(turret)) return;
        if (GlacierTurretVoice.isHeldByPlayer(turret)) {
            GlacierTurretVoice.clearLostTargetVoices(turret);
            GlacierTurretVoice.startHeldChatter(turret);
            return;
        }

        // Immediate LOS break = Portal-style "Are you still there?" search cue.
        GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.SEARCH);
    }

    @Inject(method = "onSpawnedByPlayer", at = @At("TAIL"), require = 0)
    private void glacier$voiceDeploy(PlayerEntity player, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.level == null || !turret.level.isClientSide) return;

        // PortalMod calls this before addFreshEntityWithPassengers finishes.
        GlacierTurretVoice.scheduleInterrupt(turret, GlacierTurretVoice.Line.DEPLOY, 3L);
    }

    @Override
    public void onTeleport(PortalEntity from, PortalEntity to) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.level == null || !turret.level.isClientSide) return;
        GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.LAUNCHED);
    }

    @Override
    public void onTeleportPacket() {
        // Server-side voice playback is handled by onTeleport.
    }
}
