package net.glacier.client.render.trigger;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.model.pipeline.BakedQuadBuilder;

import java.util.HashMap;
import java.util.Map;

/** Dynamic screen overlay used when a PortalMod Trigger is in Glacier's portal-only detection mode. */
public final class TriggerPortalScreenBakedModel {
    private static final float SCREEN_WEST_X = 5.95F / 16.0F - 0.0015F;
    private static final float SCREEN_EAST_X = 10.05F / 16.0F + 0.0015F;
    private static final float SCREEN_MIN_Y = 5.0F / 16.0F;
    private static final float SCREEN_MAX_Y = 13.0F / 16.0F;
    private static final float SCREEN_MIN_Z = 3.0F / 16.0F;
    private static final float SCREEN_MAX_Z = 13.0F / 16.0F;

    private final Map<ResourceLocation, ScreenQuads> cache = new HashMap<>();
    private final Map<ResourceLocation, TextureAtlasSprite> sprites = new HashMap<>();

    public void render(ResourceLocation texture, Direction.Axis axis, MatrixStack stack,
                       IRenderTypeBuffer buffer, int light, int overlay) {
        ScreenQuads quads = this.getOrBake(texture);
        if (quads == null) return;

        stack.pushPose();
        if (axis == Direction.Axis.Z) {
            stack.translate(0.5D, 0.0D, 0.5D);
            stack.mulPose(Vector3f.YP.rotationDegrees(90.0F));
            stack.translate(-0.5D, 0.0D, -0.5D);
        }

        buffer.getBuffer(RenderType.cutout()).putBulkData(stack.last(), quads.east,
                1.0F, 1.0F, 1.0F, light, overlay);
        buffer.getBuffer(RenderType.cutout()).putBulkData(stack.last(), quads.west,
                1.0F, 1.0F, 1.0F, light, overlay);
        stack.popPose();
    }

    private ScreenQuads getOrBake(ResourceLocation texture) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(AtlasTexture.LOCATION_BLOCKS)
                .apply(texture);
        if (sprite == null) return null;

        ScreenQuads cached = this.cache.get(texture);
        if (cached != null && this.sprites.get(texture) == sprite) return cached;

        ScreenQuads built = new ScreenQuads(this.makeEast(sprite), this.makeWest(sprite));
        this.cache.put(texture, built);
        this.sprites.put(texture, sprite);
        return built;
    }

    private BakedQuad makeEast(TextureAtlasSprite sprite) {
        return this.createQuad(
                v(SCREEN_EAST_X, SCREEN_MAX_Y, SCREEN_MAX_Z),
                v(SCREEN_EAST_X, SCREEN_MIN_Y, SCREEN_MAX_Z),
                v(SCREEN_EAST_X, SCREEN_MIN_Y, SCREEN_MIN_Z),
                v(SCREEN_EAST_X, SCREEN_MAX_Y, SCREEN_MIN_Z),
                sprite,
                1.0F, 1.0F,
                1.0F, 9.0F,
                11.0F, 9.0F,
                11.0F, 1.0F);
    }

    private BakedQuad makeWest(TextureAtlasSprite sprite) {
        return this.createQuad(
                v(SCREEN_WEST_X, SCREEN_MAX_Y, SCREEN_MIN_Z),
                v(SCREEN_WEST_X, SCREEN_MIN_Y, SCREEN_MIN_Z),
                v(SCREEN_WEST_X, SCREEN_MIN_Y, SCREEN_MAX_Z),
                v(SCREEN_WEST_X, SCREEN_MAX_Y, SCREEN_MAX_Z),
                sprite,
                1.0F, 1.0F,
                1.0F, 9.0F,
                11.0F, 9.0F,
                11.0F, 1.0F);
    }

    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    private BakedQuad createQuad(Vector3d v1, Vector3d v2, Vector3d v3, Vector3d v4,
                                 TextureAtlasSprite sprite,
                                 float u1, float vv1,
                                 float u2, float vv2,
                                 float u3, float vv3,
                                 float u4, float vv4) {
        Vector3d normal = v3.subtract(v2).cross(v1.subtract(v2)).normalize();
        BakedQuadBuilder builder = new BakedQuadBuilder(sprite);
        builder.setQuadOrientation(Direction.getNearest(normal.x, normal.y, normal.z));
        this.putVertex(builder, normal, v1, u1, vv1, sprite);
        this.putVertex(builder, normal, v2, u2, vv2, sprite);
        this.putVertex(builder, normal, v3, u3, vv3, sprite);
        this.putVertex(builder, normal, v4, u4, vv4, sprite);
        return builder.build();
    }

    private void putVertex(BakedQuadBuilder builder, Vector3d normal, Vector3d pos,
                           float u, float v, TextureAtlasSprite sprite) {
        ImmutableList<VertexFormatElement> elements = builder.getVertexFormat().getElements().asList();
        for (int i = 0; i < elements.size(); i++) {
            VertexFormatElement e = elements.get(i);
            switch (e.getUsage()) {
                case POSITION:
                    builder.put(i, (float) pos.x, (float) pos.y, (float) pos.z, 1.0F);
                    break;
                case COLOR:
                    builder.put(i, 1.0F, 1.0F, 1.0F, 1.0F);
                    break;
                case UV:
                    if (e.getIndex() == 0) {
                        builder.put(i, sprite.getU(u), sprite.getV(v));
                    } else if (e.getIndex() == 2) {
                        builder.put(i, (short) 0, (short) 0);
                    } else {
                        builder.put(i);
                    }
                    break;
                case NORMAL:
                    builder.put(i, (float) normal.x, (float) normal.y, (float) normal.z);
                    break;
                default:
                    builder.put(i);
                    break;
            }
        }
    }

    private static final class ScreenQuads {
        private final BakedQuad east;
        private final BakedQuad west;

        private ScreenQuads(BakedQuad east, BakedQuad west) {
            this.east = east;
            this.west = west;
        }
    }
}
