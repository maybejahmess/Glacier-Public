package net.glacier.common.sorted.turret;

import net.glacier.GlacierConfig;
import net.glacier.init.SoundInit;
import net.glacier.client.sound.TurretVoiceSoundClient;
import net.glacier.util.CubeLockdown;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.RegistryObject;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;

import java.util.ArrayList;
import java.util.List;

/** Client-only per-turret Portal-style voice gate for Glacier's turret reactions. */
public final class GlacierTurretVoice {
    /** /stored a decrementing cooldown here. */
    private static final String LEGACY_VOICE_COOLDOWN_TICKS = "GlacierTurretVoiceCooldownTicks";

    /** Absolute local game time when this turret may speak again. */
    private static final String VOICE_BUSY_UNTIL_GAME_TIME = "GlacierTurretVoiceBusyUntilGameTime";

    /** Currently playing/last-started line, useful for debugging and future state decisions. */
    private static final String CURRENT_LINE = "GlacierTurretVoiceCurrentLine";

    /** FIFO queue encoded as enum names separated by |. */
    private static final String QUEUED_LINES = "GlacierTurretVoiceQueuedLines";

    /** Used a one-slot key. */
    private static final String LEGACY_QUEUED_LINE = "GlacierTurretVoiceQueuedLine";

    /** //tried one-shot pickup flags. */
    private static final String LEGACY_PICKUP_VOICE_HANDLED_THIS_RIDE = "GlacierTurretPickupVoiceHandledThisRide";

    /** Held chatter state. */
    private static final String HELD_CHATTER_ACTIVE = "GlacierTurretHeldChatterActive";
    private static final String HELD_CHATTER_NEXT_GAME_TIME = "GlacierTurretHeldChatterNextGameTime";
    private static final String HELD_CHATTER_WAS_HELD = "GlacierTurretHeldChatterWasHeld";
    private static final String HELD_CHATTER_LAST_SEEN_HELD_GAME_TIME = "GlacierTurretHeldChatterLastSeenHeldGameTime";

    /** Fizzle voice state. */
    private static final String FIZZLE_VOICE_REQUESTED = "GlacierTurretFizzleVoiceRequested";
    private static final String FIZZLE_VOICE_STARTED = "GlacierTurretFizzleVoiceStarted";
    private static final String FIZZLE_VOICE_FINISHED = "GlacierTurretFizzleVoiceFinished";

    /** Delayed hard voice used for fresh spawn/deploy so the client has the entity before the sound packet arrives. */
    private static final String DELAYED_INTERRUPT_LINE = "GlacierTurretDelayedInterruptLine";
    private static final String DELAYED_INTERRUPT_GAME_TIME = "GlacierTurretDelayedInterruptGameTime";

    /** Once a turret physically falls over, Portal behavior is: play the fall/deactivate line, then shut up. */
    private static final String FALLEN_VOICE_LOCK = "GlacierTurretFallenVoiceLock";

    /** Recovered turrets may be stood upright/re-armed by PortalMod or another addon; clear the terminal lock then. */
    private static final String FALLEN_VOICE_RECOVERY_GAME_TIME = "GlacierTurretFallenVoiceRecoveryGameTime";

    private static final int MAX_QUEUE_SIZE = 5;
    private static final long HELD_CHATTER_GAP_TICKS = 40L; // 2 seconds after the previous clip ends.

    public enum Line {
        // Busy durations are max uploaded OGG duration in ticks + a small safety pad.
        ACTIVE(SoundInit.TURRET_VOICE_ACTIVE, 65, 60),
        AUTOSEARCH(SoundInit.TURRET_VOICE_AUTOSEARCH, 56, 35),
        DEPLOY(SoundInit.TURRET_VOICE_DEPLOY, 42, 40),
        DISABLED(SoundInit.TURRET_VOICE_DISABLED, 58, 100),
        FIZZLER(SoundInit.TURRET_VOICE_FIZZLER, 44, 110),
        PICKUP(SoundInit.TURRET_VOICE_PICKUP, 47, 80),
        RETIRE(SoundInit.TURRET_VOICE_RETIRE, 55, 45),
        SEARCH(SoundInit.TURRET_VOICE_SEARCH, 35, 50),
        TIPPED(SoundInit.TURRET_VOICE_TIPPED, 50, 100),
        LAUNCHED(SoundInit.TURRET_VOICE_LAUNCHED, 33, 80),
        SHOT_BY_LASER(SoundInit.TURRET_VOICE_SHOT_BY_LASER, 25, 90);

