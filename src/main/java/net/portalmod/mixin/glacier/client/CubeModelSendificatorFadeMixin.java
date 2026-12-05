package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.client.SendificatorFadeClient;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes PortalMod's base CubeModel honor the Sendificator's temporary render alpha. */
@Mixin(value = CubeModel.class, remap = false)
public abstract class CubeModelSendificatorFadeMixin {
    @Shadow @Final private ModelRenderer cube;
    @Unique private Cube glacier$sendificatorCube;
    @Unique private float glacier$sendificatorPartialTicks;

    @Inject(
            method = {
                    "setupAnim(Lnet/portalmod/common/sorted/cube/Cube;FFFFF)V",
                    "func_225597_a_(Lnet/portalmod/common/sorted/cube/Cube;FFFFF)V"
            },
            at = @At("HEAD"),
            require = 0,
            remap = false
    )
    private void glacier$captureCube(Cube entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                     float netHeadYaw, float headPitch, CallbackInfo ci) {
        this.glacier$sendificatorCube = entity;
        this.glacier$sendificatorPartialTicks = entity == null ? 0.0F : Math.max(0.0F, Math.min(1.0F, ageInTicks - entity.tickCount));
    }

    @Inject(
            method = {
                    "renderToBuffer(Lcom/mojang/blaze3d/matrix/MatrixStack;Lcom/mojang/blaze3d/vertex/IVertexBuilder;IIFFFF)V",
                    "func_225598_a_(Lcom/mojang/blaze3d/matrix/MatrixStack;Lcom/mojang/blaze3d/vertex/IVertexBuilder;IIFFFF)V"
            },
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void glacier$renderFade(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                                    float red, float green, float blue, float alpha, CallbackInfo ci) {
        Cube entity = this.glacier$sendificatorCube;
        if (entity == null || !SendificatorFadeClient.isFading(entity)) return;
        float fadeAlpha = SendificatorFadeClient.getAlpha(entity, this.glacier$sendificatorPartialTicks);
        this.cube.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha * fadeAlpha);
        ci.cancel();
    }
}
