package net.glacier.util;

import net.glacier.init.ItemInit;
import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portal.PortalPair;
import net.portalmod.common.sorted.portalgun.PortalGun;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Hammer-offhand configuration bridge for Portal Gun channels and per-shot locks. */
public final class PortalGunHammerConfiguration {
    public static final String TARGET_PORTAL_GUN_NBT = "GlacierHammerPortalGun";
    public static final String LOCKED_NBT = "Locked";
    public static final String CHANNEL_NBT = "PortalGunChannel";
    public static final String FIRE_MASK_NBT = "GlacierPortalFireMask";
    /** Per-player Clipbrush overlay. This never replaces the gun's mapper-configured base mask. */
    public static final String ZONE_LOCK_MASK_NBT = "GlacierClipbrushPortalLockMask";
    private static final String LEGACY_LOCK_MIRROR_NBT = "GlacierPortalLegacyLockMirror";
    public static final String TRI_SHOT_NBT = "GlacierPortalGunTriShot";
    /** Kept only so old packets/screens do not explode; v433 uses the editable UUID field instead. */
    public static final String COPY_CHANNEL_NBT = "GlacierCopyPortalGunChannel";

    public static final int PRIMARY = 1;
    public static final int SECONDARY = 2;
    public static final int TERTIARY = 4;

    // Kept for older screen/data compatibility. New UI uses FIRE_MASK_NBT directly.
    public static final String MODE_BOTH = "Both";
    public static final String MODE_PRIMARY = "Primary";
    public static final String MODE_SECONDARY = "Secondary";

    private PortalGunHammerConfiguration() {
    }

    public static boolean isConfigurationCombo(PlayerEntity player) {
        if (player == null) return false;
        return player.getMainHandItem().getItem() instanceof PortalGun
                && player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
    }

    public static CompoundNBT snapshot(ServerPlayerEntity player) {
        if (!isConfigurationCombo(player)) return null;
        ItemStack gun = player.getMainHandItem();
        CompoundNBT tag = gun.getOrCreateTag();
        PortalGun portalGun = (PortalGun)gun.getItem();
        portalGun.addDefaultNbt(tag);
        PortalGun.addUUID(gun);

        boolean triShot = gun.getItem() instanceof TriShotPortalGun;
        int mask = getBaseFireMask(gun);
        setFireMask(gun, mask); // migrate legacy Locked-only guns immediately.

        CompoundNBT data = new CompoundNBT();
        data.putBoolean(TARGET_PORTAL_GUN_NBT, true);
        data.putBoolean(TRI_SHOT_NBT, triShot);
        data.putInt(FIRE_MASK_NBT, mask);
        data.putString(LOCKED_NBT, tag.getString(LOCKED_NBT));
        data.putString(CHANNEL_NBT, channelFor(gun));
        return data;
    }

    public static boolean apply(ServerPlayerEntity player, CompoundNBT data) {
        if (player == null || data == null || !data.getBoolean(TARGET_PORTAL_GUN_NBT)
                || !isConfigurationCombo(player)) return false;

        ItemStack gun = player.getMainHandItem();
        CompoundNBT tag = gun.getOrCreateTag();
        ((PortalGun)gun.getItem()).addDefaultNbt(tag);
        PortalGun.addUUID(gun);

        boolean triShot = gun.getItem() instanceof TriShotPortalGun;

        // The Hammer UUID field edits PortalMod's real gunUUID, not an alias.  Apply it as
        // soon as a valid UUID reaches the server so Ctrl+V / typing in the open screen can
        // relink the physical gun live.  Old portals are closed under the old identity first
        // so UUID changes cannot strand an unreachable pair in PortalManager.
        Optional<UUID> requestedUuid = parsePhysicalUuid(data.getString(CHANNEL_NBT));
        Optional<UUID> currentUuid = PortalGun.getUUID(gun);
        if (requestedUuid.isPresent() && (!currentUuid.isPresent() || !requestedUuid.get().equals(currentUuid.get()))) {
            if (currentUuid.isPresent()) {
                closePortalsForOldIdentity(currentUuid.get(), triShot);
                if (triShot) {
                    TriShotPortalRuntime.unregisterServerRootAndBroadcast(currentUuid.get());
                }
            }
            tag.putUUID("gunUUID", requestedUuid.get());
            if (triShot) {
                TriShotPortalRuntime.registerServerRootAndBroadcast(requestedUuid.get());
            }
        }

        int mask = data.contains(FIRE_MASK_NBT)
                ? data.getInt(FIRE_MASK_NBT)
                : legacyMask(sanitizeLock(data.getString(LOCKED_NBT)), triShot);
        setFireMask(gun, mask);
        return true;
    }

    /** Stable visible channel for a physical gun: PortalMod's real canonical gun UUID. */
    public static String channelFor(ItemStack gun) {
        if (gun == null || !(gun.getItem() instanceof PortalGun)) return "";
        Optional<UUID> uuid = PortalGun.getUUID(gun);
        if (!uuid.isPresent()) return "";
        return uuid.get().toString().toLowerCase(Locale.ROOT);
    }

