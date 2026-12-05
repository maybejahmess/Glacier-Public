package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.AperturePropsPowerCompatibility;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.glacier.common.sorted.battery.BatteryChargerTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** Battery Chargers decide indicator ownership through a concrete checkIndicators implementation. */
@Mixin(value = BatteryChargerTileEntity.class, remap = false)
public abstract class BatteryChargerIndicatorOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        BatteryChargerTileEntity self = (BatteryChargerTileEntity)(Object)this;
        java.util.List<BlockPos> positions = self.getIndicatorPositions(state, world, pos);
        IndicatorInfo nativeInfo = AntlineIndicatorOutputConfiguration.checkPositions(
                world, positions,
                AntlineIndicatorOutputConfiguration.Category.BATTERY_CHARGERS);
        return AperturePropsPowerCompatibility.fold(nativeInfo, world, positions, state, pos);
    }
}
