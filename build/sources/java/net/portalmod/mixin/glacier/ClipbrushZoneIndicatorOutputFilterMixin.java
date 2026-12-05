package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.AperturePropsPowerCompatibility;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** Clipbrush Zones decide indicator ownership through a concrete checkIndicators implementation. */
@Mixin(value = ClipbrushZoneTileEntity.class, remap = false)
public abstract class ClipbrushZoneIndicatorOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        ClipbrushZoneTileEntity self = (ClipbrushZoneTileEntity)(Object)this;
        java.util.List<BlockPos> positions = self.getIndicatorPositions(state, world, pos);
        IndicatorInfo nativeInfo = AntlineIndicatorOutputConfiguration.checkPositions(
                world, positions,
                AntlineIndicatorOutputConfiguration.Category.CLIPBRUSH_ZONES);
        return AperturePropsPowerCompatibility.fold(nativeInfo, world, positions, state, pos);
    }
}
