package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.AntlineDecoderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AntlineDecoderBlock.class, remap = false)
public abstract class AntlineDecoderDisabledMixin {
    @Inject(method = "getSignal(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I", at = @At("HEAD"), cancellable = true, remap = true)
    private void glacier$disabledSignal(BlockState state, IBlockReader world, BlockPos pos, Direction direction,
                                        CallbackInfoReturnable<Integer> cir) {
        if (TestElementDisableConfiguration.isDisabled(state)) cir.setReturnValue(0);
    }

    @Inject(method = "getDirectSignal(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I", at = @At("HEAD"), cancellable = true, remap = true)
    private void glacier$disabledDirectSignal(BlockState state, IBlockReader world, BlockPos pos, Direction direction,
                                              CallbackInfoReturnable<Integer> cir) {
        if (TestElementDisableConfiguration.isDisabled(state)) cir.setReturnValue(0);
    }

    @Inject(method = "onAntlineActivation", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledActivation(boolean active, BlockState state, World world, BlockPos pos, CallbackInfo ci) {
        if (TestElementDisableConfiguration.isDisabled(state)) ci.cancel();
    }
}
