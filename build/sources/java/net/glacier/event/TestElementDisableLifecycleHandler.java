package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keeps saved disable ownership in sync when supported test elements are placed or removed. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TestElementDisableLifecycleHandler {
    private TestElementDisableLifecycleHandler() { }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event == null || !(event.getWorld() instanceof ServerWorld)) return;
        if (!TestElementDisableConfiguration.supports(event.getPlacedBlock())) return;
        TestElementDisableConfiguration.onPlaced((ServerWorld)event.getWorld(), event.getPos());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event == null || !(event.getWorld() instanceof ServerWorld)) return;
        BlockState state = event.getState();
        if (!TestElementDisableConfiguration.supports(state)) return;
        TestElementDisableConfiguration.onRemoved((ServerWorld)event.getWorld(), event.getPos(), state);
    }
}
