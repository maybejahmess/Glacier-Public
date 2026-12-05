package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** Cube Droppers decide indicator ownership through a concrete checkIndicators implementation. */
@Mixin(value = CubeDropperTileEntity.class, remap = false)
public abstract class CubeDropperIndicatorOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        return AntlineIndicatorOutputConfiguration.checkPositions(
                world, self.getIndicatorPositions(state, world, pos),
                AntlineIndicatorOutputConfiguration.Category.CUBE_DROPPERS);
    }
}
