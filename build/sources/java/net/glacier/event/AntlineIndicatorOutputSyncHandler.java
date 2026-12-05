package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.network.AntlineIndicatorOutputNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sends the persistent per-dimension Indicator filters when a client enters a world/dimension. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AntlineIndicatorOutputSyncHandler {
    private AntlineIndicatorOutputSyncHandler() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            AntlineIndicatorOutputNetwork.sendFull((ServerPlayerEntity)event.getPlayer());
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            AntlineIndicatorOutputNetwork.sendFull((ServerPlayerEntity)event.getPlayer());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            AntlineIndicatorOutputNetwork.sendFull((ServerPlayerEntity)event.getPlayer());
        }
    }
}
