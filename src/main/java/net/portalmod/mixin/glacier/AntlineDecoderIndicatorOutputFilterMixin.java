package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** Antline logic decide indicator ownership through a concrete checkIndicators implementation. */
@Mixin(value = AntlineDecoderBlock.class, remap = false)
public abstract class AntlineDecoderIndicatorOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        AntlineDecoderBlock self = (AntlineDecoderBlock)(Object)this;
        return AntlineIndicatorOutputConfiguration.checkPositions(
                world, self.getIndicatorPositions(state, world, pos),
                AntlineIndicatorOutputConfiguration.Category.ANTLINE_LOGIC);
    }
}
