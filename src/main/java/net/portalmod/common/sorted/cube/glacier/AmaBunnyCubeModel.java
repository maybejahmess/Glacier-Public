package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

// Made with Blockbench 5.1.4 Exported for Minecraft - 1.16 with Mojang mappings Paste this class into your mod and generate all required imports.


public class AmaBunnyCubeModel extends EntityModel<Entity> {
	private final ModelRenderer cube;
	private final ModelRenderer snout;
	private final ModelRenderer ears;
	private final ModelRenderer right_ear;
	private final ModelRenderer cube_r2_r1;
	private final ModelRenderer cube_r1_r1;
	private final ModelRenderer left_ear;
	private final ModelRenderer cube_l2_r1;
	private final ModelRenderer cube_l1_r1;
	private final ModelRenderer bb_main;
	private final ModelRenderer trans_pin_r1;

	public AmaBunnyCubeModel() {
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
		

		right_ear = new ModelRenderer(this);
		right_ear.setPos(-5.5048F, -0.1345F, -1.0F);
		ears.addChild(right_ear);
		setRotationAngle(right_ear, 0.0F, -1.5708F, 0.0F);
		

		cube_r2_r1 = new ModelRenderer(this);
		cube_r2_r1.setPos(0.0F, 2.7595F, 2.2952F);
		right_ear.addChild(cube_r2_r1);
		setRotationAngle(cube_r2_r1, -3.0194F, 0.0F, 0.0F);
		cube_r2_r1.texOffs(6, 50).addBox(-1.0F, -4.525F, 0.3F, 2.0F, 9.0F, 1.0F, -0.025F, false);

		cube_r1_r1 = new ModelRenderer(this);
		cube_r1_r1.setPos(0.0F, -0.8405F, -0.9048F);
		right_ear.addChild(cube_r1_r1);
		setRotationAngle(cube_r1_r1, -1.4399F, 0.0F, 0.0F);
		cube_r1_r1.texOffs(6, 51).addBox(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F, -0.025F, false);

		left_ear = new ModelRenderer(this);
		left_ear.setPos(5.4952F, -0.1345F, -1.0F);
		ears.addChild(left_ear);
		setRotationAngle(left_ear, 0.0F, 1.5708F, 0.0F);
		

		cube_l2_r1 = new ModelRenderer(this);
		cube_l2_r1.setPos(0.0F, 2.7595F, 2.2952F);
		left_ear.addChild(cube_l2_r1);
		setRotationAngle(cube_l2_r1, -3.0194F, 0.0F, 0.0F);
		cube_l2_r1.texOffs(0, 50).addBox(-1.0F, -4.525F, 0.3F, 2.0F, 9.0F, 1.0F, -0.025F, false);

		cube_l1_r1 = new ModelRenderer(this);
		cube_l1_r1.setPos(0.0F, -0.8405F, -0.9048F);
		left_ear.addChild(cube_l1_r1);
		setRotationAngle(cube_l1_r1, -1.4399F, 0.0F, 0.0F);
		cube_l1_r1.texOffs(0, 51).addBox(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F, -0.025F, false);

		bb_main = new ModelRenderer(this);
		bb_main.setPos(0.0F, 24.0F, 0.0F);
		

		trans_pin_r1 = new ModelRenderer(this);
		trans_pin_r1.setPos(-3.3F, -5.5F, 6.5F);
		bb_main.addChild(trans_pin_r1);
		setRotationAngle(trans_pin_r1, 0.0F, 0.0F, 0.1047F);
		trans_pin_r1.texOffs(40, 52).addBox(-3.8F, -3.7F, -2.975F, 7.0F, 7.0F, 5.0F, -2.5F, false);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch){
		// Previously the render function, render code was moved to a method below.
	}

	@Override
	public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha){
		cube.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
		bb_main.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
		modelRenderer.xRot = x;
		modelRenderer.yRot = y;
		modelRenderer.zRot = z;
	}
}