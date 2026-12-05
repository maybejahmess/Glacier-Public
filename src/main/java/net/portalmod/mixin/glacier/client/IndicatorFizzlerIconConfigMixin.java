package net.portalmod.mixin.glacier.client;

import net.glacier.GlacierConfig;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.BlockModelShapes;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;
import net.portalmod.common.sorted.secondaryinputindicator.DualInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.SecondaryInputIndicatorBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Client-only visual substitution for the configurable indicator mode icon. */
@Mixin(BlockModelShapes.class)
public abstract class IndicatorFizzlerIconConfigMixin {
    @ModifyVariable(
            method = "getBlockModel(Lnet/minecraft/block/BlockState;)Lnet/minecraft/client/renderer/model/IBakedModel;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private BlockState glacier$hideFizzlerModeIcon(BlockState state) {
        if (state == null
                || !GlacierConfig.HIDE_FIZZLER_MODE_ICONS_ON_INDICATORS.get()) {
            return state;
        }

        // MODE is shared by several unrelated PortalMod blocks (including the actual
        // Combination Fizzler emitter). Restrict the substitution to indicator blocks;
        // otherwise hiding the little indicator icon also rewrites combination-emitter
        // model states to NONE and destroys their textures.
        if (state.getBlock() instanceof DualInputIndicatorBlock
                && state.hasProperty(DualInputIndicatorBlock.MODE)) {
            return state.setValue(DualInputIndicatorBlock.MODE, CombinationFizzlerMode.NONE);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock
                && state.hasProperty(SecondaryInputIndicatorBlock.MODE)) {
            return state.setValue(SecondaryInputIndicatorBlock.MODE, CombinationFizzlerMode.NONE);
        }
        return state;
    }
}
