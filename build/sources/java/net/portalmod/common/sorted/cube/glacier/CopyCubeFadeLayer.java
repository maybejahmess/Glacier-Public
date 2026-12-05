package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;

public class CopyCubeFadeLayer extends LayerRenderer<Cube, CubeModel<Cube>> {
    public CopyCubeFadeLayer(IEntityRenderer<Cube, CubeModel<Cube>> renderer) {
        super(renderer);
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, Cube cube,
                       float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(cube instanceof CopyCubeBase)) {
            return;
        }

        CopyCubeBase copyCube = (CopyCubeBase) cube;
        if (!copyCube.isCopyTextureTransitioning()) {
            return;
        }

        float alpha = copyCube.getCopyTextureBlend(partialTicks);
        if (alpha <= 0.0F) {
            return;
        }

        IVertexBuilder builder = renderTypeBuffer.getBuffer(RenderType.entityTranslucent(copyCube.getRenderTexture()));
        this.getParentModel().renderToBuffer(matrixStack, builder, packedLight, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, alpha);
    }
}
