package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;

public class WaterCubeModel extends EntityModel<WaterCube> {
    private final ModelRenderer cube;

    public WaterCubeModel() {
        this.texWidth = 64;
        this.texHeight = 64;

        this.cube = new ModelRenderer(this);
        this.cube.setPos(0.0F, 24.0F, 0.0F);
        this.cube.texOffs(0, 26).addBox(-6.0F, -12.5F, -6.0F, 12.0F, 12.0F, 12.0F, 0.0F, false);
        this.cube.texOffs(0, 0).addBox(-6.5F, -13.0F, -6.5F, 13.0F, 13.0F, 13.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(WaterCube entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.cube.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
