package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class HugeCubeRenderer extends GlacierCubeRenderer {
    public HugeCubeRenderer(EntityRendererManager manager) {
        super(manager, "huge_cube", 3.0F);
    }
}
