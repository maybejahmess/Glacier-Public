package net.glacier.common;

import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Narrows supporting-platform suppression to a player's pose-fit query. */
public final class OrbitRiderPoseCollisionContext {
    private static final ThreadLocal<Deque<Record>> ACTIVE = new ThreadLocal<>();

    private OrbitRiderPoseCollisionContext() {
    }

    /** Pushes one balanced canEnterPose invocation marker. */
    public static void enter(PlayerEntity rider, Entity platform, Pose pose) {
        if (rider == null || pose == null || rider.level == null) {
            return;
        }
        if (platform != null
                && (platform.level != rider.level || !platform.isAlive())) {
            platform = null;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null) {
            records = new ArrayDeque<>();
            ACTIVE.set(records);
        }
        records.push(new Record(rider, platform, pose));
    }

    public static void exit(PlayerEntity rider, Pose pose) {
        if (rider == null || pose == null) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return;
        }

        Record top = records.peek();
        if (top != null && top.matches(rider, pose)) {
            records.pop();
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
                    && record.platformUuid != null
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
        private final Pose pose;
        private final Entity platform;

        private Record(PlayerEntity rider, Entity platform, Pose pose) {
            this.world = rider.level;
            this.riderUuid = rider.getUUID();
            this.platformUuid = platform == null ? null : platform.getUUID();
            this.pose = pose;
            this.platform = platform;
        }

        private boolean matches(PlayerEntity rider) {
            return rider != null
                    && world == rider.level
                    && riderUuid.equals(rider.getUUID());
        }

        private boolean matches(PlayerEntity rider, Pose pose) {
            return this.pose == pose && matches(rider);
        }
    }
}
