package net.glacier.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Shared waterlogging rules for the supported PortalMod surface devices. */
public final class ManagedWaterlogging {
    private ManagedWaterlogging() {
    }

    public static boolean isManaged(Block block) {
        if (block == null) return false;

        Class<?> type = block.getClass();
        while (type != null) {
            String name = type.getName();

            if (name.equals("net.portalmod.common.sorted.antline.AntlineBlock")
                    || name.equals("net.portalmod.common.sorted.antline.indicator.AntlineDevice")
                    || name.equals("net.portalmod.common.sorted.button.SuperButtonBlock")
                    || name.equals("net.portalmod.common.sorted.button.StandingButtonBlock")
                    || name.equals("net.glacier.common.sorted.laser.LaserEmitterBlock")
                    || name.equals("net.glacier.common.sorted.laser.LaserCatcherBlock")
                    || name.equals("net.glacier.common.sorted.laser.LaserRelayBlock")) {
                return true;
            }

            type = type.getSuperclass();
        }

        return false;
    }

    public static boolean isWaterlogged(BlockState state) {
        return state != null
                && state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    public static void scheduleWater(World world, BlockPos pos) {
        world.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
    }
}