    /** Display-only variant that never creates an id client-side. */
    public static String channelForDisplay(ItemStack gun) {
        return channelFor(gun);
    }


    /** Parse only a real Portal Gun UUID. Named AutoPortal channels intentionally do not pass this. */
    public static Optional<UUID> parsePhysicalUuid(String value) {
        String clean = value == null ? "" : value.trim();
        if (clean.matches("(?i)[0-9a-f]{32}")) {
            clean = clean.substring(0, 8) + "-" + clean.substring(8, 12) + "-"
                    + clean.substring(12, 16) + "-" + clean.substring(16, 20) + "-" + clean.substring(20);
        }
        try {
            return Optional.of(UUID.fromString(clean));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static void closePortalsForOldIdentity(UUID root, boolean triShot) {
        if (root == null) return;
        PortalManager manager = PortalManager.getInstance();
        manager.clearScheduledPlacements(root);
        closePair(manager, root);
        if (triShot) {
            UUID companion = TriShotPortalRuntime.companionUuid(root);
            manager.clearScheduledPlacements(companion);
            closePair(manager, companion);
        }
    }

    private static void closePair(PortalManager manager, UUID uuid) {
        PortalPair pair = manager.getPair(uuid);
        if (pair == null) return;
        PortalEntity primary = pair.get(PortalEnd.PRIMARY);
        PortalEntity secondary = pair.get(PortalEnd.SECONDARY);
        if (primary != null && primary.isAlive()) manager.scheduleRemoval(primary);
        if (secondary != null && secondary.isAlive()) manager.scheduleRemoval(secondary);
    }

    /** Resolve copied physical-gun channels exactly; legacy mapper names keep their deterministic behavior. */
    public static UUID rootForChannel(String channel) {
        Optional<UUID> physical = parsePhysicalUuid(channel);
        if (physical.isPresent()) return physical.get();
        return UUID.nameUUIDFromBytes(("glacier:autoportal:" + IcePickConfig.sanitizeChannel(channel))
                .getBytes(StandardCharsets.UTF_8));
    }

    public static int allMask(ItemStack gun) {
        return gun != null && gun.getItem() instanceof TriShotPortalGun
                ? PRIMARY | SECONDARY | TERTIARY : PRIMARY | SECONDARY;
    }

    public static int allMask(boolean triShot) {
        return triShot ? PRIMARY | SECONDARY | TERTIARY : PRIMARY | SECONDARY;
    }


    public static boolean hasExplicitFireMask(ItemStack gun) {
        if (gun == null || !gun.hasTag()) return false;
        CompoundNBT tag = gun.getTag();
        return tag.contains(FIRE_MASK_NBT, 3)
                || (tag.contains(ZONE_LOCK_MASK_NBT, 3) && tag.getInt(ZONE_LOCK_MASK_NBT) != 0);
    }

    /** Mapper/Hammer-authored mask before any Clipbrush player-zone lock is applied. */
    public static int getBaseFireMask(ItemStack gun) {
        if (gun == null || !(gun.getItem() instanceof PortalGun)) return 0;
        boolean triShot = gun.getItem() instanceof TriShotPortalGun;
        CompoundNBT tag = gun.getOrCreateTag();
        if (tag.contains(FIRE_MASK_NBT, 3)) {
            String currentLegacy = sanitizeLock(tag.getString(LOCKED_NBT));
            if (tag.contains(LEGACY_LOCK_MIRROR_NBT, 8)) {
                String mirrored = sanitizeLock(tag.getString(LEGACY_LOCK_MIRROR_NBT));
                // PortalMod's crafting recipe and third-party tools can still edit the native
                // Locked string directly. If it changed outside Glacier, migrate that edit into
                // the authoritative bitmask instead of leaving a stale Hammer mask behind.
                if (!currentLegacy.equals(mirrored)) {
                    int migrated = legacyMask(currentLegacy, triShot);
                    tag.putInt(FIRE_MASK_NBT, migrated);
                    tag.putString(LEGACY_LOCK_MIRROR_NBT, currentLegacy);
                    return migrated;
                }
            }
            return tag.getInt(FIRE_MASK_NBT) & allMask(triShot);
        }
        return legacyMask(sanitizeLock(tag.getString(LOCKED_NBT)), triShot);
    }

    /** Effective mask after the player's persistent/inside-only Clipbrush lock overlay. */
    public static int getFireMask(ItemStack gun) {
        int base = getBaseFireMask(gun);
        if (gun == null || !gun.hasTag()) return base;
        int zoneLocks = gun.getTag().getInt(ZONE_LOCK_MASK_NBT) & allMask(gun);
        return base & ~zoneLocks;
    }

    /** Set the transient/persistent-player Clipbrush overlay without altering the gun's own lock configuration. */
    public static boolean setZoneLockMask(ItemStack gun, int mask) {
        if (gun == null || !(gun.getItem() instanceof PortalGun)) return false;
        int clean = mask & allMask(gun);
        CompoundNBT tag = gun.getOrCreateTag();
        int old = tag.contains(ZONE_LOCK_MASK_NBT, 3) ? (tag.getInt(ZONE_LOCK_MASK_NBT) & allMask(gun)) : 0;
        if (old == clean) return false;
        if (clean == 0) tag.remove(ZONE_LOCK_MASK_NBT);
        else tag.putInt(ZONE_LOCK_MASK_NBT, clean);
        return true;
    }

    public static void setFireMask(ItemStack gun, int mask) {
        if (gun == null || !(gun.getItem() instanceof PortalGun)) return;
        boolean triShot = gun.getItem() instanceof TriShotPortalGun;
        int clean = mask & allMask(triShot);
        CompoundNBT tag = gun.getOrCreateTag();
        tag.putInt(FIRE_MASK_NBT, clean);
        syncLegacyLock(tag, clean, triShot);
        tag.putString(LEGACY_LOCK_MIRROR_NBT, sanitizeLock(tag.getString(LOCKED_NBT)));
    }

    public static boolean isShotAllowed(ItemStack gun, int bit) {
        return (getFireMask(gun) & bit) != 0;
    }

    public static int sanitizeMask(int mask, boolean triShot) {
        return mask & allMask(triShot);
    }


    public static String describeFireMask(int mask, boolean triShot) {
        int clean = sanitizeMask(mask, triShot);
        if (clean == 0) return "None";
        if (clean == allMask(triShot)) return triShot ? "All" : "Both";
        StringBuilder out = new StringBuilder();
        if ((clean & PRIMARY) != 0) out.append("Primary");
        if ((clean & SECONDARY) != 0) { if (out.length() > 0) out.append(" + "); out.append("Secondary"); }
        if (triShot && (clean & TERTIARY) != 0) { if (out.length() > 0) out.append(" + "); out.append("Tertiary"); }
        return out.toString();
    }

    private static int legacyMask(String lock, boolean triShot) {
        int all = allMask(triShot);
        String clean = sanitizeLock(lock);
        if ("Left".equals(clean)) return (all & ~PRIMARY);
        if ("Right".equals(clean)) return (all & ~SECONDARY);
        if (triShot && "Tertiary".equals(clean)) return (all & ~TERTIARY);
        if ("All".equals(clean) || "Both".equals(clean) || "Disabled".equals(clean)) return 0;
        return all;
    }

    /** Keep native PortalMod's one-side lock meaningful whenever this mask can be represented by it. */
    private static void syncLegacyLock(CompoundNBT tag, int mask, boolean triShot) {
        int all = allMask(triShot);
        if (mask == all) {
            tag.putString(LOCKED_NBT, "None");
        } else if ((mask & PRIMARY) == 0 && (mask & ~PRIMARY) == (all & ~PRIMARY)) {
            tag.putString(LOCKED_NBT, "Left");
        } else if ((mask & SECONDARY) == 0 && (mask & ~SECONDARY) == (all & ~SECONDARY)) {
            tag.putString(LOCKED_NBT, "Right");
        } else if (triShot && (mask & TERTIARY) == 0 && (mask & ~TERTIARY) == (all & ~TERTIARY)) {
            tag.putString(LOCKED_NBT, "Tertiary");
        } else {
            // Glacier's mask is authoritative for combinations PortalMod's single string cannot encode.
            tag.putString(LOCKED_NBT, "None");
        }
    }

    public static String sanitizeLock(String value) {
        if ("Left".equalsIgnoreCase(value)) return "Left";
        if ("Right".equalsIgnoreCase(value)) return "Right";
        if ("Tertiary".equalsIgnoreCase(value)) return "Tertiary";
        if ("All".equalsIgnoreCase(value)) return "All";
        if ("Both".equalsIgnoreCase(value)) return "Both";
        if ("Disabled".equalsIgnoreCase(value)) return "Disabled";
        return "None";
    }

    /** Backwards compatibility for older Glacier PortalGunHammerScreen packets. */
    public static String modeForLock(String lock) {
        String clean = sanitizeLock(lock);
        if ("Right".equals(clean)) return MODE_PRIMARY;
        if ("Left".equals(clean)) return MODE_SECONDARY;
        return MODE_BOTH;
    }

    public static String lockForMode(String mode) {
        String clean = sanitizeMode(mode);
        if (MODE_PRIMARY.equals(clean)) return "Right";
        if (MODE_SECONDARY.equals(clean)) return "Left";
        return "None";
    }

    public static String sanitizeMode(String mode) {
        if (MODE_PRIMARY.equalsIgnoreCase(mode)) return MODE_PRIMARY;
        if (MODE_SECONDARY.equalsIgnoreCase(mode)) return MODE_SECONDARY;
        return MODE_BOTH;
    }
}
