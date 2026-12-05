package net.portalmod.mixin.glacier.client;

import net.glacier.util.IcePickConfig;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.companion.CompanionCubeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional gray skin for PortalMod's base Companion Cube while Ice Pick Disabled. */
@Mixin(value = CompanionCubeRenderer.class, remap = false)
public abstract class CompanionCubeDisabledTextureMixin {
    private static final ResourceLocation GLACIER_DISABLED_COMPANION =
            new ResourceLocation("glacier", "textures/entity/cube/disabled/companion_cube.png");

    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledCompanionTexture(Cube cube, CallbackInfoReturnable<ResourceLocation> cir) {
        if (IcePickConfig.usesDisabledTexture(cube)) {
            cir.setReturnValue(GLACIER_DISABLED_COMPANION);
        }
    }
}
