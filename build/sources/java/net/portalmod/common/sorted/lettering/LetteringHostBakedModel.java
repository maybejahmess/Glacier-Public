package net.portalmod.common.sorted.lettering;

import com.google.common.collect.ImmutableList;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.item.DyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.data.IDynamicBakedModel;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.pipeline.BakedQuadBuilder;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.LinkedHashMap;

public class LetteringHostBakedModel implements IDynamicBakedModel {
    private static final int STATIC_QUAD_CACHE_LIMIT = 768;
    private static final long RAINBOW_BUCKET_MS = 250L;

    private static final Map<String, List<BakedQuad>> QUAD_CACHE = new LinkedHashMap<String, List<BakedQuad>>(128, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<BakedQuad>> eldest) {
            return size() > STATIC_QUAD_CACHE_LIMIT;
        }
    };

    // Texture alpha is provided by the cutout block render layer set in Glacier.clientSetup().
    private static final java.util.List<LetterPart> EMPTY_PARTS = java.util.Collections.emptyList();
    private static final IModelData DEFAULT_MODEL_DATA = new net.minecraftforge.client.model.data.ModelDataMap.Builder()
            .withInitial(LetteringHostTileEntity.LETTERING_PARTS_PROPERTY, EMPTY_PARTS)
            .build();

    private static final String[] TEXTURE_IDS = new String[] {
            "a",
            "b",
            "c",
            "d",
            "e",
            "f",
            "g",
            "h",
            "i",
            "j",
            "k",
            "l",
            "m",
            "n",
            "o",
            "p",
            "q",
            "r",
            "s",
            "t",
            "u",
            "v",
            "w",
            "x",
            "y",
            "z",
            "lowercase_a",
            "lowercase_b",
            "lowercase_c",
            "lowercase_d",
            "lowercase_e",
            "lowercase_f",
            "lowercase_g",
            "lowercase_h",
            "lowercase_i",
            "lowercase_j",
            "lowercase_k",
            "lowercase_l",
            "lowercase_m",
            "lowercase_n",
            "lowercase_o",
            "lowercase_p",
            "lowercase_q",
            "lowercase_r",
            "lowercase_s",
            "lowercase_t",
            "lowercase_u",
            "lowercase_v",
            "lowercase_w",
            "lowercase_x",
            "lowercase_y",
            "lowercase_z",
            "0",
            "1",
            "2",
            "3",
            "4",
            "5",
            "6",
            "7",
            "8",
            "9",
            "exclamation",
            "question",
            "full_stop",
            "comma",
            "addition",
            "subtract",
            "equal",
            "underscore",
            "middlescore",
            "upperscore",
            "hashtag",
            "left_bracket",
            "right_bracket",
            "left_paranthesis",
            "right_paranthesis",
            "less_than",
            "greater_than",
            "bar",
            "colon",
            "semicolon",
            "slash",
            "backward_slash",
            "left_brace",
            "right_brace",
            "apostrophe",
            "quotation",
            "pixel",
            "brighter_pixel",
            "darker_pixel"
    };

    public static List<ResourceLocation> getAllTextures() {
        List<ResourceLocation> textures = new ArrayList<>();
        for (String id : TEXTURE_IDS) {
            textures.add(textureLocation(id));
        }
        return textures;
    }

    private static ResourceLocation textureLocation(String id) {
        return new ResourceLocation("glacier", "block/lettering/lettering_" + id);
    }

    @Nonnull
    @Override
    public IModelData getModelData(@Nonnull IBlockDisplayReader world, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nonnull IModelData tileData) {
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof LetteringHostTileEntity) {
            return te.getModelData();
        }
        return DEFAULT_MODEL_DATA;
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @Nonnull Random rand, @Nonnull IModelData extraData) {
        if (side != null) {
            return Collections.emptyList();
        }

        List<LetterPart> parts = extraData.getData(LetteringHostTileEntity.LETTERING_PARTS_PROPERTY);
        if (parts == null || parts.isEmpty()) {
            return Collections.emptyList();
        }

        String cacheKey = buildQuadCacheKey(parts);
        synchronized (QUAD_CACHE) {
            List<BakedQuad> cached = QUAD_CACHE.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        List<BakedQuad> quads = new ArrayList<>(parts.size() * 2);
        for (LetterPart part : parts) {
            if (part == null || part.face == null) continue;
            if (part.face == Direction.UP || part.face == Direction.DOWN) continue;

            float minA = part.offsetX / 16.0F;
            float minB = part.offsetY / 16.0F;
            float maxA = (part.offsetX + part.scale) / 16.0F;
            float maxB = (part.offsetY + part.scale) / 16.0F;

            float[] rgb = part.isRainbow() ? rainbowRgb() : (part.customColor >= 0 ? customRgb(part.customColor) : (part.glowing ? accurateGlowRgb(part.color) : accurateDyeRgb(part.color)));
            TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(AtlasTexture.LOCATION_BLOCKS)
                    .apply(textureLocation(part.letterId));

            addLetterFace(quads, part.face, minA, minB, maxA, maxB, sprite, rgb[0], rgb[1], rgb[2], part.glowing);
        }

        List<BakedQuad> immutableQuads = Collections.unmodifiableList(quads);
        synchronized (QUAD_CACHE) {
            QUAD_CACHE.put(cacheKey, immutableQuads);
        }

        return immutableQuads;
    }

    private static String buildQuadCacheKey(List<LetterPart> parts) {
        StringBuilder builder = new StringBuilder(parts.size() * 48);
        builder.append("rb=").append(System.currentTimeMillis() / RAINBOW_BUCKET_MS).append(';');

        for (LetterPart part : parts) {
            if (part == null) {
                builder.append("null|");
                continue;
            }

            builder.append(part.letterId).append(',')
                    .append(part.color == null ? "white" : part.color.getName()).append(',')
                    .append(part.customColor).append(',')
                    .append(part.glowing ? 1 : 0).append(',')
                    .append(part.isRainbow() ? 1 : 0).append(',')
                    .append(part.scale).append(',')
                    .append(part.offsetX).append(',')
                    .append(part.offsetY).append(',')
                    .append(part.face == null ? -1 : part.face.ordinal()).append(',')
                    .append(part.rotation == null ? -1 : part.rotation.ordinal()).append('|');
        }

        return builder.toString();
    }

    private static void addLetterFace(List<BakedQuad> quads, Direction face,
                                      float minA, float minB, float maxA, float maxB,
                                      TextureAtlasSprite sprite, float r, float g, float b, boolean glowing) {
        final float d = 0.001F;
        final float u = 0.999F;

        switch (face) {
            case SOUTH:
                // Preserve the wall orientation from the existing lettering renderer.
                addDoubleSidedQuad(quads, sprite,
                        maxA, minB, u,
                        minA, minB, u,
                        minA, maxB, u,
                        maxA, maxB, u,
                        r, g, b, glowing);
                break;
            case NORTH:
                addDoubleSidedQuad(quads, sprite,
                        minA, minB, d,
                        maxA, minB, d,
                        maxA, maxB, d,
                        minA, maxB, d,
                        r, g, b, glowing);
                break;
            case EAST:
                addDoubleSidedQuad(quads, sprite,
                        u, minB, minA,
                        u, minB, maxA,
                        u, maxB, maxA,
                        u, maxB, minA,
                        r, g, b, glowing);
                break;
            case WEST:
                addDoubleSidedQuad(quads, sprite,
                        d, minB, maxA,
                        d, minB, minA,
                        d, maxB, minA,
                        d, maxB, maxA,
                        r, g, b, glowing);
                break;
            default:
                break;
        }
    }

    private static void addDoubleSidedQuad(List<BakedQuad> quads, TextureAtlasSprite sprite,
                                           float x1, float y1, float z1,
                                           float x2, float y2, float z2,
                                           float x3, float y3, float z3,
                                           float x4, float y4, float z4,
                                           float r, float g, float b, boolean glowing) {
        quads.add(createQuad(sprite, r, g, b, glowing,
                v(x1, y1, z1), v(x2, y2, z2), v(x3, y3, z3), v(x4, y4, z4)));
        quads.add(createQuad(sprite, r, g, b, glowing,
                v(x4, y4, z4), v(x3, y3, z3), v(x2, y2, z2), v(x1, y1, z1)));
    }

    private static Vector3d v(float x, float y, float z) {
        return new Vector3d(x, y, z);
    }

    private static BakedQuad createQuad(TextureAtlasSprite sprite, float r, float g, float b, boolean glowing,
                                        Vector3d v1, Vector3d v2, Vector3d v3, Vector3d v4) {
        Vector3d normal = v3.subtract(v2).cross(v1.subtract(v2)).normalize();
        BakedQuadBuilder builder = new BakedQuadBuilder(sprite);
        builder.setQuadOrientation(Direction.getNearest(normal.x, normal.y, normal.z));
        builder.setApplyDiffuseLighting(!glowing);

        putVertex(builder, normal, v1, 0, sprite.getHeight(), sprite, r, g, b, glowing);
        putVertex(builder, normal, v2, sprite.getWidth(), sprite.getHeight(), sprite, r, g, b, glowing);
        putVertex(builder, normal, v3, sprite.getWidth(), 0, sprite, r, g, b, glowing);
        putVertex(builder, normal, v4, 0, 0, sprite, r, g, b, glowing);

        return builder.build();
    }

    private static void putVertex(BakedQuadBuilder builder, Vector3d normal, Vector3d pos,
                                  float u, float v, TextureAtlasSprite sprite, float r, float g, float b, boolean glowing) {
        ImmutableList<VertexFormatElement> elements = builder.getVertexFormat().getElements().asList();
        for (int i = 0; i < elements.size(); i++) {
            VertexFormatElement e = elements.get(i);
            switch (e.getUsage()) {
                case POSITION:
                    builder.put(i, (float) pos.x, (float) pos.y, (float) pos.z, 1.0F);
                    break;
                case COLOR:
                    builder.put(i, r, g, b, 1.0F);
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
    private static float[] rainbowRgb() {
        // Smooth saturated rainbow only: no gray, black, or white.
        final long cycleMs = 12000L;
        long now = System.currentTimeMillis();
        float hue = (now % cycleMs) / (float) cycleMs;
        int rgb = java.awt.Color.HSBtoRGB(hue, 0.92F, 1.0F);
        return customRgb(rgb & 0xFFFFFF);
    }

    private static float[] customRgb(int color) {
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        return rgb(r, g, b);
    }

    private static float[] accurateDyeRgb(DyeColor color) {
        if (color == null) color = DyeColor.WHITE;
        switch (color) {
            case WHITE: return rgb(249, 255, 254);
            case ORANGE: return rgb(249, 128, 29);
            case MAGENTA: return rgb(199, 78, 189);
            case LIGHT_BLUE: return rgb(58, 179, 218);
            case YELLOW: return rgb(254, 216, 61);
            case LIME: return rgb(128, 199, 31);
            case PINK: return rgb(243, 139, 170);
            case GRAY: return rgb(71, 79, 82);
            case LIGHT_GRAY: return rgb(157, 157, 151);
            case CYAN: return rgb(22, 156, 156);
            case PURPLE: return rgb(137, 50, 184);
            case BLUE: return rgb(60, 68, 170);
            case BROWN: return rgb(131, 84, 50);
            case GREEN: return rgb(94, 124, 22);
            case RED: return rgb(176, 46, 38);
            case BLACK: return rgb(29, 29, 33);
            default: return rgb(249, 255, 254);
        }
    }
    private static float[] accurateGlowRgb(DyeColor color) {
        // Glowstone only enables fullbright rendering.
        return accurateDyeRgb(color);
    }


    private static float[] rgb(int r, int g, int b) {
        return new float[] {r / 255.0F, g / 255.0F, b / 255.0F};
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return Minecraft.getInstance().getTextureAtlas(AtlasTexture.LOCATION_BLOCKS).apply(textureLocation("a"));
    }

    @Override
    public TextureAtlasSprite getParticleTexture(@Nonnull IModelData data) {
        return getParticleIcon();
    }

    @Override
    public ItemOverrideList getOverrides() {
        return ItemOverrideList.EMPTY;
    }
}
