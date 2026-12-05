package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;

public class GlassCubeRenderer extends GlacierCubeRenderer {
    private static final ResourceLocation SOLID_TEXTURE = new ResourceLocation("glacier", "textures/entity/cube/glass_cube_solid.png");

    public GlassCubeRenderer(EntityRendererManager manager) {
        super(manager, "glass_cube");
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return SOLID_TEXTURE;
    }

    @Override
    protected RenderType getRenderType(Cube cube, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(cube);
        if (bodyVisible || translucent) {
            /* Render only the Glass Cube's solid/cutout body pixels here. */
            return RenderType.entityCutoutNoCull(texture);
        }
        return glowing ? RenderType.outline(texture) : null;
    }
}
