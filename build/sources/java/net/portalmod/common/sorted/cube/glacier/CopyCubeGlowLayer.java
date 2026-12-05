package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.item.DyeColor;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;

public class CopyCubeGlowLayer extends LayerRenderer<Cube, CubeModel<Cube>> {
    public CopyCubeGlowLayer(IEntityRenderer<Cube, CubeModel<Cube>> renderer) {
        super(renderer);
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, Cube cube,
                       float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        renderTypeBuffer = renderTypeBuffer;
        if (!(cube instanceof CopyCubeBase)) {
            return;
        }

        CopyCubeBase copyCube = (CopyCubeBase) cube;
        int glowLight = LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 9),
                Math.max(LightTexture.sky(packedLight), 9)
        );

        if (copyCube.isCopyTextureTransitioning()) {
            float alpha = copyCube.getCopyTextureBlend(partialTicks);
            renderGlowState(matrixStack, renderTypeBuffer, glowLight,
                    copyCube.getTransitionBaseGlowTexture(copyCube.isActive()),
                    copyCube.getTransitionBaseDyedCubeColor(), copyCube.isActive(), 1.0F - alpha);
            renderGlowState(matrixStack, renderTypeBuffer, glowLight,
                    copyCube.getRenderGlowTexture(copyCube.isActive()),
                    copyCube.getCopiedDyedCubeColor(), copyCube.isActive(), alpha);
            return;
        }

        renderGlowState(matrixStack, renderTypeBuffer, glowLight,
                copyCube.getRenderGlowTexture(copyCube.isActive()),
                copyCube.getCopiedDyedCubeColor(), copyCube.isActive(), 1.0F);
    }

    private void renderGlowState(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight,
                                 ResourceLocation staticGlowTexture, DyeColor dyedGlowColor, boolean active, float alpha) {
        if (alpha <= 0.0F) {
            return;
        }

        ResourceLocation texture = staticGlowTexture;
        if (dyedGlowColor != null) {
            texture = DyeableCubeDynamicGlowTextures.getGlow(dyedGlowColor, active);
        }

        if (texture == null) {
            return;
        }

        IVertexBuilder builder = renderTypeBuffer.getBuffer(RenderType.entityTranslucent(texture));
        this.getParentModel().renderToBuffer(matrixStack, builder, packedLight, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, alpha);
    }
}