        private final RegistryObject<SoundEvent> sound;
        private final int busyTicks;
        private final int priority;

        Line(RegistryObject<SoundEvent> sound, int busyTicks, int priority) {
            this.sound = sound;
            this.busyTicks = busyTicks;
            this.priority = priority;
        }

        public int getBusyTicks() {
            return busyTicks;
        }
    }

    private GlacierTurretVoice() {
    }

    public static void tick(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;
        if (CubeLockdown.isDisabledElement(turret)) {
            silence(turret);
            return;
        }

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        unlockFallenVoiceIfRecovered(turret);

        if (isFallenVoiceLocked(turret)) {
            stopHeldChatter(turret);
            clearDelayedInterrupt(data);
            clearQueue(turret);
            if (!isCurrentLine(turret, Line.DISABLED) || !isBusy(turret)) {
                data.remove(CURRENT_LINE);
                data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
            }
            return;
        }

        tickDelayedInterruptLine(turret, data);

        if (!GlacierConfig.turretVoicelinesEnabled() || !turret.isAlive()) {
            clearQueue(turret);
            stopHeldChatter(turret);
            stopTurretVoiceLine(turret);
            return;
        }

        if (isBusy(turret)) return;

        Line queued = pollQueuedLine(data);
        if (queued != null) {
            playNow(turret, queued);
        } else {
            data.remove(CURRENT_LINE);
        }
    }

    public static boolean play(TurretEntity turret, Line line) {
        if (turret == null || line == null || turret.level == null || !turret.level.isClientSide) return false;
        if (CubeLockdown.isDisabledElement(turret)) return false;
        if (!GlacierConfig.turretVoicelinesEnabled()) return false;
        if (!turret.isAlive()) return false;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) return false;

        if (line == Line.ACTIVE) {
            // Reacquisition cancels stale lost-target chatter.
            removeQueuedLostTargetLines(data);
        }

        if (isBusy(turret)) {
            enqueue(data, line);
            return false;
        }

