package net.glacier.common;

import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/** Marks the narrow Entity#canEnterPose(STANDING) query used by the optional cubeHeadCollision gamerule. */
public final class CubeHeadCollisionPoseContext {
    private static final ThreadLocal<Deque<Record>> ACTIVE = new ThreadLocal<>();

    private CubeHeadCollisionPoseContext() {
    }

    public static void enter(PlayerEntity player, Pose pose) {
        if (player == null || player.level == null || pose == null) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null) {
            records = new ArrayDeque<>();
            ACTIVE.set(records);
        }
        records.push(new Record(player, pose));
    }

    public static void exit(PlayerEntity player, Pose pose) {
        if (player == null || pose == null) {
            return;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return;
        }

        Record top = records.peek();
        if (top != null && top.matches(player, pose)) {
            records.pop();
        }

        if (records.isEmpty()) {
            ACTIVE.remove();
        }
    }

    public static boolean isActive(PlayerEntity player) {
        if (player == null || player.level == null) {
            return false;
        }

        Deque<Record> records = ACTIVE.get();
        if (records == null || records.isEmpty()) {
            return false;
        }

        for (Record record : records) {
            if (record.matches(player) && record.pose == Pose.STANDING) {
                return true;
            }
        }
        return false;
    }

    private static final class Record {
        private final Object world;
        private final UUID playerUuid;
        private final Pose pose;

        private Record(PlayerEntity player, Pose pose) {
            this.world = player.level;
            this.playerUuid = player.getUUID();
            this.pose = pose;
        }

        private boolean matches(PlayerEntity player) {
            return player != null
                    && world == player.level
                    && playerUuid.equals(player.getUUID());
        }

        private boolean matches(PlayerEntity player, Pose pose) {
            return this.pose == pose && matches(player);
        }
    }
}
