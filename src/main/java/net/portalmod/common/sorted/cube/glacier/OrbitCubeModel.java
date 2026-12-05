package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.GlacierConfig;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Blockbench-authored Orbit Cube model. */
public class OrbitCubeModel extends EntityModel<Entity> {
    private final ModelRenderer planetTilt;
    private final ModelRenderer cube;
    private final ModelRenderer ringTilt;
    private final ModelRenderer ring;

    public OrbitCubeModel() {
        this.texWidth = 100;
        this.texHeight = 100;

        this.planetTilt = new ModelRenderer(this);
        this.planetTilt.setPos(0.0F, 17.5F, 0.0F);

        this.cube = new ModelRenderer(this);
        this.cube.setPos(0.0F, 0.0F, 0.0F);
        this.cube.texOffs(0, 26).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F, 0.0F, false);
        this.cube.texOffs(0, 0).addBox(-6.5F, -6.5F, -6.5F, 13.0F, 13.0F, 13.0F, 0.0F, false);
        this.planetTilt.addChild(this.cube);

        this.ringTilt = new ModelRenderer(this);
        this.ringTilt.setPos(0.0F, 17.5F, 0.0F);

        this.ring = new ModelRenderer(this);
        this.ring.setPos(0.0F, 0.0F, 0.0F);
        this.ring.texOffs(-50, 50).addBox(-25.0F, 0.0F, -25.0F, 50.0F, 0.0F, 50.0F, 0.0F, false);
        this.ringTilt.addChild(this.ring);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float mainSpin = ageInTicks * 0.015F;

        // Client configuration exposes the complete local orientation instead of a single upright/tilted switch.
        float orientationX = GlacierConfig.orbitCubeOrientationXRadians();
        float orientationY = GlacierConfig.orbitCubeOrientationYRadians();
        float orientationZ = GlacierConfig.orbitCubeOrientationZRadians();

        this.planetTilt.xRot = orientationX;
        this.planetTilt.yRot = orientationY;
        this.planetTilt.zRot = orientationZ;
        this.ringTilt.xRot = orientationX;
        this.ringTilt.yRot = orientationY;
        this.ringTilt.zRot = orientationZ;

        // Saturn behavior: the body and ring use the exact same spin around their shared local Y/polar axis.
        this.cube.xRot = 0.0F;
        this.cube.yRot = mainSpin;
        this.cube.zRot = 0.0F;
        this.ring.xRot = 0.0F;
        this.ring.yRot = mainSpin;
        this.ring.zRot = 0.0F;
    }

    public void renderPlanet(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight,
                             int packedOverlay, float red, float green, float blue, float alpha) {
        this.planetTilt.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void renderRing(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight,
                           int packedOverlay, float red, float green, float blue, float alpha) {
        this.ringTilt.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        this.renderPlanet(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        this.renderRing(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
