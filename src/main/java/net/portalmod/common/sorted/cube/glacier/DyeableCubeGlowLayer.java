package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.util.DyedFizzlerUtil;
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

public class DyeableCubeGlowLayer<T extends Cube> extends LayerRenderer<T, CubeModel<T>> {
    public DyeableCubeGlowLayer(IEntityRenderer<T, CubeModel<T>> renderer) {
        super(renderer);
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, T cube,
                       float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        renderTypeBuffer = renderTypeBuffer;
        DyeColor color = DyedFizzlerUtil.getColorForCubeEntityType(cube.getType());
        ResourceLocation texture = DyeableCubeDynamicGlowTextures.getGlow(color, cube.isActive());
        float sendificatorAlpha = CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks);
        IVertexBuilder builder = renderTypeBuffer.getBuffer(sendificatorAlpha < 0.999F
                ? RenderType.entityTranslucent(texture)
                : RenderType.entityCutout(texture));

        this.getParentModel().renderToBuffer(matrixStack, builder, LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 9),
                Math.max(LightTexture.sky(packedLight), 9)
        ), OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, sendificatorAlpha);
    }
}
