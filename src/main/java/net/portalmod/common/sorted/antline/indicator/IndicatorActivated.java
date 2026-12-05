package net.portalmod.common.sorted.antline.indicator;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/** PortalMod-compatible IndicatorActivated interface. */
public interface IndicatorActivated {
    List<BlockPos> getIndicatorPositions(BlockState blockState, World world, BlockPos pos);

    default IndicatorInfo checkIndicators(BlockState blockState, World world, BlockPos pos) {
        return checkPositions(world, this.getIndicatorPositions(blockState, world, pos));
    }

    static IndicatorInfo checkPositions(World world, List<BlockPos> positions) {
        int totalIndicators = 0;
        int activeIndicators = 0;
        for (BlockPos indicatorPos : positions) {
            BlockState currentState = world.getBlockState(indicatorPos);
            Block block = currentState.getBlock();
            if (block instanceof TestElementActivator) {
                totalIndicators++;
                if (((TestElementActivator) block).isActive(currentState)) {
                    activeIndicators++;
                }
            }
        }
        return new IndicatorInfo(totalIndicators, activeIndicators);
    }
}
