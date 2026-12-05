package net.portalmod.mixin.glacier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetFieldBlock;
import net.portalmod.common.sorted.fizzler.FizzlerEmitterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rejects a Copy Cube Reset field/emitter when a normal PortalMod fizzler asks whether it may connect. */
@Mixin(FizzlerEmitterBlock.class)
public abstract class CopyCubeResetEmitterIsolationMixin {
    @Inject(method = "isValidConnection(Lnet/minecraft/block/BlockState;Lnet/minecraft/block/BlockState;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$isolateCopyCubeResetEmitterFamily(BlockState state, BlockState neighbor,
                                                            CallbackInfoReturnable<Boolean> cir) {
        if (isCopyCubeResetFamily(state.getBlock()) != isCopyCubeResetFamily(neighbor.getBlock())) {
            cir.setReturnValue(false);
        }
    }

    private static boolean isCopyCubeResetFamily(Block block) {
        return block instanceof CopyCubeResetEmitterBlock || block instanceof CopyCubeResetFieldBlock;
    }
}
