package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;

/** Uses the same split render process as GlassCubeRenderer: solid/cutout body first, translucent glass pane layers from GlacierCubeRenderer second. */
public class StainedGlassCubeRenderer extends GlacierCubeRenderer {
    private final ResourceLocation solidTexture;

    public StainedGlassCubeRenderer(EntityRendererManager manager, String cubeId) {
        super(manager, cubeId);
        this.solidTexture = new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_solid.png");
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return this.solidTexture;
    }

    @Override
    protected RenderType getRenderType(Cube cube, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(cube);
        if (bodyVisible || translucent) {
            return RenderType.entityCutoutNoCull(texture);
        }
        return glowing ? RenderType.outline(texture) : null;
    }
}
