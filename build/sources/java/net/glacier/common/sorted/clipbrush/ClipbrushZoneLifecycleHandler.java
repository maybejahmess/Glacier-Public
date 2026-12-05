package net.glacier.common.sorted.clipbrush;

import net.glacier.Glacier;
import net.glacier.item.HammerItem;
import net.glacier.item.IcePickItem;
import net.glacier.network.ClipbrushNetwork;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.event.FastFieldEntityTickHandler;
import net.glacier.event.FastFieldPlayerTickHandler;
import net.glacier.event.ClipbrushPlayerZoneEffectHandler;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Clears Clipbrush runtime state when a world is detached. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClipbrushZoneLifecycleHandler {
    private ClipbrushZoneLifecycleHandler() {
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() == null || event.getPlayer().level.isClientSide) return;
        java.util.UUID id = event.getPlayer().getUUID();
        ClipbrushNetwork.clearPlayerSession(id);
        HammerItem.clearPlayerSession(id);
        IcePickItem.clearPlayerSession(id);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() instanceof World) {
            World world = (World) event.getWorld();
            ClipbrushZoneManager.clearWorld(world);
            FastFieldEntityTickHandler.clearWorld(world);
            FastFieldPlayerTickHandler.clearWorld(world);
            ClipbrushPlayerZoneEffectHandler.clearWorld(world);
            OrbitRiderSupportTracker.clearWorld(world);
        }
    }
}
