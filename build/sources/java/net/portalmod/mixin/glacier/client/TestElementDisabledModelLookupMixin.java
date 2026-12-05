package net.portalmod.mixin.glacier.client;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.BlockModelShapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Resolve disabled PortalMod states through their normal baked-model variant. */
@Mixin(BlockModelShapes.class)
public abstract class TestElementDisabledModelLookupMixin {
    @ModifyVariable(
            method = "getBlockModel(Lnet/minecraft/block/BlockState;)Lnet/minecraft/client/renderer/model/IBakedModel;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private BlockState glacier$lookupNormalModelForDisabledState(BlockState state) {
        if (state == null) return null;
        if (state.hasProperty(TestElementDisableConfiguration.DISABLED)) {
            state = state.setValue(TestElementDisableConfiguration.DISABLED, false);
        }
        if (state.hasProperty(TestElementDisableConfiguration.VISUALLY_DISABLED)) {
            state = state.setValue(TestElementDisableConfiguration.VISUALLY_DISABLED, false);
        }
        return state;
    }
}
