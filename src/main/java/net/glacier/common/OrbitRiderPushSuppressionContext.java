package net.glacier.common;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Exact, balanced suppression scope for Orbit platform/rider push impulses. */
public final class OrbitRiderPushSuppressionContext {
    private static final ThreadLocal<Deque<Record>> ACTIVE = new ThreadLocal<>();

    private OrbitRiderPushSuppressionContext() {
    }

    public static void enter(PlayerEntity rider, Entity platform) {
        if (rider == null || platform == null || rider.level == null
                || rider.level != platform.level || !rider.isAlive() || !platform.isAlive()) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null) {
            records = new ArrayDeque<>();
            ACTIVE.set(records);
        }
        records.push(new Record(rider, platform));
    }

    /** Removes the matching platform scope even if the local player disappeared during the tick. */
    public static void exit(Entity platform) {
        if (platform == null) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return;
        }

        Record top = records.peek();
        if (top != null && top.matchesPlatform(platform)) {
            records.pop();
        } else {
            records.removeIf(record -> record.matchesPlatform(platform));
        }

        if (records.isEmpty()) {
            ACTIVE.remove();
        }
    }

    /** Returns true only for the exact rider/platform pair in an active scope. */
    public static boolean shouldSuppress(Entity first, Entity second) {
        if (first == null || second == null || first.level == null
                || first.level != second.level) {
            return false;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return false;
        }

        for (Record record : records) {
            if (record.matchesPair(first, second)) {
                return true;
            }
        }
        return false;
    }

    private static final class Record {
        private final Object world;
        private final UUID riderUuid;
        private final UUID platformUuid;
        private final PlayerEntity rider;
        private final Entity platform;

        private Record(PlayerEntity rider, Entity platform) {
            this.world = rider.level;
            this.riderUuid = rider.getUUID();
            this.platformUuid = platform.getUUID();
            this.rider = rider;
            this.platform = platform;
        }

        private boolean matchesPlatform(Entity candidate) {
            return candidate != null
                    && world == candidate.level
                    && platformUuid.equals(candidate.getUUID());
        }

        private boolean matchesPair(Entity first, Entity second) {
            if (world != first.level || world != second.level
                    || rider == null || platform == null
                    || !rider.isAlive() || !platform.isAlive()) {
                return false;
            }

            return (riderUuid.equals(first.getUUID())
                        && platformUuid.equals(second.getUUID()))
                    || (riderUuid.equals(second.getUUID())
                        && platformUuid.equals(first.getUUID()));
        }
    }
}
