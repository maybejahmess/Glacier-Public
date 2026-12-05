package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;

import java.util.function.Function;

/** Translucent glass-only render pass for Glass Cube. */
public class GlassCubeGlassLayer<T extends Cube> extends LayerRenderer<T, CubeModel<T>> {
    private final Function<T, ResourceLocation> textureResolver;

    public GlassCubeGlassLayer(IEntityRenderer<T, CubeModel<T>> renderer, ResourceLocation texture) {
        this(renderer, cube -> texture);
    }

    public GlassCubeGlassLayer(IEntityRenderer<T, CubeModel<T>> renderer, Function<T, ResourceLocation> textureResolver) {
        super(renderer);
        this.textureResolver = textureResolver;
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, T cube, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation resolvedTexture = this.textureResolver.apply(cube);
        RenderType renderType = GlacierCubeRenderTypes.itemEntityTranslucentCullNoDepth(resolvedTexture);
        IVertexBuilder builder = renderTypeBuffer.getBuffer(renderType);
        this.getParentModel().renderToBuffer(matrixStack, builder, packedLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F * CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks));
    }
}
