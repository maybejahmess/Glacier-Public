package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Applies the standard cube-model narrow phase to players on both logical sides. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModelCubePlayerCollisionHandler {
    private ModelCubePlayerCollisionHandler() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ModelCubeCollisionResolver.resolvePlayer(event.player);
    }
}
