package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.antline.indicator.AntlineEncoderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AntlineEncoderBlock.class, remap = false)
public abstract class AntlineEncoderDisabledMixin {
    @Inject(method = "isAntlineActive", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledPower(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (TestElementDisableConfiguration.isDisabled(state)) cir.setReturnValue(false);
    }
}
