package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.GravityRenderCompat;
import net.glacier.compat.GravityModCompat;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeRenderer;

public class GlacierCubeRenderer extends CubeRenderer {
    private final ResourceLocation texture;
    private final float scale;

    public GlacierCubeRenderer(EntityRendererManager manager, String cubeId) {
        this(manager, cubeId, 1.0F);
    }

    public GlacierCubeRenderer(EntityRendererManager manager, String cubeId, float scale) {
        super(manager);
        this.texture = new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + ".png");
        this.scale = scale;

        // PortalMod's normal CubeRenderer uses a 0.5 block shadow radius.
        this.shadowRadius = 0.5F * Math.max(0.0F, scale);

        if ("glass_cube".equals(cubeId) || "reflective_glass_cube".equals(cubeId) || cubeId.endsWith("_stained_glass_cube")) {
            /* Glass Cube needs its solid/cutout pixels and translucent pane pixels rendered separately. */
            ResourceLocation glassOnlyTexture = new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_glass.png");
            this.addLayer(new GlassCubeGlassLayer<>(this, glassOnlyTexture));
            this.addLayer(new GlassCubeInteriorLayer<>(this, glassOnlyTexture));
        }
        this.addLayer(new GlacierCubeEmptyGlowLayer<>(this, cubeId));
    }

    @Override
    protected void setupRotations(Cube cube, MatrixStack matrixStack,
                                  float ageInTicks, float rotationYaw, float partialTicks) {
        if (cube instanceof AbstractResizeCube
                && GravityModCompat.isCubePhysicsControlling(cube)
                && GravityRenderCompat.applyCubePhysicsOrientation(cube, partialTicks, matrixStack)) {
            // Do not call LivingRenderer's setupRotations: Gravity Mod also hooks that
            // generic path around Entity#position (the feet/base anchor). The resize cube
            // must rotate around the same rigid-body center used by its model collision.
            return;
        }
        super.setupRotations(cube, matrixStack, ageInTicks, rotationYaw, partialTicks);
    }

    @Override
    protected void scale(Cube cube, MatrixStack matrixStack, float partialTicks) {
        matrixStack.scale(this.scale, this.scale, this.scale);
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return texture;
    }
}
