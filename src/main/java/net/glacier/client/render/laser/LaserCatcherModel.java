package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Laser Catcher model using David's fixed direct Java Blockbench exports. */
public class LaserCatcherModel extends EntityModel<Entity> {
    private ModelRenderer bone;
    private ModelRenderer cube_r1;
    private ModelRenderer cube_r2;
    private ModelRenderer cube_r3;
    private ModelRenderer cube_r4;
    private ModelRenderer cube_r5;
    private ModelRenderer cube_r6;
    private ModelRenderer bb_main;
    private ModelRenderer cube_r7;
    private ModelRenderer cube_r8;
    private ModelRenderer cube_r9;
    private ModelRenderer cube_r10;
    private ModelRenderer cube_r11;
    private ModelRenderer cube_r12;
    private ModelRenderer cube_r13;
    private ModelRenderer cube_r14;
    private ModelRenderer cube_r15;

    public LaserCatcherModel(boolean activeVariant) {
        if (activeVariant) {
            buildActiveModel();
        } else {
            buildInactiveModel();
        }
    }

    private void buildInactiveModel() {
        texWidth = 64;
        		texHeight = 64;

        		bone = new ModelRenderer(this);
        		bone.setPos(0.0F, 16.0F, -8.9545F);
        		bone.texOffs(0, 54).addBox(3.995F, -4.0F, -2.0455F, 0.01F, 8.0F, 2.0F, 0.0F, false);
        		bone.texOffs(0, 26).addBox(-4.0F, -4.0F, -0.0505F, 8.0F, 8.0F, 0.01F, 0.0F, false);
        		bone.texOffs(0, 54).addBox(-4.005F, -4.0F, -2.0455F, 0.01F, 8.0F, 2.0F, 0.0F, false);
        		bone.texOffs(38, 13).addBox(-5.0F, -5.0F, -1.0455F, 10.0F, 10.0F, 3.0F, 0.0F, false);

        		cube_r1 = new ModelRenderer(this);
        		cube_r1.setPos(0.0F, -4.0F, -1.0455F);
        		bone.addChild(cube_r1);
        		setRotationAngle(cube_r1, 0.0F, 0.0F, -1.5708F);
        		cube_r1.texOffs(0, 54).addBox(-0.005F, -4.0F, -1.0F, 0.01F, 8.0F, 2.0F, 0.0F, false);

        		cube_r2 = new ModelRenderer(this);
        		cube_r2.setPos(0.0F, 4.0F, -1.0455F);
        		bone.addChild(cube_r2);
        		setRotationAngle(cube_r2, 0.0F, 0.0F, -1.5708F);
        		cube_r2.texOffs(0, 54).addBox(-0.005F, -4.0F, -1.0F, 0.01F, 8.0F, 2.0F, 0.0F, false);

        		cube_r3 = new ModelRenderer(this);
        		cube_r3.setPos(5.0F, 2.5F, -1.0455F);
        		bone.addChild(cube_r3);
        		setRotationAngle(cube_r3, 0.0F, 0.7854F, 0.0F);
        		cube_r3.texOffs(3, 61).addBox(-0.005F, -3.0F, -1.4142F, 0.01F, 1.0F, 1.4142F, 0.0F, false);

        		cube_r4 = new ModelRenderer(this);
        		cube_r4.setPos(-5.0F, 2.5F, -1.0455F);
        		bone.addChild(cube_r4);
        		setRotationAngle(cube_r4, 0.0F, -0.7854F, 0.0F);
        		cube_r4.texOffs(3, 61).addBox(-0.0049F, -3.0F, -1.4135F, 0.01F, 1.0F, 1.4135F, 0.0F, false);

        		cube_r5 = new ModelRenderer(this);
        		cube_r5.setPos(0.0F, 5.0F, -1.0455F);
        		bone.addChild(cube_r5);
        		setRotationAngle(cube_r5, -0.7854F, 0.0F, 0.0F);
        		cube_r5.texOffs(2, 62).addBox(-0.5F, -0.005F, -1.4142F, 1.0F, 0.01F, 1.4142F, 0.0F, false);

        		cube_r6 = new ModelRenderer(this);
        		cube_r6.setPos(0.0F, -5.0F, -1.0455F);
        		bone.addChild(cube_r6);
        		setRotationAngle(cube_r6, 0.7854F, 0.0F, 0.0F);
        		cube_r6.texOffs(2, 62).addBox(-0.5F, -0.0049F, -1.4135F, 1.0F, 0.01F, 1.4135F, 0.0F, false);

        		bb_main = new ModelRenderer(this);
        		bb_main.setPos(0.0F, 24.0F, 0.0F);
        		bb_main.texOffs(0, 19).addBox(6.5F, -7.5F, -9.055F, 1.0F, 7.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 19).addBox(-7.5F, -7.5F, -9.055F, 1.0F, 7.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(14, 14).addBox(-6.0F, -14.0F, -7.755F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(6.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, -9.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(16, 40).addBox(-8.0F, -16.0F, -1.0F, 16.0F, 16.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 28).addBox(-8.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);

        		cube_r7 = new ModelRenderer(this);
        		cube_r7.setPos(0.0F, -8.0F, 7.5F);
        		bb_main.addChild(cube_r7);
        		setRotationAngle(cube_r7, 0.0F, 3.1416F, 0.0F);
        		cube_r7.texOffs(23, 47).addBox(-8.0F, -8.0F, -0.5F, 16.0F, 16.0F, 1.0F, 0.0F, false);

        		cube_r8 = new ModelRenderer(this);
        		cube_r8.setPos(0.0F, -8.0F, -3.5F);
        		bb_main.addChild(cube_r8);
        		setRotationAngle(cube_r8, 1.5708F, 0.0F, 0.0F);
        		cube_r8.texOffs(48, 31).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        		cube_r9 = new ModelRenderer(this);
        		cube_r9.setPos(0.0F, -8.0F, -9.0F);
        		bb_main.addChild(cube_r9);
        		setRotationAngle(cube_r9, 0.0F, 0.0F, 0.7854F);
        		cube_r9.texOffs(0, 55).addBox(-0.005F, -0.5F, -2.0F, 0.01F, 1.0F, 2.0F, 0.0F, false);

        		cube_r10 = new ModelRenderer(this);
        		cube_r10.setPos(-3.5F, -8.0F, -9.05F);
        		bb_main.addChild(cube_r10);
        		setRotationAngle(cube_r10, 0.0F, 0.0F, 1.5708F);
        		cube_r10.texOffs(0, 19).addBox(-7.5F, -3.0F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);
        		cube_r10.texOffs(0, 19).addBox(6.5F, -3.0F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r11 = new ModelRenderer(this);
        		cube_r11.setPos(4.0F, -1.0F, -9.05F);
        		bb_main.addChild(cube_r11);
        		setRotationAngle(cube_r11, 0.0F, 0.0F, -1.5708F);
        		cube_r11.texOffs(0, 19).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r12 = new ModelRenderer(this);
        		cube_r12.setPos(4.0F, -15.0F, -9.05F);
        		bb_main.addChild(cube_r12);
        		setRotationAngle(cube_r12, 0.0F, 0.0F, -1.5708F);
        		cube_r12.texOffs(0, 19).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r13 = new ModelRenderer(this);
        		cube_r13.setPos(0.0F, -1.0F, -5.0F);
        		bb_main.addChild(cube_r13);
        		setRotationAngle(cube_r13, 0.0F, 0.0F, -3.1416F);
        		cube_r13.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);

        		cube_r14 = new ModelRenderer(this);
        		cube_r14.setPos(-7.0F, -12.0F, -9.05F);
        		bb_main.addChild(cube_r14);
        		setRotationAngle(cube_r14, 0.0F, 0.0F, -3.1416F);
        		cube_r14.texOffs(0, 19).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 7.0F, 0.01F, 0.0F, false);

        		cube_r15 = new ModelRenderer(this);
        		cube_r15.setPos(7.0F, -12.0F, -9.05F);
        		bb_main.addChild(cube_r15);
        		setRotationAngle(cube_r15, 0.0F, 0.0F, -3.1416F);
        		cube_r15.texOffs(0, 19).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 7.0F, 0.01F, 0.0F, false);
    }

    private void buildActiveModel() {
        texWidth = 64;
        		texHeight = 64;

        		bone = new ModelRenderer(this);
        		bone.setPos(0.0F, 16.0F, -8.9545F);
        		bone.texOffs(0, 54).addBox(3.995F, -4.0F, -2.0455F, 0.01F, 8.0F, 2.0F, 0.0F, false);
        		bone.texOffs(0, 26).addBox(-4.0F, -4.0F, -0.0505F, 8.0F, 8.0F, 0.01F, 0.0F, false);
        		bone.texOffs(0, 54).addBox(-4.005F, -4.0F, -2.0455F, 0.01F, 8.0F, 2.0F, 0.0F, false);
        		bone.texOffs(38, 13).addBox(-5.0F, -5.0F, -1.0455F, 10.0F, 10.0F, 3.0F, 0.0F, false);

        		cube_r1 = new ModelRenderer(this);
        		cube_r1.setPos(0.0F, -4.0F, -1.0455F);
        		bone.addChild(cube_r1);
        		setRotationAngle(cube_r1, 0.0F, 0.0F, -1.5708F);
        		cube_r1.texOffs(0, 54).addBox(-0.005F, -4.0F, -1.0F, 0.01F, 8.0F, 2.0F, 0.0F, false);

        		cube_r2 = new ModelRenderer(this);
        		cube_r2.setPos(0.0F, 4.0F, -1.0455F);
        		bone.addChild(cube_r2);
        		setRotationAngle(cube_r2, 0.0F, 0.0F, -1.5708F);
        		cube_r2.texOffs(0, 54).addBox(-0.005F, -4.0F, -1.0F, 0.01F, 8.0F, 2.0F, 0.0F, false);

        		cube_r3 = new ModelRenderer(this);
        		cube_r3.setPos(5.0F, 2.5F, -1.0455F);
        		bone.addChild(cube_r3);
        		setRotationAngle(cube_r3, 0.0F, 0.7854F, 0.0F);
        		cube_r3.texOffs(3, 61).addBox(-0.005F, -3.0F, -1.4142F, 0.01F, 1.0F, 1.4142F, 0.0F, false);

        		cube_r4 = new ModelRenderer(this);
        		cube_r4.setPos(-5.0F, 2.5F, -1.0455F);
        		bone.addChild(cube_r4);
        		setRotationAngle(cube_r4, 0.0F, -0.7854F, 0.0F);
        		cube_r4.texOffs(3, 61).addBox(-0.0049F, -3.0F, -1.4135F, 0.01F, 1.0F, 1.4135F, 0.0F, false);

        		cube_r5 = new ModelRenderer(this);
        		cube_r5.setPos(0.0F, 5.0F, -1.0455F);
        		bone.addChild(cube_r5);
        		setRotationAngle(cube_r5, -0.7854F, 0.0F, 0.0F);
        		cube_r5.texOffs(2, 62).addBox(-0.5F, -0.005F, -1.4142F, 1.0F, 0.01F, 1.4142F, 0.0F, false);

        		cube_r6 = new ModelRenderer(this);
        		cube_r6.setPos(0.0F, -5.0F, -1.0455F);
        		bone.addChild(cube_r6);
        		setRotationAngle(cube_r6, 0.7854F, 0.0F, 0.0F);
        		cube_r6.texOffs(2, 62).addBox(-0.5F, -0.0049F, -1.4135F, 1.0F, 0.01F, 1.4135F, 0.0F, false);

        		bb_main = new ModelRenderer(this);
        		bb_main.setPos(0.0F, 24.0F, 0.0F);
        		bb_main.texOffs(0, 12).addBox(6.5F, -7.5F, -9.055F, 1.0F, 7.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 12).addBox(-7.5F, -7.5F, -9.055F, 1.0F, 7.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(12, 0).addBox(-6.0F, -14.0F, -7.755F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        bb_main.texOffs(0, 28).addBox(6.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, -9.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(16, 40).addBox(-8.0F, -16.0F, -1.0F, 16.0F, 16.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 28).addBox(-8.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);

        		cube_r7 = new ModelRenderer(this);
        		cube_r7.setPos(0.0F, -8.0F, 7.5F);
        		bb_main.addChild(cube_r7);
        		setRotationAngle(cube_r7, 0.0F, 3.1416F, 0.0F);
        		cube_r7.texOffs(23, 47).addBox(-8.0F, -8.0F, -0.5F, 16.0F, 16.0F, 1.0F, 0.0F, false);

        		cube_r8 = new ModelRenderer(this);
        		cube_r8.setPos(0.0F, -8.0F, -3.5F);
        		bb_main.addChild(cube_r8);
        		setRotationAngle(cube_r8, 1.5708F, 0.0F, 0.0F);
        		cube_r8.texOffs(48, 31).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        		cube_r9 = new ModelRenderer(this);
        		cube_r9.setPos(0.0F, -8.0F, -9.0F);
        		bb_main.addChild(cube_r9);
        		setRotationAngle(cube_r9, 0.0F, 0.0F, 0.7854F);
        		cube_r9.texOffs(0, 55).addBox(-0.005F, -0.5F, -2.0F, 0.01F, 1.0F, 2.0F, 0.0F, false);

        		cube_r10 = new ModelRenderer(this);
        		cube_r10.setPos(-3.5F, -8.0F, -9.05F);
        		bb_main.addChild(cube_r10);
        		setRotationAngle(cube_r10, 0.0F, 0.0F, 1.5708F);
        		cube_r10.texOffs(0, 12).addBox(-7.5F, -3.0F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);
        		cube_r10.texOffs(0, 12).addBox(6.5F, -3.0F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r11 = new ModelRenderer(this);
        		cube_r11.setPos(4.0F, -1.0F, -9.05F);
        		bb_main.addChild(cube_r11);
        		setRotationAngle(cube_r11, 0.0F, 0.0F, -1.5708F);
        		cube_r11.texOffs(0, 12).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r12 = new ModelRenderer(this);
        		cube_r12.setPos(4.0F, -15.0F, -9.05F);
        		bb_main.addChild(cube_r12);
        		setRotationAngle(cube_r12, 0.0F, 0.0F, -1.5708F);
        		cube_r12.texOffs(0, 12).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 6.0F, 0.01F, 0.0F, false);

        		cube_r13 = new ModelRenderer(this);
        		cube_r13.setPos(0.0F, -1.0F, -5.0F);
        		bb_main.addChild(cube_r13);
        		setRotationAngle(cube_r13, 0.0F, 0.0F, -3.1416F);
        		cube_r13.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);

        		cube_r14 = new ModelRenderer(this);
        		cube_r14.setPos(-7.0F, -12.0F, -9.05F);
        		bb_main.addChild(cube_r14);
        		setRotationAngle(cube_r14, 0.0F, 0.0F, -3.1416F);
        		cube_r14.texOffs(0, 12).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 7.0F, 0.01F, 0.0F, false);

        		cube_r15 = new ModelRenderer(this);
        		cube_r15.setPos(7.0F, -12.0F, -9.05F);
        		bb_main.addChild(cube_r15);
        		setRotationAngle(cube_r15, 0.0F, 0.0F, -3.1416F);
        		cube_r15.texOffs(0, 12).addBox(-0.5F, -3.5F, -0.005F, 1.0F, 7.0F, 0.01F, 0.0F, false);
    }

    public void setupCatcherAnimation(float spinRadians) {
        this.bone.zRot = spinRadians;
    }

    /** Compatibility overload for item renderer / old call sites. */
    public void setupCatcherAnimation(boolean active, float ageInTicks) {
        if (active) {
            float loopTime = ageInTicks % 23.3334F;
            this.bone.zRot = loopTime * -0.26927860F;
        } else {
            this.bone.zRot = 0.0F;
        }
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.bone.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        this.bb_main.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
