package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Custom bunny cube model exported from Blockbench and adapted for Glacier. */
public class BunnyCubeModel extends EntityModel<Entity> {
    private final ModelRenderer cube;
    private final ModelRenderer snout;
    private final ModelRenderer ears;
    private final ModelRenderer cube_r1;
    private final ModelRenderer cube_r2;

    public BunnyCubeModel() {
        texWidth = 64;
        texHeight = 64;

        cube = new ModelRenderer(this);
        cube.setPos(0.0F, 24.0F, 0.0F);
        cube.texOffs(0, 26).addBox(-6.0F, -12.5F, -6.0F, 12.0F, 12.0F, 12.0F, 0.0F, false);
        cube.texOffs(0, 0).addBox(-6.5F, -13.0F, -6.5F, 13.0F, 13.0F, 13.0F, 0.0F, false);

        snout = new ModelRenderer(this);
        snout.setPos(0.0F, -6.5F, 6.0F);
        cube.addChild(snout);
        snout.texOffs(36, 50).addBox(-1.5F, 0.5F, -0.5F, 3.0F, 2.0F, 1.0F, 0.0F, false);
        snout.texOffs(12, 50).addBox(-5.5F, -2.5F, -0.7F, 11.0F, 6.0F, 1.0F, 0.0F, false);

        ears = new ModelRenderer(this);
        ears.setPos(0.0F, -12.0F, 1.0F);
        cube.addChild(ears);

        cube_r1 = new ModelRenderer(this);
        cube_r1.setPos(-3.0F, 0.0F, -0.5F);
        ears.addChild(cube_r1);
        setRotationAngle(cube_r1, 0.3373F, 0.2685F, -0.2506F);
        cube_r1.texOffs(6, 50).addBox(-1.0F, -7.0F, -0.5F, 2.0F, 7.0F, 1.0F, 0.0F, false);

        cube_r2 = new ModelRenderer(this);
        cube_r2.setPos(3.0F, 0.0F, -0.5F);
        ears.addChild(cube_r2);
        setRotationAngle(cube_r2, 0.3373F, -0.2685F, 0.2506F);
        cube_r2.texOffs(0, 50).addBox(-1.0F, -7.0F, -0.5F, 2.0F, 7.0F, 1.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        cube.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
