package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class SmallCubeRenderer extends GlacierCubeRenderer {
    public SmallCubeRenderer(EntityRendererManager manager) {
        super(manager, "small_cube", 0.5F);
    }
}
