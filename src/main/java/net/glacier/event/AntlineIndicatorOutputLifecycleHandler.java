package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.network.AntlineIndicatorOutputNetwork;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Prevents a removed indicator's per-position filter from being inherited by a new block. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AntlineIndicatorOutputLifecycleHandler {
    private AntlineIndicatorOutputLifecycleHandler() {}

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getWorld() instanceof ServerWorld)) return;
        BlockState placed = event.getPlacedBlock();
        if (!AntlineIndicatorOutputConfiguration.isIndicator(placed)) return;
        ServerWorld world = (ServerWorld)event.getWorld();
        AntlineIndicatorOutputConfiguration.reset(world, event.getPos());
        AntlineIndicatorOutputNetwork.broadcastSingle(world, event.getPos(),
                AntlineIndicatorOutputConfiguration.allMask());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getWorld() instanceof ServerWorld)) return;
        if (!AntlineIndicatorOutputConfiguration.isIndicator(event.getState())) return;
        ServerWorld world = (ServerWorld)event.getWorld();
        AntlineIndicatorOutputConfiguration.reset(world, event.getPos());
        AntlineIndicatorOutputNetwork.broadcastSingle(world, event.getPos(),
                AntlineIndicatorOutputConfiguration.allMask());
    }

}
