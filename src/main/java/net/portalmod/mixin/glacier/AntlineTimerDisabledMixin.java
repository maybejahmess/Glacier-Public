package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.AntlineTimerBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(value = AntlineTimerBlock.class, remap = false)
public abstract class AntlineTimerDisabledMixin {
    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledActive(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (TestElementDisableConfiguration.isDisabled(state)) cir.setReturnValue(false);
    }

    @Inject(method = "onAntlineActivation", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledActivation(boolean active, BlockState state, World world, BlockPos pos, CallbackInfo ci) {
        if (TestElementDisableConfiguration.isDisabled(state)) ci.cancel();
    }

    // AntlineTimerBlock#tick is a vanilla Block override and is re-obfuscated in production.
    @Inject(method = "count", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledCount(World world, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (TestElementDisableConfiguration.isDisabled(state)) ci.cancel();
    }
}
