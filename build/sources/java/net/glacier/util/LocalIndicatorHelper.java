package net.glacier.util;

import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/** Local PortalMod-style indicator helper. */
public final class LocalIndicatorHelper {
    private LocalIndicatorHelper() {}

    public static IndicatorInfo checkLocalEmitterPair(World world,
                                                      BlockPos mainEmitterPos,
                                                      BlockState mainEmitterState,
                                                      Direction facing,
                                                      int distance,
                                                      IndicatorActivated activator) {
        if (world == null || mainEmitterPos == null || mainEmitterState == null || activator == null || distance <= 0) {
            return new IndicatorInfo(0, 0);
        }

        Set<BlockPos> indicatorPositions = new LinkedHashSet<>();

        try {
            indicatorPositions.addAll(activator.getIndicatorPositions(mainEmitterState, world, mainEmitterPos));

            BlockPos oppositeEmitterPos = mainEmitterPos.relative(facing, distance);
            BlockState oppositeState = world.getBlockState(oppositeEmitterPos);
            if (isSameBlockClass(mainEmitterState, oppositeState)) {
                indicatorPositions.addAll(activator.getIndicatorPositions(oppositeState, world, oppositeEmitterPos));
            }
        } catch (ClassCastException ignored) {
            // Ignore incompatible foreign states safely.
        }

        ArrayList<BlockPos> positions = new ArrayList<>(indicatorPositions);
        IndicatorInfo info = AntlineIndicatorOutputConfiguration.checkPositions(world, positions, activator);
        info = AperturePropsPowerCompatibility.fold(info, world, positions, mainEmitterState, mainEmitterPos);
        if (distance > 0) {
            BlockPos otherPos = mainEmitterPos.relative(facing, distance);
            BlockState otherState = world.getBlockState(otherPos);
            if (isSameBlockClass(mainEmitterState, otherState)) {
                info = AperturePropsPowerCompatibility.foldCable(info, world, otherState, otherPos);
            }
        }
        return info;
    }

    private static boolean isSameBlockClass(BlockState expected, BlockState actual) {
        return expected != null
                && actual != null
                && expected.getBlock() != null
                && actual.getBlock() != null
                && expected.getBlock().getClass() == actual.getBlock().getClass();
    }
}
