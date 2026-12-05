package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class ResizeCubeRenderer extends GlacierCubeRenderer {
    public ResizeCubeRenderer(EntityRendererManager manager) {
        super(manager, "resize_cube", 1.0F);
    }
}
