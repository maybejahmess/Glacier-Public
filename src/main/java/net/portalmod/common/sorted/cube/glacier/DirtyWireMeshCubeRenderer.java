package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.entity.EntityRendererManager;

public class DirtyWireMeshCubeRenderer extends WireMeshCubeRenderer {
    public DirtyWireMeshCubeRenderer(EntityRendererManager manager) {
        super(manager, "dirty_wire_mesh_cube");
    }
}
