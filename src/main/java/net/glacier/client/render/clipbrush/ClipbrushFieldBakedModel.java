package net.glacier.client.render.clipbrush;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.client.model.pipeline.BakedQuadBuilder;

import java.util.HashMap;
import java.util.Map;

/** Baked field quads whose geometry and UVs can be clipped to 1/16-block texture pixels. */
public final class ClipbrushFieldBakedModel {
    /** Exact Minecraft texture-pixel clipping used by Entrance/Exit editor holes. */
    private static final int CLIP_GRID = 16;
    private final Map<ResourceLocation, Map<Direction, BakedQuad>> bakedQuads = new HashMap<>();
    private final Map<ResourceLocation, Map<String, BakedQuad>> clippedQuads = new HashMap<>();
    private final Map<ResourceLocation, TextureAtlasSprite> bakedSprites = new HashMap<>();

    public void bakeQuadsOnce(ResourceLocation... textures) {
        for (ResourceLocation texture : textures) {
            TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(AtlasTexture.LOCATION_BLOCKS)
                    .apply(texture);

            if (this.bakedQuads.containsKey(texture) && this.bakedSprites.get(texture) == sprite) {
                continue;
            }

            Map<Direction, BakedQuad> perDirection = new HashMap<>();
            for (Direction direction : Direction.values()) {
                perDirection.put(direction, this.genQuad(direction, sprite, 0, CLIP_GRID, 0, CLIP_GRID));
            }
            this.bakedQuads.put(texture, perDirection);
            this.clippedQuads.put(texture, new HashMap<>());
            this.bakedSprites.put(texture, sprite);
        }
    }

    public BakedQuad getQuad(Direction side, ResourceLocation texture) {
        Map<Direction, BakedQuad> perDirection = this.bakedQuads.get(texture);
        return perDirection == null ? null : perDirection.get(side);
    }

    /** Returns one face clipped inside a single integer world-grid cell. */
    public BakedQuad getQuad(Direction side, ResourceLocation texture,
                             float minX, float maxX,
                             float minY, float maxY,
                             float minZ, float maxZ) {
        int firstMin;
        int firstMax;
        int secondMin;
        int secondMax;

        switch (side.getAxis()) {
            case X:
                firstMin = grid(minZ);
                firstMax = grid(maxZ);
                secondMin = grid(minY);
                secondMax = grid(maxY);
                break;
            case Y:
                firstMin = grid(minX);
                firstMax = grid(maxX);
                secondMin = grid(minZ);
                secondMax = grid(maxZ);
                break;
            case Z:
            default:
                firstMin = grid(minX);
                firstMax = grid(maxX);
                secondMin = grid(minY);
                secondMax = grid(maxY);
                break;
        }

        firstMin = clampEdge(firstMin);
        firstMax = clampEdge(firstMax);
        secondMin = clampEdge(secondMin);
        secondMax = clampEdge(secondMax);
        if (firstMax <= firstMin || secondMax <= secondMin) return null;

        if (firstMin == 0 && firstMax == CLIP_GRID && secondMin == 0 && secondMax == CLIP_GRID) {
            return getQuad(side, texture);
        }

        Map<String, BakedQuad> cache = this.clippedQuads.get(texture);
        TextureAtlasSprite sprite = this.bakedSprites.get(texture);
        if (cache == null || sprite == null) return null;

        String key = side.getSerializedName() + ':' + firstMin + ':' + firstMax + ':' + secondMin + ':' + secondMax;
        BakedQuad cached = cache.get(key);
        if (cached != null) return cached;

        BakedQuad built = this.genQuad(side, sprite, firstMin, firstMax, secondMin, secondMax);
        cache.put(key, built);
        return built;
    }

    /** 1/16-block clipping matches one Minecraft texture pixel exactly. */
    private static int grid(float value) {
        return Math.round(value * CLIP_GRID);
    }

    private static int clampEdge(int value) {
        return Math.max(0, Math.min(CLIP_GRID, value));
    }

    private void putVertex(BakedQuadBuilder builder, Vector3d normal,
                           double x, double y, double z, float u, float v,
                           TextureAtlasSprite sprite, float r, float g, float b) {
        ImmutableList<VertexFormatElement> elements = builder.getVertexFormat().getElements().asList();
        for (int j = 0; j < elements.size(); j++) {
            VertexFormatElement e = elements.get(j);
            switch (e.getUsage()) {
                case POSITION:
                    builder.put(j, (float) x, (float) y, (float) z, 1.0F);
                    break;
                case COLOR:
                    builder.put(j, r, g, b, 1.0F);
                    break;
                case UV:
                    switch (e.getIndex()) {
                        case 0:
                            builder.put(j, sprite.getU(u), sprite.getV(v));
                            break;
                        case 2:
                            builder.put(j, (short) 0, (short) 0);
                            break;
                        default:
                            builder.put(j);
                            break;
                    }
                    break;
                case NORMAL:
                    builder.put(j, (float) normal.x, (float) normal.y, (float) normal.z);
                    break;
                default:
                    builder.put(j);
                    break;
            }
        }
    }

