package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Java Laser Relay model with separate active/inactive end assemblies. */
public class LaserRelayModel extends EntityModel<Entity> {
    private final ModelRenderer bone;
    private final ModelRenderer supportCap;
    private final ModelRenderer supportMountedFace;
    private final ModelRenderer supportInside;
    private final ModelRenderer cube_r1;
    private final ModelRenderer cube_r2;
    private final ModelRenderer cube_r3;
    private final ModelRenderer cube_r4;
    private final ModelRenderer cube_r5;
    private final ModelRenderer cube_r6;
    private final ModelRenderer cube_r7;
    private final ModelRenderer cube_r8;
    private final ModelRenderer cube_r9;
    private final ModelRenderer cube_r10;
    private final ModelRenderer that_thing_at_the_end_idk;
    private final ModelRenderer cube_r11;
    private final ModelRenderer cube_r12;
    private final ModelRenderer inactiveHead;

    public LaserRelayModel() {
        texWidth = 64;
        texHeight = 64;

        bone = new ModelRenderer(this);
        bone.setPos(0.0F, 19.525F, 0.0F);
        setRotationAngle(bone, -1.5708F, 0.0F, 0.0F);
        bone.texOffs(0, 26).addBox(-4.0F, -4.0F, 3.495F, 8.0F, 8.0F, 0.01F, 0.0F, false);
        bone.texOffs(0, 55).addBox(-4.005F, -4.0F, 2.5F, 0.01F, 8.0F, 1.0F, 0.0F, false);
        bone.texOffs(0, 55).addBox(3.995F, -4.0F, 2.5F, 0.01F, 8.0F, 1.0F, 0.0F, false);

        supportInside = new ModelRenderer(this);
        supportInside.setPos(0.0F, 0.0F, 0.0F);
        bone.addChild(supportInside);
        supportInside.texOffs(0, 0).addBox(-6.0F, -6.0F, 11.295F, 12.0F, 12.0F, 0.01F, 0.0F, false);

        supportCap = new ModelRenderer(this);
        supportCap.setPos(0.0F, 0.0F, 0.0F);
        bone.addChild(supportCap);
        supportCap.texOffs(30, 47).addBox(-8.0F, -8.0F, 11.55F, 16.0F, 16.0F, 1.0F, -0.01F, false);

        /* Old mounted-only face. */
        supportMountedFace = new ModelRenderer(this);
        supportMountedFace.setPos(0.0F, 0.0F, 0.0F);
        bone.addChild(supportMountedFace);
        supportMountedFace.texOffs(30, 47).addBox(-8.0F, -8.0F, 11.595F, 16.0F, 16.0F, 0.01F, 0.0F, false);

        bone.texOffs(0, 13).addBox(-5.0F, -5.0F, 2.5F, 10.0F, 10.0F, 3.0F, 0.0F, false);
        bone.texOffs(24, 0).addBox(-7.0F, -7.0F, 4.495F, 14.0F, 14.0F, 0.01F, 0.0F, false);
        bone.texOffs(40, 12).addBox(-7.995F, -7.0F, 3.5F, 1.0F, 14.0F, 8.0F, 0.0F, true);
        bone.texOffs(0, 26).addBox(-8.0F, -8.0F, 3.5F, 16.0F, 1.0F, 8.0F, -0.001F, false);

        cube_r1 = new ModelRenderer(this);
        cube_r1.setPos(7.475F, 0.0F, 7.5F);
        bone.addChild(cube_r1);
        setRotationAngle(cube_r1, 0.0F, 0.0F, -3.1416F);
        cube_r1.texOffs(40, 12).addBox(-0.48F, -7.0F, -4.0F, 1.0F, 14.0F, 8.0F, 0.0F, true);

        cube_r2 = new ModelRenderer(this);
        cube_r2.setPos(0.0F, 6.975F, 7.5F);
        bone.addChild(cube_r2);
        setRotationAngle(cube_r2, 0.0F, 0.0F, -3.1416F);
        cube_r2.texOffs(0, 26).addBox(-8.0F, -0.975F, -4.0F, 16.0F, 1.0F, 8.0F, -0.001F, false);

        cube_r3 = new ModelRenderer(this);
        cube_r3.setPos(0.0F, 4.0F, 3.0F);
        bone.addChild(cube_r3);
        setRotationAngle(cube_r3, 0.0F, 0.0F, -1.5708F);
        cube_r3.texOffs(2, 55).addBox(-0.005F, -4.0F, -0.5F, 0.01F, 8.0F, 1.0F, 0.0F, false);

        cube_r4 = new ModelRenderer(this);
        cube_r4.setPos(0.0F, -4.0F, 3.0F);
        bone.addChild(cube_r4);
        setRotationAngle(cube_r4, 0.0F, 0.0F, -1.5708F);
        cube_r4.texOffs(2, 55).addBox(-0.005F, -4.0F, -0.5F, 0.01F, 8.0F, 1.0F, 0.0F, false);

        cube_r5 = new ModelRenderer(this);
        cube_r5.setPos(0.0F, 5.0F, 2.5F);
        bone.addChild(cube_r5);
        setRotationAngle(cube_r5, 0.3927F, 0.0F, 0.0F);
        cube_r5.texOffs(2, 62).addBox(-0.5F, -1.4142F, -0.005F, 1.0F, 1.4142F, 0.01F, 0.0F, false);

        cube_r6 = new ModelRenderer(this);
        cube_r6.setPos(-5.0F, 2.5F, 2.5F);
        bone.addChild(cube_r6);
        setRotationAngle(cube_r6, 0.0F, 0.3927F, 0.0F);
        cube_r6.texOffs(2, 62).addBox(0.0F, -3.0F, -0.0049F, 1.4135F, 1.0F, 0.01F, 0.0F, false);

        cube_r7 = new ModelRenderer(this);
        cube_r7.setPos(0.0F, -5.0F, 2.5F);
        bone.addChild(cube_r7);
        setRotationAngle(cube_r7, -0.3927F, 0.0F, 0.0F);
        cube_r7.texOffs(2, 62).addBox(-0.5F, 0.0F, -0.0049F, 1.0F, 1.4135F, 0.01F, 0.0F, false);

        cube_r8 = new ModelRenderer(this);
        cube_r8.setPos(5.0F, 2.5F, 2.5F);
        bone.addChild(cube_r8);
        setRotationAngle(cube_r8, 0.0F, -0.3927F, 0.0F);
        cube_r8.texOffs(2, 62).addBox(-1.4142F, -3.0F, -0.005F, 1.4142F, 1.0F, 0.01F, 0.0F, false);

        cube_r9 = new ModelRenderer(this);
        cube_r9.setPos(0.0F, 0.0F, 2.5F);
        bone.addChild(cube_r9);
        setRotationAngle(cube_r9, 0.0F, 0.0F, 0.7854F);
        cube_r9.texOffs(1, 55).addBox(-0.005F, -0.5F, -2.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        cube_r10 = new ModelRenderer(this);
        cube_r10.setPos(0.0F, 0.0F, 9.0F);
        bone.addChild(cube_r10);
        setRotationAngle(cube_r10, 1.5708F, 0.0F, 0.0F);
        cube_r10.texOffs(48, 38).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        that_thing_at_the_end_idk = new ModelRenderer(this);
        that_thing_at_the_end_idk.setPos(0.0F, 0.0F, 0.0F);
        bone.addChild(that_thing_at_the_end_idk);

        cube_r11 = new ModelRenderer(this);
        cube_r11.setPos(0.0F, 0.0F, -9.0F);
        that_thing_at_the_end_idk.addChild(cube_r11);
        setRotationAngle(cube_r11, 1.5708F, 0.0F, -0.7854F);
        cube_r11.texOffs(34, 10).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, 0.0F, false);

        cube_r12 = new ModelRenderer(this);
        cube_r12.setPos(0.0F, 0.0F, -1.0F);
        that_thing_at_the_end_idk.addChild(cube_r12);
        setRotationAngle(cube_r12, 0.0F, 0.0F, -0.7854F);
        /* Restore the active detail shell. */
        cube_r12.texOffs(0, 36).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 7.0F, 0.25F, false);
        cube_r12.texOffs(16, 14).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 7.0F, 0.0F, false);

        inactiveHead = new ModelRenderer(this);
        inactiveHead.setPos(0.0F, 0.0F, -1.0F);
        that_thing_at_the_end_idk.addChild(inactiveHead);
        setRotationAngle(inactiveHead, 0.0F, 0.0F, -0.7854F);
        inactiveHead.texOffs(0, 36).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 7.0F, 0.25F, false);
        inactiveHead.texOffs(9, 50).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 7.0F, 0.0F, false);

        setRelayActiveModel(false);
    }

    public void setMountedAgainstBlock(boolean mountedAgainstBlock) {
        /* Java models cannot cull individual cube faces like JSON cullface. */
        /* Keep the relay visually identical whether the support block exists or not. */
        this.supportCap.visible = true;
        this.supportMountedFace.visible = false;
        this.supportInside.visible = true;
    }

    public void setRelayActiveModel(boolean active) {
        /* The relay now has separate active/inactive end assemblies: active: spinning powered end with the extra powered detail. */
        this.cube_r11.visible = active;
        this.cube_r12.visible = active;
        this.inactiveHead.visible = !active;
    }

    public void setupRelayAnimation(float spinAngle) {
        /* The spin angle is now owned by the tile entity, not world time. */
        this.that_thing_at_the_end_idk.zRot = spinAngle;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        bone.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
