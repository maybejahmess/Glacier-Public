package net.portalmod.mixin.glacier;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forces PortalMod's vanilla Trigger block states to emit no block light. */
@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class TriggerNoLightMixin {
    @Shadow
    public abstract Block getBlock();

    @Inject(method = "getLightEmission", at = @At("HEAD"), cancellable = true)
    private void glacier$disableTriggerLight(CallbackInfoReturnable<Integer> cir) {
        if (this.getBlock() instanceof TriggerBlock) {
            cir.setReturnValue(0);
        }
    }
}
