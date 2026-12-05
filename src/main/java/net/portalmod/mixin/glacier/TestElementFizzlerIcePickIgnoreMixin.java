package net.portalmod.mixin.glacier;

import net.glacier.util.IcePickConfig;
import net.portalmod.common.entities.TestElementEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Disables PortalMod's normal fizzler scan for Cubes configured to ignore Fizzlers. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementFizzlerIcePickIgnoreMixin {
    @Inject(method = "shouldCheckForFizzlers()Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$skipNormalFizzlerScan(CallbackInfoReturnable<Boolean> cir) {
        if (IcePickConfig.ignoresFizzlers((TestElementEntity)(Object)this)) {
            cir.setReturnValue(false);
        }
    }
}
