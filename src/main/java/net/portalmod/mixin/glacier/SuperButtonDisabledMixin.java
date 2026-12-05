package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SuperButtonBlock.class, remap = false)
public abstract class SuperButtonDisabledMixin {
    @Inject(method = "checkPressed", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledCannotPress(BlockState state, World world, BlockPos pos, CallbackInfo ci) {
        if (TestElementDisableConfiguration.isDisabled(state)) ci.cancel();
    }

    @Inject(method = "isAntlineActive", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledCannotPower(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (TestElementDisableConfiguration.isDisabled(state)) cir.setReturnValue(false);
    }
}
