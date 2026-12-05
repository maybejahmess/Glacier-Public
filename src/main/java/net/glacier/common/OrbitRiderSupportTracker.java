package net.glacier.common;

import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Short-lived support ownership shared by the Orbit Cube server carry, the local client carry controller, and the player sneak-edge mixin. */
public final class OrbitRiderSupportTracker {
    private static final long SUPPORT_GRACE_TICKS = 3L;
    /** Raw crouch intent is sent separately from vanilla's entity flag while the player is riding. */
    private static final long CROUCH_INTENT_GRACE_TICKS = 5L;
    /** Releasing Shift at the final top-face sliver must not instantly discard the moving-platform edge clamp. */
    private static final long STAND_EDGE_RELEASE_GRACE_TICKS = 4L;
    private static final Map<World, Map<UUID, SupportRecord>> SUPPORT_BY_WORLD =
            new WeakHashMap<>();

    private OrbitRiderSupportTracker() {
    }

    public static synchronized void markSupported(PlayerEntity player, Entity platform) {
        if (player == null || platform == null || player.level == null
                || platform.level != player.level || !player.isAlive() || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            return;
        }

        Map<UUID, SupportRecord> records = SUPPORT_BY_WORLD
                .computeIfAbsent(player.level, ignored -> new HashMap<>());
        SupportRecord existing = records.get(player.getUUID());
        long gameTime = player.level.getGameTime();

        // Preserve the separately synchronized crouch intent while the same platform refreshes support every tick.
        if (existing != null && existing.platformUuid.equals(platform.getUUID())) {
            existing.platform = platform;
            existing.gameTime = gameTime;
            return;
        }

        records.put(player.getUUID(), new SupportRecord(platform, gameTime));
    }

    public static synchronized boolean isSupported(PlayerEntity player) {
        return findActiveRecord(player) != null;
    }

    public static synchronized boolean isSupportedBy(PlayerEntity player, Entity platform) {
        if (platform == null) {
            return false;
        }
        SupportRecord record = findActiveRecord(player);
        return record != null && record.platformUuid.equals(platform.getUUID());
    }

    /** Stores the physical crouch-key state sent by the local rider. */
    public static synchronized void markCrouchIntent(PlayerEntity player,
                                                      Entity platform,
                                                      boolean crouching) {
        if (player == null || platform == null || player.level == null
                || platform.level != player.level) {
            return;
        }

        SupportRecord record = findActiveRecord(player);
        if (record == null || !record.platformUuid.equals(platform.getUUID())) {
            return;
        }

        long gameTime = player.level.getGameTime();
        if (record.crouchRequested && !crouching) {
            record.edgeReleaseUntilGameTime = gameTime + STAND_EDGE_RELEASE_GRACE_TICKS;
        } else if (crouching) {
            record.edgeReleaseUntilGameTime = Long.MIN_VALUE;
        }

        record.crouchRequested = crouching;
        record.crouchGameTime = gameTime;
    }

    public static synchronized boolean isCrouchRequested(PlayerEntity player) {
        if (player == null) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            return true;
        }

        SupportRecord record = findActiveRecord(player);
        if (record == null || !record.crouchRequested) {
            return false;
        }

