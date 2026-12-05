package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;

/** Alpha-aware normal cube model for Copy Cube rendering. */
public class CopyCubeModel extends EntityModel<CopyCubeBase> {
    private final ModelRenderer cube;

    public CopyCubeModel() {
        texWidth = 64;
        texHeight = 64;

        cube = new ModelRenderer(this);
        cube.setPos(0.0F, 24.0F, 0.0F);
        cube.texOffs(0, 26).addBox(-6.0F, -12.5F, -6.0F, 12.0F, 12.0F, 12.0F, 0.0F, false);
        cube.texOffs(0, 0).addBox(-6.5F, -13.0F, -6.5F, 13.0F, 13.0F, 13.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(CopyCubeBase entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        cube.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
