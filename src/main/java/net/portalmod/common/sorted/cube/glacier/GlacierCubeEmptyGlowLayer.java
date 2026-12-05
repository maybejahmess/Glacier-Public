package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;

public class GlacierCubeEmptyGlowLayer<T extends Cube> extends LayerRenderer<T, CubeModel<T>> {
    private final ResourceLocation glowTexture;
    private final ResourceLocation activeGlowTexture;
    private final String cubeId;

    public GlacierCubeEmptyGlowLayer(IEntityRenderer<T, CubeModel<T>> renderer, String cubeId) {
        super(renderer);
        this.cubeId = cubeId;
        if (isGlassFamilyGlowId(cubeId)) {
            /* The blue ring/glow is part of the Glass Cube render style and must apply to the whole glass cube family: normal, reflective. */
            this.glowTexture = new ResourceLocation("glacier", "textures/entity/cube/glass_cube_glow.png");
            this.activeGlowTexture = new ResourceLocation("glacier", "textures/entity/cube/glass_cube_active_glow.png");
        } else {
            this.glowTexture = new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_glow.png");
            this.activeGlowTexture = new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_active_glow.png");
        }
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, T cube, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean active = cube.isActive();
        ResourceLocation texture = active ? activeGlowTexture : glowTexture;
        RenderType renderType;
        ResourceLocation resolvedTexture = texture;
        if (isGlassCubeGlow()) {
            /* Glass Cube accent faces must be visible from both sides. */
            renderType = RenderType.entityCutoutNoCull(resolvedTexture);
        } else if (isWireMeshCubeGlow()) {
            /* Wire Mesh uses real model holes and looked correct with no-cull, so preserve the emissive no-cull path only for this cube. */
            renderType = RenderType.entityCutoutNoCull(resolvedTexture);
        } else {
            renderType = active
                    ? RenderType.entityTranslucent(resolvedTexture)
                    : RenderType.entityCutout(resolvedTexture);
        }

        float sendificatorAlpha = CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks);
        if (sendificatorAlpha < 0.999F) {
            renderType = RenderType.entityTranslucent(resolvedTexture);
        }
        IVertexBuilder builder = renderTypeBuffer.getBuffer(renderType);
        float alpha = (active && isSpaceCubeGlow() ? 0.65F : 1.0F) * sendificatorAlpha;
        int effectiveLight = (isGlassCubeGlow() || isWireMeshCubeGlow())
                ? LightTexture.pack(15, 15)
                : LightTexture.pack(
                        Math.max(LightTexture.block(packedLight), 9),
                        Math.max(LightTexture.sky(packedLight), 9)
                );
        this.getParentModel().renderToBuffer(matrixStack, builder, effectiveLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
    }

    private boolean isGlassCubeGlow() {
        return isGlassFamilyGlowId(this.cubeId);
    }

    private static boolean isGlassFamilyGlowId(String cubeId) {
        return "glass_cube".equals(cubeId)
                || "reflective_glass_cube".equals(cubeId)
                || cubeId.endsWith("_stained_glass_cube");
    }

    private boolean isWireMeshCubeGlow() {
        return "wire_mesh_cube".equals(this.cubeId) || "dirty_wire_mesh_cube".equals(this.cubeId);
    }

    private boolean isSpaceCubeGlow() {
        return "space_cube".equals(this.cubeId)
                || "dirty_space_cube".equals(this.cubeId)
                || "old_aperture_space_cube".equals(this.cubeId);
    }
}
