package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

/** Uses the normal Redirection Cube render transform/model path, but reads from a duplicated texture id so the art can be recolored independently later. */
public class ThermalHyperfluidRedirectionCubeRenderer extends RedirectionCubeRenderer {
    public ThermalHyperfluidRedirectionCubeRenderer(EntityRendererManager manager) {
        super(manager, "hyperfluid_redirection_cube");
    }
}
