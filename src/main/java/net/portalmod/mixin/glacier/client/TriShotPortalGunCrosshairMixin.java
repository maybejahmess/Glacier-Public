package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.portalgun.TriShotPortalGunCrosshairRenderer;
import net.portalmod.common.sorted.portalgun.PortalGunCrosshairRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces PortalMod's two-end HUD only while the Tri-Shot Portal Gun is held. */
@Mixin(value = PortalGunCrosshairRenderer.class, remap = false)
public abstract class TriShotPortalGunCrosshairMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void glacier$renderTriShotCrosshair(MatrixStack matrixStack, CallbackInfo ci) {
        if (!TriShotPortalGunCrosshairRenderer.shouldReplacePortalModCrosshair()) {
            return;
        }

        TriShotPortalGunCrosshairRenderer.render(matrixStack);
        ci.cancel();
    }
}
