package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class DirtyResizeCubeRenderer extends GlacierCubeRenderer {
    public DirtyResizeCubeRenderer(EntityRendererManager manager) {
        super(manager, "dirty_resize_cube", 1.0F);
    }
}
