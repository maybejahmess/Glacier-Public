package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;

public class WireMeshCubeRenderer extends GlacierCubeRenderer {
    public WireMeshCubeRenderer(EntityRendererManager manager) {
        this(manager, "wire_mesh_cube");
    }

    protected WireMeshCubeRenderer(EntityRendererManager manager, String cubeId) {
        super(manager, cubeId);
    }

    @Override
    protected RenderType getRenderType(Cube cube, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(cube);
        if (bodyVisible || translucent) {
            /* Wire Mesh Cube did not need the + Glass Cube render-layer experiments. */
            return RenderType.entityTranslucent(texture);
        }
        return glowing ? RenderType.outline(texture) : null;
    }
}