        return playNow(turret, line);
    }

    /** Portal/Source-style hard state transition: cut the current turret voice immediately, clear pending stale chatter, and play the new state's line now. */
    public static boolean interrupt(TurretEntity turret, Line line) {
        if (turret == null || line == null || turret.level == null || !turret.level.isClientSide) return false;
        if (CubeLockdown.isDisabledElement(turret)) return false;
        if (!GlacierConfig.turretVoicelinesEnabled()) return false;
        if (!turret.isAlive()) return false;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret) && line != Line.DISABLED) return false;
        clearDelayedInterrupt(data);

        // A hard Portal state change should cut the old voice once, not saw the same clip on/off every tick.
        if (line.name().equals(data.getString(CURRENT_LINE)) && isBusy(turret)) {
            clearQueue(turret);
            return false;
        }

        clearQueue(turret);

        // Do not send a separate client STOP packet here.
        data.remove(CURRENT_LINE);
        data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
        return playNow(turret, line);
    }

    /** Ambient/looped chatter helper. */
    public static boolean playIfReady(TurretEntity turret, Line line) {
        if (turret == null || line == null || turret.level == null || !turret.level.isClientSide) return false;
        if (CubeLockdown.isDisabledElement(turret)) return false;
        if (!GlacierConfig.turretVoicelinesEnabled()) return false;
        if (!turret.isAlive()) return false;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) return false;
        if (isBusy(turret)) return false;
        return playNow(turret, line);
    }

    public static boolean hasCurrentOrQueued(TurretEntity turret, Line line) {
        if (turret == null || line == null) return false;
        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (line.name().equals(data.getString(CURRENT_LINE)) && isBusy(turret)) return true;
        return readQueue(data).contains(line);
    }

    public static boolean isCurrentLine(TurretEntity turret, Line line) {
        if (turret == null || line == null) return false;
        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        return line.name().equals(data.getString(CURRENT_LINE));
    }

    public static boolean isBusy(TurretEntity turret) {
        return turret != null
                && turret.level != null
                && turret.getPersistentData().getLong(VOICE_BUSY_UNTIL_GAME_TIME) > turret.level.getGameTime();
    }

    /** Absolute game time when the currently playing added voice line should be finished. */
    public static long getBusyUntilGameTime(TurretEntity turret) {
        if (turret == null) return 0L;
        return turret.getPersistentData().getLong(VOICE_BUSY_UNTIL_GAME_TIME);
    }

    /** Physical fall-over is terminal while the turret remains fallen/dead: play the disabled/fall-over line once. */
    public static void lockFallenVoice(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);

        if (data.getBoolean(FALLEN_VOICE_LOCK)) {
            clearQueue(turret);
            stopHeldChatter(turret);
            clearDelayedInterrupt(data);
            return;
        }

        clearQueue(turret);
        stopHeldChatter(turret);
        clearDelayedInterrupt(data);
        data.putBoolean(FALLEN_VOICE_LOCK, true);
        data.putLong(FALLEN_VOICE_RECOVERY_GAME_TIME, turret.level.getGameTime());

        // Allow exactly one fall-over/deactivate line.
        data.remove(CURRENT_LINE);
        data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
        interrupt(turret, Line.DISABLED);
        data.putBoolean(FALLEN_VOICE_LOCK, true);
    }

    public static boolean isFallenVoiceLocked(TurretEntity turret) {
        if (turret == null) return false;
        CompoundNBT data = turret.getPersistentData();

        try {
            TurretState state = turret.getState();
            if (state == TurretState.FALLING || state == TurretState.DEAD) return true;
            return data.getBoolean(FALLEN_VOICE_LOCK);
        } catch (Throwable ignored) {
            return data.getBoolean(FALLEN_VOICE_LOCK);
        }
    }

    /** If a turret is stood back up/re-armed after having fallen over, it must be allowed to speak again. */
    public static void unlockFallenVoiceIfRecovered(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;

        CompoundNBT data = turret.getPersistentData();
        if (!data.getBoolean(FALLEN_VOICE_LOCK)) return;

        TurretState state;
        try {
            state = turret.getState();
        } catch (Throwable ignored) {
            return;
        }

        if (state == TurretState.FALLING || state == TurretState.DEAD) {
            return;
        }

        clearQueue(turret);
        stopHeldChatter(turret);
        clearDelayedInterrupt(data);
        data.remove(FALLEN_VOICE_LOCK);
        data.remove(FALLEN_VOICE_RECOVERY_GAME_TIME);
        data.remove(FIZZLE_VOICE_REQUESTED);
        data.remove(FIZZLE_VOICE_STARTED);
        data.remove(FIZZLE_VOICE_FINISHED);
        data.remove(CURRENT_LINE);
        data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
    }

    public static boolean isHeldByPlayer(TurretEntity turret) {
        return turret != null && turret.getVehicle() instanceof PlayerEntity;
    }

    public static void clearLostTargetVoices(TurretEntity turret) {
        if (turret == null) return;
        CompoundNBT data = turret.getPersistentData();
        removeQueuedLostTargetLines(data);
        String current = data.getString(CURRENT_LINE);
        if (Line.SEARCH.name().equals(current) || Line.AUTOSEARCH.name().equals(current) || Line.RETIRE.name().equals(current)) {
            data.remove(CURRENT_LINE);
            data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
            stopTurretVoiceLine(turret);
        }
    }

    /** Schedule a hard voice transition for a few ticks later. */
    public static void scheduleInterrupt(TurretEntity turret, Line line, long delayTicks) {
        if (turret == null || line == null || turret.level == null || !turret.level.isClientSide) return;
        if (CubeLockdown.isDisabledElement(turret)) return;
        if (!GlacierConfig.turretVoicelinesEnabled()) return;
        if (!turret.isAlive()) return;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) return;
        data.putString(DELAYED_INTERRUPT_LINE, line.name());
        data.putLong(DELAYED_INTERRUPT_GAME_TIME, turret.level.getGameTime() + Math.max(0L, delayTicks));
    }

    private static void tickDelayedInterruptLine(TurretEntity turret, CompoundNBT data) {
        if (!data.contains(DELAYED_INTERRUPT_LINE)) return;
        if (!GlacierConfig.turretVoicelinesEnabled() || !turret.isAlive()) {
            clearDelayedInterrupt(data);
            return;
        }
        long now = turret.level.getGameTime();
        if (now < data.getLong(DELAYED_INTERRUPT_GAME_TIME)) return;

        Line line = parseLine(data.getString(DELAYED_INTERRUPT_LINE));
        clearDelayedInterrupt(data);
        if (line != null) {
            interrupt(turret, line);
        }
    }

    private static void clearDelayedInterrupt(CompoundNBT data) {
        data.remove(DELAYED_INTERRUPT_LINE);
        data.remove(DELAYED_INTERRUPT_GAME_TIME);
    }

    public static void clearQueue(TurretEntity turret) {
        if (turret == null) return;
        CompoundNBT data = turret.getPersistentData();
        data.remove(QUEUED_LINES);
        data.remove(LEGACY_QUEUED_LINE);
    }

    public static void startHeldChatter(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;
        if (CubeLockdown.isDisabledElement(turret)) return;
        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) return;
        clearLostTargetVoices(turret);

        boolean alreadyActive = data.getBoolean(HELD_CHATTER_ACTIVE);
        data.putBoolean(HELD_CHATTER_ACTIVE, true);
        data.putBoolean(HELD_CHATTER_WAS_HELD, true);
        data.putLong(HELD_CHATTER_LAST_SEEN_HELD_GAME_TIME, turret.level.getGameTime());

        if (alreadyActive) {
            return;
        }

        // Picking up a Portal turret is a hard state change: cut attack/search audio and immediately switch to the carried panic/personality pool.
        if (interrupt(turret, Line.PICKUP)) {
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, getBusyUntilGameTime(turret) + HELD_CHATTER_GAP_TICKS);
        } else {
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, turret.level.getGameTime());
            tickHeldChatter(turret, true);
        }
    }

    public static void stopHeldChatter(TurretEntity turret) {
        if (turret == null) return;
        CompoundNBT data = turret.getPersistentData();
        data.remove(HELD_CHATTER_ACTIVE);
        data.remove(HELD_CHATTER_NEXT_GAME_TIME);
        data.remove(HELD_CHATTER_WAS_HELD);
        data.remove(HELD_CHATTER_LAST_SEEN_HELD_GAME_TIME);
    }

    /** Live Portal-style carried chatter loop. */
    public static void tickHeldChatter(TurretEntity turret, boolean heldByPlayer) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;
        if (CubeLockdown.isDisabledElement(turret)) {
            silence(turret);
            return;
        }

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) {
            stopHeldChatter(turret);
            clearDelayedInterrupt(data);
            return;
        }

        tickDelayedInterruptLine(turret, data);

        if (!GlacierConfig.turretVoicelinesEnabled() || !turret.isAlive()) {
            stopHeldChatter(turret);
            return;
        }

        long now = turret.level.getGameTime();

        if (heldByPlayer) {
            data.putLong(HELD_CHATTER_LAST_SEEN_HELD_GAME_TIME, now);
        } else {
            // PortalMod pickup is ride/passenger based, but tick order can briefly report no vehicle during the same pickup/drop transition.
            long lastSeenHeld = data.getLong(HELD_CHATTER_LAST_SEEN_HELD_GAME_TIME);
            if (!data.getBoolean(HELD_CHATTER_ACTIVE) || lastSeenHeld <= 0L || now - lastSeenHeld > 8L) {
                if (data.getBoolean(HELD_CHATTER_WAS_HELD) || data.getBoolean(HELD_CHATTER_ACTIVE)) {
                    stopHeldChatter(turret);
                }
                return;
            }
        }

        if (!data.getBoolean(HELD_CHATTER_ACTIVE)) {
            data.putBoolean(HELD_CHATTER_ACTIVE, true);
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, now);
        }
        data.putBoolean(HELD_CHATTER_WAS_HELD, true);

        long next = data.getLong(HELD_CHATTER_NEXT_GAME_TIME);
        if (next <= 0L) {
            next = now;
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, next);
        }

        if (now < next) return;

        if (playIfReady(turret, Line.PICKUP)) {
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, getBusyUntilGameTime(turret) + HELD_CHATTER_GAP_TICKS);
        } else {
            long busyUntil = getBusyUntilGameTime(turret);
            data.putLong(HELD_CHATTER_NEXT_GAME_TIME, Math.max(now + 1L, busyUntil + HELD_CHATTER_GAP_TICKS));
        }
    }

    /** Called from TestElementEntity.fizzleTick() HEAD for turrets. */
    public static boolean tickFizzleVoice(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return false;
        if (CubeLockdown.isDisabledElement(turret)) return false;
        if (!GlacierConfig.turretVoicelinesEnabled() || !turret.isAlive()) return false;

        CompoundNBT data = turret.getPersistentData();
        cleanupLegacyKeys(data);
        if (isFallenVoiceLocked(turret)) return false;

        if (data.getBoolean(FIZZLE_VOICE_FINISHED)) return false;

        boolean alreadyRequested = data.getBoolean(FIZZLE_VOICE_REQUESTED);

        if (isCurrentLine(turret, Line.FIZZLER)) {
            data.putBoolean(FIZZLE_VOICE_STARTED, true);
            if (!isBusy(turret)) {
                data.putBoolean(FIZZLE_VOICE_FINISHED, true);
                clearQueue(turret);
                return false;
            }
            return true;
        }

        if (data.getBoolean(FIZZLE_VOICE_STARTED)) {
            // The FIZZLER line was current and has now finished/cleared.
            data.putBoolean(FIZZLE_VOICE_FINISHED, true);
            clearQueue(turret);
            return false;
        }

        if (!alreadyRequested) {
            // Fizzling is also a hard Portal state change.
            data.putBoolean(FIZZLE_VOICE_REQUESTED, true);
            interrupt(turret, Line.FIZZLER);
            data.putBoolean(FIZZLE_VOICE_STARTED, true);
        }

        return isCurrentLine(turret, Line.FIZZLER) || isBusy(turret);
    }

    /** Stops every added Glacier turret reaction immediately. */
    public static void silence(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;

        CompoundNBT data = turret.getPersistentData();
        clearQueue(turret);
        stopHeldChatter(turret);
        clearDelayedInterrupt(data);
        data.remove(CURRENT_LINE);
        data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, 0L);
        stopTurretVoiceLine(turret);
    }

    private static void stopTurretVoiceLine(TurretEntity turret) {
        if (turret == null || turret.level == null || !turret.level.isClientSide) return;
        TurretVoiceSoundClient.handle(turret.getId(), null, 1, true);
    }

    // Backward-compatible no-op helpers for older mixin code paths.
    public static void markPickupVoiceHandledThisRide(TurretEntity turret) {
        startHeldChatter(turret);
    }

    public static boolean consumePickupVoiceHandledThisRide(TurretEntity turret) {
        return false;
    }

    private static boolean playNow(TurretEntity turret, Line line) {
        if (turret == null || line == null || turret.level == null || !turret.level.isClientSide) return false;
        if (CubeLockdown.isDisabledElement(turret)) return false;
        if (!GlacierConfig.turretVoicelinesEnabled()) return false;
        if (!turret.isAlive()) return false;

        CompoundNBT data = turret.getPersistentData();
        SoundEvent sound = line.sound.get();
        if (sound == null || sound.getRegistryName() == null) return false;
        TurretVoiceSoundClient.handle(turret.getId(), sound.getRegistryName(), line.busyTicks, false);
        data.putString(CURRENT_LINE, line.name());
        data.putLong(VOICE_BUSY_UNTIL_GAME_TIME, turret.level.getGameTime() + line.busyTicks);
        return true;
    }

    private static void enqueue(CompoundNBT data, Line line) {
        if (line == null) return;

        List<Line> queue = readQueue(data);

        // Panic/death/laser/fizzler events replace pending chatter, but normal Portal target transitions must stay sequential: SEARCH -> AUTOSEARCH -> RETIRE.
        if (line.priority >= 90) {
            queue.clear();
        }

        if (!queue.isEmpty()) {
            Line last = queue.get(queue.size() - 1);
            if (last == line) {
                writeQueue(data, queue);
                return;
            }
        }

        queue.add(line);
        while (queue.size() > MAX_QUEUE_SIZE) {
            queue.remove(0);
        }
        writeQueue(data, queue);
    }

    private static boolean isLostTargetLine(Line line) {
        return line == Line.SEARCH || line == Line.AUTOSEARCH || line == Line.RETIRE;
    }

    private static void removeQueuedLostTargetLines(CompoundNBT data) {
        List<Line> queue = readQueue(data);
        if (queue.isEmpty()) return;
        queue.removeIf(GlacierTurretVoice::isLostTargetLine);
        writeQueue(data, queue);
    }

    private static Line pollQueuedLine(CompoundNBT data) {
        List<Line> queue = readQueue(data);
        if (queue.isEmpty()) return null;
        Line line = queue.remove(0);
        writeQueue(data, queue);
        return line;
    }

    private static Line parseLine(String name) {
        if (name == null || name.isEmpty()) return null;
        try {
            return Line.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static List<Line> readQueue(CompoundNBT data) {
        List<Line> lines = new ArrayList<>();
        String encoded = data.getString(QUEUED_LINES);
        if (encoded == null || encoded.isEmpty()) return lines;

        String[] parts = encoded.split("\\|");
        for (String part : parts) {
            if (part == null || part.isEmpty()) continue;
            try {
                lines.add(Line.valueOf(part));
            } catch (IllegalArgumentException ignored) {
                // Drop unknown/stale enum names.
            }
        }
        return lines;
    }

    private static void writeQueue(CompoundNBT data, List<Line> lines) {
        if (lines == null || lines.isEmpty()) {
            data.remove(QUEUED_LINES);
            return;
        }

        StringBuilder builder = new StringBuilder();
        for (Line line : lines) {
            if (line == null) continue;
            if (builder.length() > 0) builder.append('|');
            builder.append(line.name());
        }

        if (builder.length() == 0) data.remove(QUEUED_LINES);
        else data.putString(QUEUED_LINES, builder.toString());
    }

    private static void cleanupLegacyKeys(CompoundNBT data) {
        data.remove(LEGACY_VOICE_COOLDOWN_TICKS);
        data.remove(LEGACY_PICKUP_VOICE_HANDLED_THIS_RIDE);

        if (data.contains(LEGACY_QUEUED_LINE) && !data.contains(QUEUED_LINES)) {
            String legacy = data.getString(LEGACY_QUEUED_LINE);
            if (legacy != null && !legacy.isEmpty()) {
                data.putString(QUEUED_LINES, legacy);
            }
        }
        data.remove(LEGACY_QUEUED_LINE);
    }
}
