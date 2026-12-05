package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;

public class HoppingCubeModel extends EntityModel<HoppingCube> {
    private final ModelRenderer cube;
    private final ModelRenderer spring;
    private final ModelRenderer face;
    private final ModelRenderer east;
    private final ModelRenderer north;
    private final ModelRenderer west;
    private final ModelRenderer south;
    private final ModelRenderer up;
    private final ModelRenderer down;
    private final ModelRenderer cornerDown;
    private final ModelRenderer seDown;
    private final ModelRenderer neDown;
    private final ModelRenderer nwDown;
    private final ModelRenderer swDown;
    private final ModelRenderer cornerUp;
    private final ModelRenderer seUp;
    private final ModelRenderer neUp;
    private final ModelRenderer nwUp;
    private final ModelRenderer swUp;

    public HoppingCubeModel() {
        texWidth = 70;
        texHeight = 70;

        cube = new ModelRenderer(this);
        cube.setPos(0.0F, 23.2F, 0.0F);
        cube.texOffs(0, 26).addBox(-6.0F, -12.5F, -6.0F, 12.0F, 12.0F, 12.0F, -0.7F, false);
        cube.texOffs(0, 0).addBox(-6.5F, -13.0F, -6.5F, 13.0F, 13.0F, 13.0F, -0.7F, false);

        spring = new ModelRenderer(this);
        spring.setPos(0.0F, 16.7F, 0.0F);

        face = new ModelRenderer(this);
        face.setPos(0.0F, 0.0F, 0.0F);
        spring.addChild(face);

        east = new ModelRenderer(this);
        east.setPos(-5.8F, 0.0F, 0.0F);
        setRotation(east, 0.0F, 3.1416F, 0.0F);
        face.addChild(east);
        east.texOffs(0, 53).addBox(-1.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F, 0.0F, true);
        east.texOffs(24, 56).addBox(-1.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        north = new ModelRenderer(this);
        north.setPos(0.0F, 0.0F, -5.8F);
        setRotation(north, 0.0F, 3.1416F, 0.0F);
        face.addChild(north);
        north.texOffs(6, 54).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 1.0F, 0.0F, true);
        north.texOffs(34, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 3.0F, -0.5F, true);

        west = new ModelRenderer(this);
        west.setPos(5.8F, 0.0F, 0.0F);
        setRotation(west, 0.0F, 3.1416F, 0.0F);
        face.addChild(west);
        west.texOffs(12, 53).addBox(0.0F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F, 0.0F, false);
        west.texOffs(44, 56).addBox(-2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        south = new ModelRenderer(this);
        south.setPos(0.0F, 0.0F, 5.8F);
        setRotation(south, 0.0F, 3.1416F, 0.0F);
        face.addChild(south);
        south.texOffs(18, 54).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 1.0F, 0.0F, false);
        south.texOffs(54, 55).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 3.0F, -0.5F, false);

        up = new ModelRenderer(this);
        up.setPos(0.0F, -5.8F, 0.0F);
        setRotation(up, 0.0F, 3.1416F, 0.0F);
        face.addChild(up);
        up.texOffs(0, 50).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, 0.0F, false);
        up.texOffs(24, 50).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 3.0F, 2.0F, -0.5F, true);

        down = new ModelRenderer(this);
        down.setPos(0.0F, 5.8F, 0.0F);
        setRotation(down, 0.0F, 3.1416F, 0.0F);
        face.addChild(down);
        down.texOffs(8, 50).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, 0.0F, false);
        down.texOffs(32, 50).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, -0.5F, true);

        cornerDown = new ModelRenderer(this);
        cornerDown.setPos(0.0F, 6.5F, 0.0F);
        setRotation(cornerDown, 0.0F, 0.7854F, 0.0F);
        spring.addChild(cornerDown);

        seDown = new ModelRenderer(this);
        seDown.setPos(-7.9343F, -0.6778F, 0.0F);
        setRotation(seDown, 3.1416F, 0.0F, 2.3562F);
        cornerDown.addChild(seDown);
        seDown.texOffs(0, 61).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, -0.15F, true);
        seDown.texOffs(24, 56).addBox(-1.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        neDown = new ModelRenderer(this);
        neDown.setPos(0.0F, -0.6778F, -7.9343F);
        setRotation(neDown, 2.3562F, 0.0F, 3.1416F);
        cornerDown.addChild(neDown);
        neDown.texOffs(8, 57).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F, -0.15F, true);
        neDown.texOffs(34, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 3.0F, -0.5F, true);

        nwDown = new ModelRenderer(this);
        nwDown.setPos(7.9343F, -0.6778F, 0.0F);
        setRotation(nwDown, 3.1416F, 0.0F, -2.3562F);
        cornerDown.addChild(nwDown);
        nwDown.texOffs(8, 61).addBox(0.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, -0.15F, false);
        nwDown.texOffs(44, 56).addBox(-2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        swDown = new ModelRenderer(this);
        swDown.setPos(0.0F, -0.6364F, 8.005F);
        setRotation(swDown, -2.3562F, 0.0F, 3.1416F);
        cornerDown.addChild(swDown);
        swDown.texOffs(0, 57).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F, -0.15F, false);
        swDown.texOffs(54, 55).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 3.0F, -0.5F, false);

        cornerUp = new ModelRenderer(this);
        cornerUp.setPos(0.0F, -6.5F, 0.0F);
        setRotation(cornerUp, 0.0F, 0.7854F, 0.0F);
        spring.addChild(cornerUp);

        seUp = new ModelRenderer(this);
        seUp.setPos(-7.9343F, 0.6778F, 0.0F);
        setRotation(seUp, 3.1416F, 0.0F, -2.3562F);
        cornerUp.addChild(seUp);
        seUp.texOffs(8, 61).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, -0.15F, true);
        seUp.texOffs(24, 56).addBox(-1.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        neUp = new ModelRenderer(this);
        neUp.setPos(0.0F, 0.6778F, -7.9343F);
        setRotation(neUp, -2.3562F, 0.0F, 3.1416F);
        cornerUp.addChild(neUp);
        neUp.texOffs(8, 57).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F, -0.15F, true);
        neUp.texOffs(34, 55).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 3.0F, -0.5F, true);

        nwUp = new ModelRenderer(this);
        nwUp.setPos(7.9343F, 0.6778F, 0.0F);
        setRotation(nwUp, 3.1416F, 0.0F, 2.3562F);
        cornerUp.addChild(nwUp);
        nwUp.texOffs(8, 61).addBox(0.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, -0.15F, false);
        nwUp.texOffs(44, 56).addBox(-2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, -0.5F, false);

        swUp = new ModelRenderer(this);
        swUp.setPos(0.0F, 0.6778F, 7.9343F);
        setRotation(swUp, 2.3562F, 0.0F, 3.1416F);
        cornerUp.addChild(swUp);
        swUp.texOffs(0, 57).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F, -0.15F, false);
        swUp.texOffs(54, 55).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 3.0F, -0.5F, false);
    }

    @Override
    public void setupAnim(HoppingCube entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // Static model pose.
        spring.y = 16.7F;
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder vertexBuilder, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        cube.render(matrixStack, vertexBuilder, packedLight, packedOverlay, red, green, blue, alpha);
        spring.render(matrixStack, vertexBuilder, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private void setRotation(ModelRenderer part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