        long age = player.level.getGameTime() - record.crouchGameTime;
        return age >= 0L && age <= CROUCH_INTENT_GRACE_TICKS;
    }

    public static synchronized boolean isCrouchRequestedBy(PlayerEntity player,
                                                            Entity platform) {
        if (platform == null) {
            return false;
        }
        SupportRecord record = findActiveRecord(player);
        if (record == null || !record.platformUuid.equals(platform.getUUID())) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            return true;
        }
        if (!record.crouchRequested) {
            return false;
        }
        long age = player.level.getGameTime() - record.crouchGameTime;
        return age >= 0L && age <= CROUCH_INTENT_GRACE_TICKS;
    }


    /** True while crouching or briefly transitioning back to standing. */
    public static synchronized boolean shouldProtectEdgeBy(PlayerEntity player,
                                                             Entity platform) {
        if (platform == null) {
            return false;
        }
        if (isCrouchRequestedBy(player, platform)) {
            return true;
        }

        SupportRecord record = findActiveRecord(player);
        if (record == null || !record.platformUuid.equals(platform.getUUID())) {
            return false;
        }
        long gameTime = player.level.getGameTime();
        return record.edgeReleaseUntilGameTime != Long.MIN_VALUE
                && gameTime >= 0L
                && gameTime <= record.edgeReleaseUntilGameTime;
    }

    /** Returns the exact currently-authorized moving platform. */
    public static synchronized Entity getSupportedPlatform(PlayerEntity player) {
        // Player collision/pose code calls this even in maps with zero Orbit Cubes.
        // Checking the lightweight support map first avoids the more expensive
        // PortalMod momentum/portal-traversal guard unless a rider is registered.
        SupportRecord record = findActiveRecord(player);
        if (record == null) {
            return null;
        }
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            clear(player);
            return null;
        }

        Entity platform = record.platform;
        if (platform == null || !platform.isAlive()
                || platform.level != player.level
                || !record.platformUuid.equals(platform.getUUID())
                || CubeLockdown.hasNoEntityCollision(platform)) {
            clear(player);
            return null;
        }
        return platform;
    }

    /** Release short-lived platform references when a world is detached. */
    public static synchronized void clearWorld(World world) {
        if (world == null) {
            return;
        }
        SUPPORT_BY_WORLD.remove(world);
    }

    public static synchronized void clear(PlayerEntity player) {
        if (player == null || player.level == null) {
            return;
        }
        Map<UUID, SupportRecord> records = SUPPORT_BY_WORLD.get(player.level);
        if (records != null) {
            records.remove(player.getUUID());
            if (records.isEmpty()) {
                SUPPORT_BY_WORLD.remove(player.level);
            }
        }
    }

    public static synchronized List<PlayerEntity> clearSupportedBy(Entity platform) {
        List<PlayerEntity> riders = new ArrayList<>();
        if (platform == null || platform.level == null) {
            return riders;
        }

        Map<UUID, SupportRecord> records = SUPPORT_BY_WORLD.get(platform.level);
        if (records == null || records.isEmpty()) {
            return riders;
        }

        UUID platformUuid = platform.getUUID();
        Iterator<Map.Entry<UUID, SupportRecord>> iterator = records.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, SupportRecord> entry = iterator.next();
            SupportRecord record = entry.getValue();
            if (record == null || !platformUuid.equals(record.platformUuid)) {
                continue;
            }

            Entity riderEntity = platform.level instanceof net.minecraft.world.server.ServerWorld
                    ? ((net.minecraft.world.server.ServerWorld)platform.level).getEntity(entry.getKey())
                    : null;
            if (riderEntity instanceof PlayerEntity) {
                riders.add((PlayerEntity)riderEntity);
            }
            iterator.remove();
        }

        if (records.isEmpty()) {
            SUPPORT_BY_WORLD.remove(platform.level);
        }
        return riders;
    }

    private static SupportRecord findActiveRecord(PlayerEntity player) {
        if (player == null || player.level == null || !player.isAlive()) {
            return null;
        }

        Map<UUID, SupportRecord> records = SUPPORT_BY_WORLD.get(player.level);
        if (records == null) {
            return null;
        }

        SupportRecord record = records.get(player.getUUID());
        if (record == null) {
            return null;
        }

        if (record.platform == null
                || !record.platform.isAlive()
                || record.platform.level != player.level
                || CubeLockdown.hasNoEntityCollision(record.platform)) {
            records.remove(player.getUUID());
            if (records.isEmpty()) {
                SUPPORT_BY_WORLD.remove(player.level);
            }
            return null;
        }

        long age = player.level.getGameTime() - record.gameTime;
        if (age < 0L || age > SUPPORT_GRACE_TICKS) {
            records.remove(player.getUUID());
            if (records.isEmpty()) {
                SUPPORT_BY_WORLD.remove(player.level);
            }
            return null;
        }
        return record;
    }

    private static final class SupportRecord {
        private Entity platform;
        private final UUID platformUuid;
        private long gameTime;
        private boolean crouchRequested;
        private long crouchGameTime = Long.MIN_VALUE;
        private long edgeReleaseUntilGameTime = Long.MIN_VALUE;

        private SupportRecord(Entity platform, long gameTime) {
            this.platform = platform;
            this.platformUuid = platform.getUUID();
            this.gameTime = gameTime;
        }
    }
}
