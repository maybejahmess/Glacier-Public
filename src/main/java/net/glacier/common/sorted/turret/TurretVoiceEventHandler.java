package net.glacier.common.sorted.turret;

import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;

/** Stable Forge-event fallback for Glacier's Portal-style turret voice/state logic. */
public final class TurretVoiceEventHandler {
    private static final String LAST_STATE = "GlacierTurretVoiceLastObservedState";
    private static final String AUTOSEARCH_PLAYED = "GlacierTurretVoiceAutoSearchPlayedThisCycle";

    private TurretVoiceEventHandler() {
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof TurretEntity)) return;

        TurretEntity turret = (TurretEntity) event.getEntityLiving();
        if (turret.level == null || !turret.level.isClientSide) return;
        if (CubeLockdown.isDisabledElement(turret)) {
            GlacierTurretVoice.silence(turret);
            return;
        }

        // If PortalMod/another addon has stood a previously-fallen turret back up.
        GlacierTurretVoice.unlockFallenVoiceIfRecovered(turret);

        // Core client-only voice queue and delayed deploy timers.
        GlacierTurretVoice.tick(turret);

        // Held/carry chatter and fizzle voice now run from this stable event path too.
        Entity vehicle = turret.getVehicle();
        boolean heldByPlayer = vehicle instanceof PlayerEntity;
        if (heldByPlayer) {
            turret.setAnimationTicks((turret.getAnimationTicks() + 1) % 240);
            // PortalMod forces held turrets into LOST_TARGET internally.
            GlacierTurretVoice.clearLostTargetVoices(turret);
            GlacierTurretVoice.startHeldChatter(turret);
        }
        GlacierTurretVoice.tickHeldChatter(turret, heldByPlayer);

        if (turret.isFizzling() && GlacierTurretVoice.tickFizzleVoice(turret)) {
            turret.maxFizzleTime = Math.max(turret.maxFizzleTime, turret.getFizzleTicks() + 10);
        }

        tickStateVoices(turret, heldByPlayer);
    }

    private static void tickStateVoices(TurretEntity turret, boolean heldByPlayer) {
        CompoundNBT data = turret.getPersistentData();
        TurretState state = turret.getState();
        if (state == TurretState.FALLING || state == TurretState.DEAD) {
            GlacierTurretVoice.lockFallenVoice(turret);
            data.putString(LAST_STATE, String.valueOf(state));
            return;
        }

        String stateName = String.valueOf(state);

        if (heldByPlayer) {
            // Held turrets use the pickup/personality pool only.
            data.putBoolean(AUTOSEARCH_PLAYED, false);
            GlacierTurretVoice.clearLostTargetVoices(turret);
            data.putString(LAST_STATE, stateName);
            return;
        }

        String lastStateName = data.getString(LAST_STATE);
        TurretState lastState = parseState(lastStateName);

        if (state != TurretState.LOST_TARGET || heldByPlayer) {
            data.putBoolean(AUTOSEARCH_PLAYED, false);
        } else if (!data.getBoolean(AUTOSEARCH_PLAYED) && turret.getAnimationTicks() >= 20) {
            // One passive searching cue during the 3-second search sweep.
            data.putBoolean(AUTOSEARCH_PLAYED, true);
            GlacierTurretVoice.play(turret, GlacierTurretVoice.Line.AUTOSEARCH);
        }

        if (lastState != null && state != lastState) {
            handleStateTransition(turret, lastState, state);
        }

        data.putString(LAST_STATE, stateName);
    }

    public static void handleStateTransition(TurretEntity turret, TurretState oldState, TurretState newState) {
        if (turret == null || turret.level == null || !turret.level.isClientSide || oldState == newState) return;

        if (newState != TurretState.FALLING && newState != TurretState.DEAD) {
            GlacierTurretVoice.unlockFallenVoiceIfRecovered(turret);
        }

        boolean heldByPlayer = GlacierTurretVoice.isHeldByPlayer(turret);
        if (heldByPlayer) {
            // Carrying a turret in Portal interrupts combat/search and switches it to carried chatter.
            GlacierTurretVoice.clearLostTargetVoices(turret);
            GlacierTurretVoice.startHeldChatter(turret);
            return;
        }

        if (newState == TurretState.OPENING && turret.targetEntity != null) {
            GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.ACTIVE);
        }

        if (newState == TurretState.LOST_TARGET) {
            GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.SEARCH);
        }

        if (oldState == TurretState.LOST_TARGET
                && (newState == TurretState.CLOSING || newState == TurretState.RESTING)
                && turret.targetEntity == null) {
            // Portal naming correction: the uploaded retire/deactivate-to-sleep lines are used when the turret gives up searching and returns to sleep mode.
            GlacierTurretVoice.interrupt(turret, GlacierTurretVoice.Line.RETIRE);
        }

        if (newState == TurretState.FALLING) {
            // Portal naming correction: disabled/deactivate lines belong to physical fall-over shutdown, not the normal lost-target sleep transition.
            GlacierTurretVoice.lockFallenVoice(turret);
        }

        if (oldState == TurretState.FALLING && newState == TurretState.DEAD) {
            // The fall-over reaction already cut to DISABLED when FALLING began.
        }
    }

    private static TurretState parseState(String name) {
        if (name == null || name.isEmpty()) return null;
        try {
            return TurretState.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
