package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the primary piece of every managed block an exact placement-time WATERLOGGED value. */
@Mixin(BlockItem.class)
public abstract class ManagedBlockItemWaterloggingMixin {
    @Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
    private void glacier$setExactPlacementWater(BlockItemUseContext context,
                                                 CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        if (state == null
                || !ManagedWaterlogging.isManaged(state.getBlock())
                || !state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            return;
        }

        boolean waterHere = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        cir.setReturnValue(state.setValue(BlockStateProperties.WATERLOGGED, waterHere));
    }
}
