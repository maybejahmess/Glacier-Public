package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;

/** Render the Reflective Glass Cube with the exact same split glass pipeline as the normal Glass Cube, but using the reflective cube texture set. */
public class ReflectiveGlassCubeRenderer extends GlacierCubeRenderer {
    private static final ResourceLocation SOLID_TEXTURE = new ResourceLocation("glacier", "textures/entity/cube/reflective_glass_cube_solid.png");

    public ReflectiveGlassCubeRenderer(EntityRendererManager manager) {
        super(manager, "reflective_glass_cube");
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return SOLID_TEXTURE;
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
