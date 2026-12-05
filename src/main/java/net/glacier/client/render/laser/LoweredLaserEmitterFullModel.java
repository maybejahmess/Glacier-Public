package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Lowered full-block Laser Emitter model using David's Blockbench geometry. */
public class LoweredLaserEmitterFullModel extends EntityModel<Entity> {
    private final ModelRenderer bone;
    private final ModelRenderer cube_r1;
    private final ModelRenderer bb_main;
    private final ModelRenderer cube_r2;
    private final ModelRenderer cube_r3;
    private final ModelRenderer cube_r4;
    private final ModelRenderer cube_r5;
    private final ModelRenderer cube_r6;
    private final ModelRenderer cube_r7;
    private final ModelRenderer cube_r8;
    private final ModelRenderer cube_r9;
    private final ModelRenderer cube_r10;
    private final ModelRenderer cube_r11;
    private final ModelRenderer cube_r12;
    private final ModelRenderer bb_main2;

    public LoweredLaserEmitterFullModel() {
        texWidth = 64;
        texHeight = 64;

        bone = new ModelRenderer(this);
        bone.setPos(0.0F, 16.0F, -9.9545F);
        bone.texOffs(3, 26).addBox(-2.5F, 0.0F, 0.9495F, 5.0F, 5.0F, 0.01F, 0.0F, false);
        bone.texOffs(0, 16).addBox(-3.5F, -1.0F, -0.0455F, 7.0F, 7.0F, 3.0F, 0.0F, false);
        bone.texOffs(23, 40).addBox(-2.505F, 0.0F, -0.0455F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        bone.texOffs(28, 40).addBox(2.495F, 0.0F, -0.0455F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        cube_r1 = new ModelRenderer(this);
        cube_r1.setPos(0.0F, 2.5F, 0.4545F);
        bone.addChild(cube_r1);
        setRotationAngle(cube_r1, 0.0F, 0.0F, 1.5708F);
        cube_r1.texOffs(23, 40).addBox(-2.505F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        cube_r1.texOffs(28, 40).addBox(2.495F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        bb_main = new ModelRenderer(this);
        bb_main.setPos(0.0F, 24.0F, -1.0F);
        bb_main.texOffs(24, 0).addBox(-6.0F, -14.0F, -7.005F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 0).addBox(-5.95F, -13.95F, -0.105F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(6.0F, -14.0F, -8.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, -8.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(16, 40).addBox(-8.0F, -16.0F, 0.0F, 16.0F, 16.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(-8.0F, -14.0F, -8.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);
        bb_main.texOffs(42, 29).addBox(-1.0F, -6.5F, -10.75F, 2.0F, 2.0F, 3.0F, 0.0F, false);
        bb_main.texOffs(62, 17).addBox(-0.5F, -14.0F, -8.005F, 1.0F, 5.0F, 0.01F, 0.0F, false);

        cube_r2 = new ModelRenderer(this);
        cube_r2.setPos(0.0F, -5.5F, -8.0F);
        bb_main.addChild(cube_r2);
        setRotationAngle(cube_r2, 0.0F, 0.0F, -1.5708F);
        cube_r2.texOffs(62, 19).addBox(-0.5F, -6.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        cube_r2.texOffs(62, 30).addBox(-0.5F, 3.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);

        cube_r3 = new ModelRenderer(this);
        cube_r3.setPos(0.0F, -5.5F, -8.5F);
        bb_main.addChild(cube_r3);
        setRotationAngle(cube_r3, 0.0F, 0.0F, -0.7854F);
        cube_r3.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r4 = new ModelRenderer(this);
        cube_r4.setPos(0.0F, -5.5F, -8.5F);
        bb_main.addChild(cube_r4);
        setRotationAngle(cube_r4, 0.0F, 0.0F, -2.3562F);
        cube_r4.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r5 = new ModelRenderer(this);
        cube_r5.setPos(0.0F, -5.5F, -8.5F);
        bb_main.addChild(cube_r5);
        setRotationAngle(cube_r5, 0.0F, 0.0F, 2.3562F);
        cube_r5.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r6 = new ModelRenderer(this);
        cube_r6.setPos(0.0F, -5.5F, -10.75F);
        bb_main.addChild(cube_r6);
        setRotationAngle(cube_r6, 0.0F, 0.0F, 0.7854F);
        cube_r6.texOffs(31, 36).addBox(-0.005F, -0.5F, -1.0F, 0.01F, 1.0F, 1.0F, 0.0F, false);
        cube_r6.texOffs(39, 41).addBox(-1.505F, -1.5F, 1.75F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r7 = new ModelRenderer(this);
        cube_r7.setPos(0.0F, -7.05F, -8.75F);
        bb_main.addChild(cube_r7);
        setRotationAngle(cube_r7, -0.7854F, 0.0F, 0.0F);
        cube_r7.texOffs(19, 40).addBox(-0.005F, 0.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        cube_r7.texOffs(13, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        cube_r8 = new ModelRenderer(this);
        cube_r8.setPos(-1.55F, -5.5F, -8.75F);
        bb_main.addChild(cube_r8);
        setRotationAngle(cube_r8, 0.0F, 0.7854F, 0.0F);
        cube_r8.texOffs(13, 32).addBox(0.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        cube_r8.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        cube_r9 = new ModelRenderer(this);
        cube_r9.setPos(0.0F, -3.95F, -8.75F);
        bb_main.addChild(cube_r9);
        setRotationAngle(cube_r9, 0.7854F, 0.0F, 0.0F);
        cube_r9.texOffs(19, 40).addBox(-0.005F, -2.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        cube_r9.texOffs(12, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        cube_r10 = new ModelRenderer(this);
        cube_r10.setPos(1.55F, -5.5F, -8.75F);
        bb_main.addChild(cube_r10);
        setRotationAngle(cube_r10, 0.0F, -0.7854F, 0.0F);
        cube_r10.texOffs(13, 32).addBox(-2.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        cube_r10.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        cube_r11 = new ModelRenderer(this);
        cube_r11.setPos(0.0F, -5.5F, -2.5F);
        bb_main.addChild(cube_r11);
        setRotationAngle(cube_r11, 1.5708F, 0.0F, 0.0F);
        cube_r11.texOffs(48, 31).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        cube_r12 = new ModelRenderer(this);
        cube_r12.setPos(0.0F, -1.0F, -4.0F);
        bb_main.addChild(cube_r12);
        setRotationAngle(cube_r12, 0.0F, 0.0F, -3.1416F);
        cube_r12.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);

        bb_main2 = new ModelRenderer(this);
        bb_main2.setPos(0.0F, 24.0F, 0.0F);

        ModelRenderer cube_r13 = new ModelRenderer(this);
        cube_r13.setPos(0.0F, -8.0F, 7.5F);
        bb_main2.addChild(cube_r13);
        setRotationAngle(cube_r13, 0.0F, 3.1416F, 0.0F);
        cube_r13.texOffs(23, 47).addBox(-8.0F, -8.0F, -0.5F, 16.0F, 16.0F, 1.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        bone.render(matrixStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        bb_main.render(matrixStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        bb_main2.render(matrixStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
