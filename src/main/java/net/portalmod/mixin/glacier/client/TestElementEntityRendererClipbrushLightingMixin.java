package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.entities.TestElementEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * PortalMod's TestElementEntityRenderer intentionally discards the packed-light value supplied
 * by EntityRendererManager and recalculates it directly from World#getBrightness before drawing.
 * That bypasses Glacier's normal EntityRenderer / EntityRendererManager Clipbrush-light hooks,
 * leaving cubes and other PortalMod test elements dark inside a virtual-light Clipbrush volume.
 *
 * Patch the renderer at the exact point where it rebuilds the packed light.  This preserves
 * PortalMod's normal local-light calculation, then overlays only the active Clipbrush visual
 * block-light value before PortalMod applies its normal fizzle-light effect.
 */
@Mixin(value = TestElementEntityRenderer.class, remap = false)
public abstract class TestElementEntityRendererClipbrushLightingMixin {
    @Redirect(
            method = "render(Lnet/portalmod/common/entities/TestElementEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I",
                    remap = true
            ),
            require = 1,
            remap = false
    )
    private int glacier$applyClipbrushLightToTestElement(int blockLight, int skyLight,
                                                          TestElementEntity entity,
                                                          float entityYaw,
                                                          float partialTicks,
                                                          MatrixStack matrixStack,
                                                          IRenderTypeBuffer renderBuffer,
                                                          int incomingPackedLight) {
        int packed = LightTexture.pack(blockLight, skyLight);
        if (entity == null || entity.level == null) return packed;

        int override = ClipbrushZoneManager.visualLightOverride(
                entity.level,
                entity.getBoundingBox().getCenter()
        );
        if (override == ClipbrushZoneManager.NO_VISUAL_LIGHT_OVERRIDE) return packed;
        if (override == ClipbrushZoneManager.DARK_VISUAL_LIGHT) return LightTexture.pack(0, 0);

        return LightTexture.pack(Math.max(blockLight, override), skyLight);
    }
}
