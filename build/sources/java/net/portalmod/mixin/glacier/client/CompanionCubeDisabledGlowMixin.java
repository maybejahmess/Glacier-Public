package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.util.IcePickConfig;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.companion.CompanionCubeGlowLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Disabled Companion Cube artwork is non-emissive. */
@Mixin(value = CompanionCubeGlowLayer.class, remap = false)
public abstract class CompanionCubeDisabledGlowMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void glacier$skipGlow(MatrixStack matrices, IRenderTypeBuffer buffers, int light, Cube cube,
                                  float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch,
                                  CallbackInfo ci) {
        if (IcePickConfig.usesDisabledTexture(cube) || net.glacier.client.SendificatorFadeClient.isFading(cube)) ci.cancel();
    }
}
