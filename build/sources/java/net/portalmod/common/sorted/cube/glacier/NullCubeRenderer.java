package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class NullCubeRenderer extends GlacierCubeRenderer {
    public NullCubeRenderer(EntityRendererManager manager) {
        super(manager, "null_cube");
    }
}
