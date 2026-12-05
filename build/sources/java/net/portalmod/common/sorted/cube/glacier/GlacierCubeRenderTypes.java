package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

/** Glacier-only cube render types. */
public final class GlacierCubeRenderTypes extends RenderType {
    private GlacierCubeRenderTypes(String name, net.minecraft.client.renderer.vertex.VertexFormat format, int mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
        throw new UnsupportedOperationException("GlacierCubeRenderTypes only provides static factory methods");
    }

    public static RenderType itemEntityTranslucentNoCull(ResourceLocation texture) {
        TextureState textureState = new TextureState(texture, false, false);
        return create(
                "glacier_item_entity_translucent_no_cull",
                DefaultVertexFormats.NEW_ENTITY,
                7,
                256,
                true,
                true,
                State.builder()
                        .setTextureState(textureState)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        );
    }

    /** Glass-only translucent pass that does not write depth. */
    public static RenderType itemEntityTranslucentCullNoDepth(ResourceLocation texture) {
        TextureState textureState = new TextureState(texture, false, false);
        return create(
                "glacier_item_entity_translucent_cull_no_depth",
                DefaultVertexFormats.NEW_ENTITY,
                7,
                256,
                true,
                true,
                State.builder()
                        .setTextureState(textureState)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setCullState(CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        );
    }

    public static RenderType itemEntityTranslucentNoCullNoDepth(ResourceLocation texture) {
        TextureState textureState = new TextureState(texture, false, false);
        return create(
                "glacier_item_entity_translucent_no_cull_no_depth",
                DefaultVertexFormats.NEW_ENTITY,
                7,
                256,
                true,
                true,
                State.builder()
                        .setTextureState(textureState)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        );
    }
    /** Final-world translucent pass for the Orbit Cube ring. */
    public static RenderType lateWorldTranslucentNoCullNoDepth(ResourceLocation texture) {
        TextureState textureState = new TextureState(texture, false, false);
        return create(
                "glacier_late_world_translucent_no_cull_no_depth",
                DefaultVertexFormats.NEW_ENTITY,
                7,
                256,
                true,
                true,
                State.builder()
                        .setTextureState(textureState)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)
        );
    }

}
