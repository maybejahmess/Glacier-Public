package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.blocks.MultiBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Map;

/** Places every managed PortalMod multiblock piece with the water state of the exact cell it occupies. */
@Mixin(value = MultiBlock.class, remap = false)
public abstract class MultiBlockWaterloggingPlacementMixin {
    @Inject(
            method = {
                    "setPlacedBy(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V",
                    "func_180633_a(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;)V"
            },
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private void glacier$placeEachPartWithItsOwnWater(World world, BlockPos pos, BlockState state,
                                                       @Nullable LivingEntity placer, ItemStack stack,
                                                       CallbackInfo ci) {
        Block selfBlock = (Block)(Object)this;
        if (!ManagedWaterlogging.isManaged(selfBlock)
                || !state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            return;
        }

        MultiBlock self = (MultiBlock)(Object)this;

        // Preserve PortalMod's client-side desync guard for multiblocks whose secondary locations depend on the player's look direction.
        if (world.isClientSide && self.lookDirectionInfluencesLocation()) {
            ci.cancel();
            return;
        }

        for (Map.Entry<BlockPos, BlockState> entry : self.getOtherParts(state, pos).entrySet()) {
            BlockPos partPos = entry.getKey();
            BlockState partState = entry.getValue();
            if (partState.hasProperty(BlockStateProperties.WATERLOGGED)) {
                boolean waterHere = world.getFluidState(partPos).getType() == Fluids.WATER;
                partState = partState.setValue(BlockStateProperties.WATERLOGGED, waterHere);
            }
            world.setBlockAndUpdate(partPos, partState);
        }

        // Reproduced the stock MultiBlock#setPlacedBy behavior above with per-cell water state.
        ci.cancel();
    }
}
