package net.glacier.common;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Marks only the collision query used to translate an Orbit Cube rider by the platform's movement. */
public final class OrbitRiderCarryCollisionContext {
    private static final ThreadLocal<Deque<Record>> ACTIVE = new ThreadLocal<>();

    private OrbitRiderCarryCollisionContext() {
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

    public static void exit(PlayerEntity rider, Entity platform) {
        if (rider == null || platform == null) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return;
        }

        Record top = records.peek();
        if (top != null && top.matches(rider, platform)) {
            records.pop();
        } else {
            records.removeIf(record -> record.matches(rider, platform));
        }

        if (records.isEmpty()) {
            ACTIVE.remove();
        }
    }

    public static Entity getSuppressedPlatform(Entity rider) {
        if (!(rider instanceof PlayerEntity) || rider.level == null) {
            return null;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return null;
        }

        for (Record record : records) {
            if (record.matches((PlayerEntity)rider)
                    && record.platform != null
                    && record.platform.isAlive()
                    && record.platform.level == rider.level
                    && record.platformUuid.equals(record.platform.getUUID())) {
                return record.platform;
            }
        }
        return null;
    }

    private static final class Record {
        private final Object world;
        private final UUID riderUuid;
        private final UUID platformUuid;
        private final Entity platform;

        private Record(PlayerEntity rider, Entity platform) {
            this.world = rider.level;
            this.riderUuid = rider.getUUID();
            this.platformUuid = platform.getUUID();
            this.platform = platform;
        }

        private boolean matches(PlayerEntity rider) {
            return rider != null
                    && world == rider.level
                    && riderUuid.equals(rider.getUUID());
        }

        private boolean matches(PlayerEntity rider, Entity platform) {
            return matches(rider)
                    && platform != null
                    && platformUuid.equals(platform.getUUID());
        }
    }
}
