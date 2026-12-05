package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.autoportal.AutoPortalBlock;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** Glacier filters ordinary indicator outputs; ApertureProps owns the virtual cable/Tardaline inputs in tick(). */
@Mixin(value = AutoPortalTileEntity.class, remap = false)
public abstract class AutoPortalIndicatorOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        AutoPortalTileEntity self = (AutoPortalTileEntity)(Object)this;
        return AntlineIndicatorOutputConfiguration.checkPositions(
                world, self.getIndicatorPositions(state, world, pos),
                AntlineIndicatorOutputConfiguration.Category.AUTO_PORTALS);
    }
}
