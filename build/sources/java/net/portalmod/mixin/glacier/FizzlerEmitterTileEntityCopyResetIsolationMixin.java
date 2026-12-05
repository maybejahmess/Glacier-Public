package net.portalmod.mixin.glacier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetFieldBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tile-entity-side isolation for the Copy Cube Reset fizzler family. */
@Mixin(FizzlerEmitterTileEntity.class)
public abstract class FizzlerEmitterTileEntityCopyResetIsolationMixin {
    @Inject(
            method = "isOtherSide(Lnet/minecraft/block/BlockState;Lnet/minecraft/util/Direction;Z)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void glacier$rejectCopyResetAsNormalOpposite(BlockState state, Direction direction,
                                                          boolean upper,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (isCopyCubeResetFamily(state.getBlock())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "isBlockingField(Lnet/minecraft/block/BlockState;Lnet/minecraft/util/Direction;Z)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void glacier$treatCopyResetAsNormalBoundary(BlockState state, Direction direction,
                                                          boolean upper,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (isCopyCubeResetFamily(state.getBlock())) {
            cir.setReturnValue(true);
        }
    }

    private static boolean isCopyCubeResetFamily(Block block) {
        return block instanceof CopyCubeResetEmitterBlock
                || block instanceof CopyCubeResetFieldBlock;
    }
}
