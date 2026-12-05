package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes managed WATERLOGGED states expose a source-water FluidState. */
@Mixin(AbstractBlock.class)
public abstract class ManagedWaterloggedFluidMixin {
    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void glacier$getManagedWaterFluid(BlockState state, CallbackInfoReturnable<FluidState> cir) {
        Object rawSelf = this;
        if (!(rawSelf instanceof Block)) return;

        Block self = (Block)rawSelf;
        if (ManagedWaterlogging.isManaged(self)
                && state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED)) {
            cir.setReturnValue(Fluids.WATER.getSource(false));
        }
    }

    /** Vanilla waterloggable blocks reschedule their contained water whenever a neighbor shape changes. */
    @Inject(method = "updateShape", at = @At("RETURN"), cancellable = true)
    private void glacier$updateManagedWater(BlockState state, Direction direction, BlockState neighborState,
                                             IWorld world, BlockPos pos, BlockPos neighborPos,
                                             CallbackInfoReturnable<BlockState> cir) {
        Object rawSelf = this;
        if (!(rawSelf instanceof Block)) return;

        Block self = (Block)rawSelf;
        if (!ManagedWaterlogging.isManaged(self)
                || !state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            return;
        }

        BlockState result = cir.getReturnValue();
        if (result != null
                && result.getBlock() == state.getBlock()
                && result.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED)
                && !result.getValue(BlockStateProperties.WATERLOGGED)) {
            // A PortalMod updateShape result must not silently drop the fluid just because that old implementation did not know the property.
            result = result.setValue(BlockStateProperties.WATERLOGGED, true);
            cir.setReturnValue(result);
        }

        if (result != null
                && result.hasProperty(BlockStateProperties.WATERLOGGED)
                && result.getValue(BlockStateProperties.WATERLOGGED)) {
            world.getLiquidTicks().scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        }
    }

}