    private BakedQuad createQuad(Vector3d v1, Vector3d v2, Vector3d v3, Vector3d v4,
                                 TextureAtlasSprite sprite,
                                 float u1, float v1Uv,
                                 float u2, float v2Uv,
                                 float u3, float v3Uv,
                                 float u4, float v4Uv) {
        Vector3d normal = v3.subtract(v2).cross(v1.subtract(v2)).normalize();

        BakedQuadBuilder builder = new BakedQuadBuilder(sprite);
        builder.setQuadOrientation(Direction.getNearest(normal.x, normal.y, normal.z));
        this.putVertex(builder, normal, v1.x, v1.y, v1.z, u1, v1Uv, sprite, 1.0F, 1.0F, 1.0F);
        this.putVertex(builder, normal, v2.x, v2.y, v2.z, u2, v2Uv, sprite, 1.0F, 1.0F, 1.0F);
        this.putVertex(builder, normal, v3.x, v3.y, v3.z, u3, v3Uv, sprite, 1.0F, 1.0F, 1.0F);
        this.putVertex(builder, normal, v4.x, v4.y, v4.z, u4, v4Uv, sprite, 1.0F, 1.0F, 1.0F);
        return builder.build();
    }

    private Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    /** First/second are CLIP_GRID edges on the two tangent axes for the selected face. */
    private BakedQuad genQuad(Direction side, TextureAtlasSprite sprite,
                              int firstMinQ, int firstMaxQ, int secondMinQ, int secondMaxQ) {
        double l = -0.001D;
        double r = 1.001D;
        float firstMin = firstMinQ / (float)CLIP_GRID;
        float firstMax = firstMaxQ / (float)CLIP_GRID;
        float secondMin = secondMinQ / (float)CLIP_GRID;
        float secondMax = secondMaxQ / (float)CLIP_GRID;
        float tw = sprite.getWidth();
        float th = sprite.getHeight();

        switch (side) {
            case UP: {
                float x0 = firstMin, x1 = firstMax, z0 = secondMin, z1 = secondMax;
                return this.createQuad(
                        v(x0, r, z0), v(x0, r, z1), v(x1, r, z1), v(x1, r, z0), sprite,
                        x0 * tw, z0 * th,
                        x0 * tw, z1 * th,
                        x1 * tw, z1 * th,
                        x1 * tw, z0 * th);
            }
            case DOWN: {
                float x0 = firstMin, x1 = firstMax, z0 = secondMin, z1 = secondMax;
                return this.createQuad(
                        v(x0, l, z1), v(x0, l, z0), v(x1, l, z0), v(x1, l, z1), sprite,
                        x0 * tw, (1.0F - z1) * th,
                        x0 * tw, (1.0F - z0) * th,
                        x1 * tw, (1.0F - z0) * th,
                        x1 * tw, (1.0F - z1) * th);
            }
            case EAST: {
                float z0 = firstMin, z1 = firstMax, y0 = secondMin, y1 = secondMax;
                return this.createQuad(
                        v(r, y1, z1), v(r, y0, z1), v(r, y0, z0), v(r, y1, z0), sprite,
                        (1.0F - z1) * tw, (1.0F - y1) * th,
                        (1.0F - z1) * tw, (1.0F - y0) * th,
                        (1.0F - z0) * tw, (1.0F - y0) * th,
                        (1.0F - z0) * tw, (1.0F - y1) * th);
            }
            case WEST: {
                float z0 = firstMin, z1 = firstMax, y0 = secondMin, y1 = secondMax;
                return this.createQuad(
                        v(l, y1, z0), v(l, y0, z0), v(l, y0, z1), v(l, y1, z1), sprite,
                        z0 * tw, (1.0F - y1) * th,
                        z0 * tw, (1.0F - y0) * th,
                        z1 * tw, (1.0F - y0) * th,
                        z1 * tw, (1.0F - y1) * th);
            }
            case NORTH: {
                float x0 = firstMin, x1 = firstMax, y0 = secondMin, y1 = secondMax;
                return this.createQuad(
                        v(x1, y1, l), v(x1, y0, l), v(x0, y0, l), v(x0, y1, l), sprite,
                        (1.0F - x1) * tw, (1.0F - y1) * th,
                        (1.0F - x1) * tw, (1.0F - y0) * th,
                        (1.0F - x0) * tw, (1.0F - y0) * th,
                        (1.0F - x0) * tw, (1.0F - y1) * th);
            }
            case SOUTH: {
                float x0 = firstMin, x1 = firstMax, y0 = secondMin, y1 = secondMax;
                return this.createQuad(
                        v(x0, y1, r), v(x0, y0, r), v(x1, y0, r), v(x1, y1, r), sprite,
                        x0 * tw, (1.0F - y1) * th,
                        x0 * tw, (1.0F - y0) * th,
                        x1 * tw, (1.0F - y0) * th,
                        x1 * tw, (1.0F - y1) * th);
            }
            default:
                throw new IllegalArgumentException("Unsupported field face: " + side);
        }
    }
}
