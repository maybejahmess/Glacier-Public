package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Full-block centered Laser Emitter model using David's Blockbench geometry. */
public class LaserEmitterFullCenteredModel extends EntityModel<Entity> {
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
    private final ModelRenderer cube_r13;

    public LaserEmitterFullCenteredModel() {
        texWidth = 64;
        texHeight = 64;

        bone = new ModelRenderer(this);
        bone.setPos(0.0F, 16.0F, -8.9545F);
        bone.texOffs(3, 26).addBox(-2.5F, -2.5F, -0.0505F, 5.0F, 5.0F, 0.01F, 0.0F, false);
        bone.texOffs(0, 16).addBox(-3.5F, -3.5F, -1.0455F, 7.0F, 7.0F, 3.0F, 0.0F, false);
        bone.texOffs(23, 40).addBox(-2.505F, -2.5F, -1.0455F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        bone.texOffs(28, 40).addBox(2.495F, -2.5F, -1.0455F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        cube_r1 = new ModelRenderer(this);
        cube_r1.setPos(0.0F, 0.0F, -0.5455F);
        bone.addChild(cube_r1);
        setRotationAngle(cube_r1, 0.0F, 0.0F, 1.5708F);
        cube_r1.texOffs(23, 40).addBox(-2.505F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        cube_r1.texOffs(28, 40).addBox(2.495F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        bb_main = new ModelRenderer(this);
        bb_main.setPos(0.0F, 24.0F, 0.0F);
        bb_main.texOffs(24, 0).addBox(-6.0F, -14.0F, -8.005F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 0).addBox(-5.95F, -13.95F, -1.105F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(6.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, -9.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(16, 40).addBox(-8.0F, -16.0F, -1.0F, 16.0F, 16.0F, 8.0F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(-8.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);
        bb_main.texOffs(42, 29).addBox(-1.0F, -9.0F, -11.75F, 2.0F, 2.0F, 3.0F, 0.0F, false);
        bb_main.texOffs(62, 19).addBox(-0.5F, -14.0F, -9.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(62, 30).addBox(-0.5F, -5.0F, -9.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 16).addBox(-3.5F, -11.5F, -10.0F, 7.0F, 7.0F, 3.0F, 0.0F, false);

        cube_r2 = new ModelRenderer(this);
        cube_r2.setPos(0.0F, -8.0F, 7.5F);
        bb_main.addChild(cube_r2);
        setRotationAngle(cube_r2, 0.0F, 3.1416F, 0.0F);
        cube_r2.texOffs(23, 47).addBox(-8.0F, -8.0F, -0.5F, 16.0F, 16.0F, 1.0F, 0.0F, false);

        cube_r3 = new ModelRenderer(this);
        cube_r3.setPos(0.0F, -8.0F, -9.0F);
        bb_main.addChild(cube_r3);
        setRotationAngle(cube_r3, 0.0F, 0.0F, -1.5708F);
        cube_r3.texOffs(62, 19).addBox(-0.5F, -6.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        cube_r3.texOffs(62, 30).addBox(-0.5F, 3.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);

        cube_r4 = new ModelRenderer(this);
        cube_r4.setPos(0.0F, -8.0F, -9.5F);
        bb_main.addChild(cube_r4);
        setRotationAngle(cube_r4, 0.0F, 0.0F, -0.7854F);
        cube_r4.texOffs(32, 45).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r5 = new ModelRenderer(this);
        cube_r5.setPos(0.0F, -8.0F, -9.5F);
        bb_main.addChild(cube_r5);
        setRotationAngle(cube_r5, 0.0F, 0.0F, -2.3562F);
        cube_r5.texOffs(32, 45).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r6 = new ModelRenderer(this);
        cube_r6.setPos(0.0F, -8.0F, -9.5F);
        bb_main.addChild(cube_r6);
        setRotationAngle(cube_r6, 0.0F, 0.0F, 2.3562F);
        cube_r6.texOffs(32, 45).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r7 = new ModelRenderer(this);
        cube_r7.setPos(0.0F, -8.0F, -11.75F);
        bb_main.addChild(cube_r7);
        setRotationAngle(cube_r7, 0.0F, 0.0F, 0.7854F);
        cube_r7.texOffs(31, 36).addBox(-0.005F, -0.5F, -1.0F, 0.01F, 1.0F, 1.0F, 0.0F, false);
        cube_r7.texOffs(32, 45).addBox(-1.505F, -1.5F, 1.75F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        cube_r8 = new ModelRenderer(this);
        cube_r8.setPos(0.0F, -8.0F, -11.6945F);
        bb_main.addChild(cube_r8);
        setRotationAngle(cube_r8, -0.7854F, 0.0F, 0.0F);
        cube_r8.texOffs(19, 40).addBox(-0.005F, -1.971F, -2.721F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        cube_r8.texOffs(13, 34).addBox(-0.005F, -2.971F, -2.721F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        cube_r9 = new ModelRenderer(this);
        cube_r9.setPos(0.0F, -8.0F, -11.6945F);
        bb_main.addChild(cube_r9);
        setRotationAngle(cube_r9, 0.0F, 0.7854F, 0.0F);
        cube_r9.texOffs(13, 32).addBox(-1.971F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        cube_r9.texOffs(17, 28).addBox(-2.971F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        cube_r10 = new ModelRenderer(this);
        cube_r10.setPos(0.0F, -8.0F, -11.6945F);
        bb_main.addChild(cube_r10);
        setRotationAngle(cube_r10, 0.7854F, 0.0F, 0.0F);
        cube_r10.texOffs(19, 40).addBox(-0.005F, -0.029F, -2.721F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        cube_r10.texOffs(12, 34).addBox(-0.005F, 1.971F, -2.721F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        cube_r11 = new ModelRenderer(this);
        cube_r11.setPos(0.0F, -8.0F, -11.6945F);
        bb_main.addChild(cube_r11);
        setRotationAngle(cube_r11, 0.0F, -0.7854F, 0.0F);
        cube_r11.texOffs(13, 32).addBox(-0.029F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        cube_r11.texOffs(17, 28).addBox(1.971F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        cube_r12 = new ModelRenderer(this);
        cube_r12.setPos(0.0F, -8.0F, -3.5F);
        bb_main.addChild(cube_r12);
        setRotationAngle(cube_r12, 1.5708F, 0.0F, 0.0F);
        cube_r12.texOffs(48, 31).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        cube_r13 = new ModelRenderer(this);
        cube_r13.setPos(0.0F, -1.0F, -5.0F);
        bb_main.addChild(cube_r13);
        setRotationAngle(cube_r13, 0.0F, 0.0F, -3.1416F);
        cube_r13.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        bone.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        bb_main.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
