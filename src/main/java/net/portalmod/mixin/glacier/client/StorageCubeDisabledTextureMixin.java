package net.portalmod.mixin.glacier.client;

import net.glacier.util.IcePickConfig;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.storage.StorageCubeRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional gray skin for PortalMod's base Storage Cube while Ice Pick Disabled. */
@Mixin(value = StorageCubeRenderer.class, remap = false)
public abstract class StorageCubeDisabledTextureMixin {
    private static final ResourceLocation GLACIER_DISABLED_STORAGE =
            new ResourceLocation("glacier", "textures/entity/cube/disabled/storage_cube.png");

    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledStorageTexture(Cube cube, CallbackInfoReturnable<ResourceLocation> cir) {
        if (IcePickConfig.usesDisabledTexture(cube)) {
            cir.setReturnValue(GLACIER_DISABLED_STORAGE);
        }
    }
}
