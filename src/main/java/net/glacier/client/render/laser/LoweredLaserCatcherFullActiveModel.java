package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

public class LoweredLaserCatcherFullActiveModel extends EntityModel<Entity> {
	private final ModelRenderer bone;
	private final ModelRenderer cube_r1;
	private final ModelRenderer cube_r2;
	private final ModelRenderer cube_r3;
	private final ModelRenderer cube_r4;
	private final ModelRenderer cube_r5;
	private final ModelRenderer bb_main;
	private final ModelRenderer cube_r6;
	private final ModelRenderer cube_r7;
	private final ModelRenderer cube_r8;
	private final ModelRenderer cube_r9;
	private final ModelRenderer cube_r10;
	private final ModelRenderer cube_r11;
	private final ModelRenderer cube_r12;
	private final ModelRenderer cube_r13;
	private final ModelRenderer cube_r14;

	public LoweredLaserCatcherFullActiveModel() {
		texWidth = 64;
		texHeight = 64;

		bone = new ModelRenderer(this);
		bone.setPos(0.0F, 18.5F, -9.25F);
		bone.texOffs(3, 26).addBox(-2.5F, -2.5F, 0.25F, 5.0F, 5.0F, 0.01F, 0.0F, false);
		bone.texOffs(28, 40).addBox(2.5F, -2.5F, -0.75F, 0.01F, 5.0F, 1.0F, 0.0F, false);
		bone.texOffs(23, 40).addBox(-2.5F, -2.5F, -0.75F, 0.01F, 5.0F, 1.0F, 0.0F, false);
		bone.texOffs(0, 16).addBox(-3.5F, -3.5F, -0.75F, 7.0F, 7.0F, 3.0F, 0.0F, false);

		cube_r1 = new ModelRenderer(this);
		cube_r1.setPos(0.0F, 0.0F, -0.9413F);
		bone.addChild(cube_r1);
		setRotationAngle(cube_r1, -1.1781F, 0.0F, -1.5708F);
		cube_r1.texOffs(2, 63).addBox(-0.5F, 1.1626F, 2.3068F, 1.0F, 0.01F, 1.0F, 0.0F, false);

		cube_r2 = new ModelRenderer(this);
		cube_r2.setPos(0.0F, 0.0F, -0.9413F);
		bone.addChild(cube_r2);
		setRotationAngle(cube_r2, 1.1781F, 0.0F, -1.5708F);
		cube_r2.texOffs(2, 63).addBox(-0.5F, -1.1626F, 2.3068F, 1.0F, 0.01F, 1.0F, 0.0F, false);

		cube_r3 = new ModelRenderer(this);
		cube_r3.setPos(0.0F, 0.0F, -0.9413F);
		bone.addChild(cube_r3);
		setRotationAngle(cube_r3, -1.1781F, 0.0F, 0.0F);
		cube_r3.texOffs(2, 63).addBox(-0.5F, 1.1626F, 2.3068F, 1.0F, 0.01F, 1.0F, 0.0F, false);

		cube_r4 = new ModelRenderer(this);
		cube_r4.setPos(0.0F, 0.0F, -0.9413F);
		bone.addChild(cube_r4);
		setRotationAngle(cube_r4, 1.1781F, 0.0F, 0.0F);
		cube_r4.texOffs(2, 63).addBox(-0.5F, -1.1626F, 2.3068F, 1.0F, 0.01F, 1.0F, 0.0F, false);

		cube_r5 = new ModelRenderer(this);
		cube_r5.setPos(-5.5F, 0.0F, 8.25F);
		bone.addChild(cube_r5);
		setRotationAngle(cube_r5, 0.0F, 0.0F, 1.5708F);
		cube_r5.texOffs(28, 40).addBox(2.5F, -8.0F, -9.0F, 0.01F, 5.0F, 1.0F, 0.0F, false);
		cube_r5.texOffs(23, 40).addBox(-2.5F, -8.0F, -9.0F, 0.01F, 5.0F, 1.0F, 0.0F, false);

		bb_main = new ModelRenderer(this);
		bb_main.setPos(0.0F, 24.0F, 0.0F);
		bb_main.texOffs(24, 0).addBox(-6.0F, -14.0F, -8.0F, 12.0F, 12.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(40, 0).addBox(-5.95F, -13.95F, -1.1F, 12.0F, 12.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(0, 28).addBox(6.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
		bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, -9.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);
		bb_main.texOffs(0, 28).addBox(-8.0F, -14.0F, -9.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);
		bb_main.texOffs(62, 17).addBox(-0.5F, -14.0F, -9.0F, 1.0F, 6.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(6.5F, -4.5F, -9.05F, 1.0F, 4.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(-7.5F, -4.5F, -9.05F, 1.0F, 4.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(-7.5F, -8.5F, -9.05F, 1.0F, 2.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(6.5F, -8.5F, -9.05F, 1.0F, 2.0F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(6.5F, -6.5F, -9.05F, 1.0F, 0.5F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(6.5F, -5.0F, -9.05F, 1.0F, 0.5F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(-7.5F, -6.5F, -9.05F, 1.0F, 0.5F, 0.01F, 0.0F, false);
		bb_main.texOffs(20, 12).addBox(-7.5F, -5.0F, -9.05F, 1.0F, 0.5F, 0.01F, 0.0F, false);
		bb_main.texOffs(16, 40).addBox(-8.0F, -16.0F, -1.0F, 16.0F, 16.0F, 8.0F, 0.0F, false);

		cube_r6 = new ModelRenderer(this);
		cube_r6.setPos(7.0F, -12.0F, -9.05F);
		bb_main.addChild(cube_r6);
		setRotationAngle(cube_r6, 0.0F, 0.0F, -3.1416F);
		cube_r6.texOffs(20, 12).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 7.0F, 0.01F, 0.0F, false);

		cube_r7 = new ModelRenderer(this);
		cube_r7.setPos(4.0F, -15.0F, -9.05F);
		bb_main.addChild(cube_r7);
		setRotationAngle(cube_r7, 0.0F, 0.0F, -1.5708F);
		cube_r7.texOffs(20, 12).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 6.0F, 0.01F, 0.0F, false);

		cube_r8 = new ModelRenderer(this);
		cube_r8.setPos(-3.5F, -8.0F, -9.05F);
		bb_main.addChild(cube_r8);
		setRotationAngle(cube_r8, 0.0F, 0.0F, 1.5708F);
		cube_r8.texOffs(20, 12).addBox(-7.5F, -3.0F, 0.0F, 1.0F, 6.0F, 0.01F, 0.0F, false);

		cube_r9 = new ModelRenderer(this);
		cube_r9.setPos(-7.0F, -12.0F, -9.05F);
		bb_main.addChild(cube_r9);
		setRotationAngle(cube_r9, 0.0F, 0.0F, -3.1416F);
		cube_r9.texOffs(20, 12).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 7.0F, 0.01F, 0.0F, false);

		cube_r10 = new ModelRenderer(this);
		cube_r10.setPos(0.0F, -5.5F, -9.0F);
		bb_main.addChild(cube_r10);
		setRotationAngle(cube_r10, 0.0F, 0.0F, 0.7854F);
		cube_r10.texOffs(0, 55).addBox(0.0F, -0.5F, -2.0F, 0.01F, 1.0F, 2.0F, 0.0F, false);

		cube_r11 = new ModelRenderer(this);
		cube_r11.setPos(0.0F, -8.0F, 7.5F);
		bb_main.addChild(cube_r11);
		setRotationAngle(cube_r11, 0.0F, 3.1416F, 0.0F);
		cube_r11.texOffs(23, 47).addBox(-8.0F, -8.0F, -0.5F, 16.0F, 16.0F, 1.0F, 0.0F, false);

		cube_r12 = new ModelRenderer(this);
		cube_r12.setPos(0.0F, -2.0F, -1.0F);
		bb_main.addChild(cube_r12);
		setRotationAngle(cube_r12, 0.0F, 0.0F, 3.1416F);
		cube_r12.texOffs(0, 26).addBox(-8.0F, -2.0F, -8.0F, 16.0F, 2.0F, 8.0F, 0.0F, false);

		cube_r13 = new ModelRenderer(this);
		cube_r13.setPos(0.0F, -8.0F, 2.0F);
		bb_main.addChild(cube_r13);
		setRotationAngle(cube_r13, 1.5708F, 0.0F, 0.0F);
		cube_r13.texOffs(48, 31).addBox(-2.0F, -8.0F, -4.5F, 4.0F, 5.0F, 4.0F, 0.0F, false);

		cube_r14 = new ModelRenderer(this);
		cube_r14.setPos(5.5F, -5.5F, -1.0F);
		bb_main.addChild(cube_r14);
		setRotationAngle(cube_r14, 0.0F, 0.0F, -1.5708F);
		cube_r14.texOffs(62, 29).addBox(-0.5F, -3.5F, -8.0F, 1.0F, 4.0F, 0.01F, 0.0F, false);
		cube_r14.texOffs(62, 19).addBox(-0.5F, -11.5F, -8.0F, 1.0F, 4.0F, 0.01F, 0.0F, false);
	}


    public void setupCatcherAnimation(float spinRadians) {
        this.bone.zRot = spinRadians;
    }

    public void setupCatcherAnimation(boolean active, float ageInTicks) {
        if (active) {
            float loopTime = ageInTicks % 23.3334F;
            this.bone.zRot = loopTime * -0.26927860F;
        } else {
            this.bone.zRot = 0.0F;
        }
    }

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch){
		// Previously the render function, render code was moved to a method below.
	}

	@Override
	public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha){
		bone.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
		bb_main.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
		modelRenderer.xRot = x;
		modelRenderer.yRot = y;
		modelRenderer.zRot = z;
	}
}