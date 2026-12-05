package net.portalmod.mixin.glacier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetFieldBlock;
import net.portalmod.common.sorted.fizzler.FizzlerFieldBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Field-side counterpart to CopyCubeResetEmitterIsolationMixin. */
@Mixin(FizzlerFieldBlock.class)
public abstract class CopyCubeResetFieldIsolationMixin {
    @Inject(method = "isValidConnection(Lnet/minecraft/block/BlockState;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/Direction;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$isolateCopyCubeResetFieldFamily(BlockState state, BlockState neighbor,
                                                          Direction direction,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (isCopyCubeResetFamily(state.getBlock()) != isCopyCubeResetFamily(neighbor.getBlock())) {
            cir.setReturnValue(false);
        }
    }

    private static boolean isCopyCubeResetFamily(Block block) {
        return block instanceof CopyCubeResetEmitterBlock || block instanceof CopyCubeResetFieldBlock;
    }
}
