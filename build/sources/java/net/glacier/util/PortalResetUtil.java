package net.glacier.util;

import com.mojang.datafixers.util.Pair;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.fml.network.PacketDistributor;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portal.PortalPair;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunAnimation;
import net.portalmod.common.sorted.portalgun.SPortalGunAnimationPacket;
import net.portalmod.core.init.PacketInit;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;
import net.portalmod.mixin.glacier.PortalManagerScheduledPlacementsAccessor;

import java.util.ArrayList;
import java.util.Map;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-side selective equivalent of PortalGun.fizzleGunsInInventory(...). */
public final class PortalResetUtil {
    private static final Map<PlayerEntity, ResetStamp> RESET_STAMPS =
            Collections.synchronizedMap(new WeakHashMap<PlayerEntity, ResetStamp>());

    private PortalResetUtil() {}

    public static boolean fizzleGunsInInventory(PlayerEntity player, int requestedMask) {
        int mask = ClipbrushZoneConfiguration.sanitizeMask(requestedMask);
        if (player == null || player.level == null || player.level.isClientSide || mask == 0) return false;
        mask = unprocessedMaskThisTick(player, mask);
        if (mask == 0) return false;

        boolean didFizzleAny = false;
        ArrayList<ItemStack> stacks = new ArrayList<>(player.inventory.items);
        stacks.add(player.getOffhandItem());
        for (ItemStack stack : stacks) {
            if (stack.getItem() instanceof PortalGun) {
                didFizzleAny = fizzleGunItem(stack, mask) || didFizzleAny;
            }
        }

        if (didFizzleAny && player instanceof ServerPlayerEntity) {
            PacketInit.INSTANCE.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) player),
                    new SPortalGunAnimationPacket(UUID.randomUUID(), PortalGunAnimation.FIZZLE));
            player.level.playSound(null, player.position().x, player.position().y, player.position().z,
                    SoundInit.PORTALGUN_FIZZLE.get(), SoundCategory.PLAYERS, 1f, ModUtil.randomSlightSoundPitch());
        }
        return didFizzleAny;
    }

    private static int unprocessedMaskThisTick(PlayerEntity player, int requestedMask) {
        long tick = player.level.getGameTime();
        synchronized (RESET_STAMPS) {
            ResetStamp previous = RESET_STAMPS.get(player);
            if (previous == null || previous.tick != tick) {
                RESET_STAMPS.put(player, new ResetStamp(tick, requestedMask));
                return requestedMask;
            }
            int remaining = requestedMask & ~previous.mask;
            previous.mask |= requestedMask;
            return remaining;
        }
    }

    public static boolean fizzleGunItem(ItemStack stack, int requestedMask) {
        int mask = ClipbrushZoneConfiguration.sanitizeMask(requestedMask);
        Optional<UUID> gunUuid = PortalGun.getUUID(stack);
        if (!gunUuid.isPresent() || mask == 0) return false;

        String lock = stack.hasTag() ? stack.getTag().getString("Locked") : "";
        boolean resetPrimary = (mask & ClipbrushZoneConfiguration.PRIMARY_MASK) != 0 && !"Left".equals(lock);
        boolean resetSecondary = (mask & ClipbrushZoneConfiguration.SECONDARY_MASK) != 0 && !"Right".equals(lock);
        boolean resetTertiary = stack.getItem() instanceof TriShotPortalGun
                && (mask & ClipbrushZoneConfiguration.TERTIARY_MASK) != 0
                && !"Tertiary".equals(lock);
        if (!resetPrimary && !resetSecondary && !resetTertiary) return false;

        UUID rootUuid = gunUuid.get();
        PortalManager manager = PortalManager.getInstance();
        cancelScheduledPlacement(manager, rootUuid, resetPrimary, resetSecondary);

        boolean triShot = stack.getItem() instanceof TriShotPortalGun;
        UUID tertiaryUuid = triShot ? TriShotPortalRuntime.companionUuid(rootUuid) : null;
        if (resetTertiary && tertiaryUuid != null) {
            cancelScheduledPlacement(manager, tertiaryUuid, true, false);
        }

        PortalPair pair = manager.getPair(rootUuid);
        // Read the third pair even when it is not being reset so LastPortal can still point at the
        // only surviving Tertiary portal after a selective Primary/Secondary fizzle.
        PortalPair tertiaryPair = tertiaryUuid == null ? null : manager.getPair(tertiaryUuid);
        if (pair == null && tertiaryPair == null) return false;

        boolean fizzled = false;
        boolean primaryRemains = pair != null && pair.has(PortalEnd.PRIMARY);
        boolean secondaryRemains = pair != null && pair.has(PortalEnd.SECONDARY);
        boolean tertiaryRemains = tertiaryPair != null && tertiaryPair.has(PortalEnd.PRIMARY);

        if (pair != null && resetPrimary && pair.has(PortalEnd.PRIMARY)) {
            PortalEntity primary = pair.get(PortalEnd.PRIMARY);
            manager.scheduleRemoval(primary);
            primaryRemains = false;
            fizzled = true;
        }
        if (pair != null && resetSecondary && pair.has(PortalEnd.SECONDARY)) {
            PortalEntity secondary = pair.get(PortalEnd.SECONDARY);
            manager.scheduleRemoval(secondary);
            secondaryRemains = false;
            fizzled = true;
        }
        if (resetTertiary && tertiaryPair != null && tertiaryPair.has(PortalEnd.PRIMARY)) {
            manager.scheduleRemoval(tertiaryPair.get(PortalEnd.PRIMARY));
            tertiaryRemains = false;
            fizzled = true;
        }

        if (fizzled) {
            int survivors = (primaryRemains ? 1 : 0) + (secondaryRemains ? 1 : 0) + (tertiaryRemains ? 1 : 0);
            int lastPortal = survivors == 1
                    ? primaryRemains ? -1 : secondaryRemains ? 1 : 2
                    : 0;
            stack.getOrCreateTag().putInt("LastPortal", lastPortal);
        }
        return fizzled;
    }

    private static void cancelScheduledPlacement(PortalManager manager, UUID gunUuid,
                                                 boolean primary, boolean secondary) {
        if (!(manager instanceof PortalManagerScheduledPlacementsAccessor)) return;
        Map<?, ?> scheduled = ((PortalManagerScheduledPlacementsAccessor)(Object)manager)
                .glacier$getScheduledPlacements();
        if (scheduled == null) return;
        if (primary) scheduled.remove(new Pair<>(gunUuid, PortalEnd.PRIMARY));
        if (secondary) scheduled.remove(new Pair<>(gunUuid, PortalEnd.SECONDARY));
    }

    private static final class ResetStamp {
        private final long tick;
        private int mask;

        private ResetStamp(long tick, int mask) {
            this.tick = tick;
            this.mask = mask;
        }
    }
}
