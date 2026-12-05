package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class QuarterCubeRenderer extends GlacierCubeRenderer {
    public QuarterCubeRenderer(EntityRendererManager manager) {
        super(manager, "storage_cube", 0.25F);
    }
}
