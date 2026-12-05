package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class MediumCubeRenderer extends GlacierCubeRenderer {
    public MediumCubeRenderer(EntityRendererManager manager) {
        super(manager, "medium_cube", 1.5F);
    }
}
