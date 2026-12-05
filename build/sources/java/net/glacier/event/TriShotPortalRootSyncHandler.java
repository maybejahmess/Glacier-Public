package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.network.GlacierNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps every client authoritative about which PortalMod UUIDs use Tri-Shot routing. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TriShotPortalRootSyncHandler {
    private TriShotPortalRootSyncHandler() {}

    /**
     * PortalMod also sends its existing portal-pair snapshot from EntityJoinWorldEvent,
     * so mirror Tri-Shot identity at the same lifecycle point for late joiners.
     */
    @SubscribeEvent
    public static void onPlayerJoinWorld(EntityJoinWorldEvent event) {
        if (!event.getWorld().isClientSide() && event.getEntity() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getEntity();
            GlacierNetwork.sendTriShotRootSnapshot(player);
            GlacierNetwork.sendTriShotCpgsAppearanceSnapshot(player);
            GlacierNetwork.sendPortalGunCpgsAppearanceSnapshot(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
            GlacierNetwork.sendTriShotRootSnapshot(player);
            GlacierNetwork.sendTriShotCpgsAppearanceSnapshot(player);
            GlacierNetwork.sendPortalGunCpgsAppearanceSnapshot(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
            GlacierNetwork.sendTriShotRootSnapshot(player);
            GlacierNetwork.sendTriShotCpgsAppearanceSnapshot(player);
            GlacierNetwork.sendPortalGunCpgsAppearanceSnapshot(player);
        }
    }
}
