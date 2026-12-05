package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FaithPlateTileEntity.class, remap = false)
public abstract class FaithPlateDisabledMixin {
    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, remap = true)
    private void glacier$disabledPlate(CallbackInfo ci) {
        FaithPlateTileEntity self = (FaithPlateTileEntity)(Object)this;
        if (TestElementDisableConfiguration.isDisabled(self.getBlockState())) ci.cancel();
    }
}
