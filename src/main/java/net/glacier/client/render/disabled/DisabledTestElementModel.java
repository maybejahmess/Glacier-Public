package net.glacier.client.render.disabled;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.data.IDynamicBakedModel;
import net.minecraftforge.client.model.data.IModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Runtime texture substitution for PortalMod test elements with Glacier's Ice Pick Disabled state. */
public final class DisabledTestElementModel implements IDynamicBakedModel {
    private static final String GLACIER_DISABLED_PREFIX = "block/disabled/";

    private final IBakedModel delegate;
    private final String kind;
    private Map<TextureAtlasSprite, TextureAtlasSprite> spriteMap;

    private static volatile boolean accessorsResolved;
    private static Method verticesAccessor;
    private static Method spriteAccessor;
    private static Method tintAccessor;
    private static Method directionAccessor;
    private static Method shadeAccessor;

    public DisabledTestElementModel(IBakedModel delegate, String kind) {
        this.delegate = delegate;
        this.kind = kind == null ? "" : kind;
    }

    public static boolean supportsModelPath(String path) {
        if (path == null) return false;
        switch (path) {
            case "super_button":
            case "standing_button":
            case "cube_dropper":
            case "antline_encoder":
            case "antline_decoder":
            case "antline_indicator":
            case "antline_timer":
            case "chamber_door":
                return true;
            default:
                return false;
        }
    }

    /** Sprites used directly by this wrapper must be stitched even without model JSON references. */
    public static List<ResourceLocation> requiredSprites() {
        List<ResourceLocation> sprites = new ArrayList<>();
        for (String name : new String[] {
                "super_button_bottom_2_disabled",
                "super_button_corner_1_disabled",
                "super_button_corner_2_disabled",
                "super_button_top_disabled",
                "standing_button_disabled",
                "standing_button_cover_disabled",
                "cube_dropper_ring_left_disabled",
                "cube_dropper_ring_right_disabled",
                "antline_encoder_disabled",
                "antline_decoder_disabled",
                "antline_indicator_disabled",
                "antline_indicator_reversed_off",
                "antline_timer_off",
                "chamber_door_bottom_sign",
                "chamber_door_middle_bottom_sign_disabled",
                "chamber_door_middle_top_sign_disabled",
                "chamber_door_side_bottom_sign_disabled",
                "chamber_door_side_top_sign_disabled"
        }) {
            sprites.add(new ResourceLocation("glacier", GLACIER_DISABLED_PREFIX + name));
        }
        return Collections.unmodifiableList(sprites);
    }

    @Nonnull
    @Override
    public IModelData getModelData(@Nonnull IBlockDisplayReader world, @Nonnull BlockPos pos,
                                   @Nonnull BlockState state, @Nonnull IModelData tileData) {
        if (this.delegate instanceof IDynamicBakedModel) {
            return ((IDynamicBakedModel)this.delegate).getModelData(world, pos, state, tileData);
        }
        return tileData;
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @Nonnull Random rand, @Nonnull IModelData extraData) {
        List<BakedQuad> base = this.delegate.getQuads(state, side, rand, extraData);
        if (state == null || !TestElementDisableConfiguration.isVisuallyDisabled(state) || base.isEmpty()) return base;

        Map<TextureAtlasSprite, TextureAtlasSprite> replacements = replacements();
        if (replacements.isEmpty()) return base;

        List<BakedQuad> out = null;
        for (int i = 0; i < base.size(); i++) {
            BakedQuad original = base.get(i);
            TextureAtlasSprite oldSprite = getSprite(original);
            TextureAtlasSprite replacement = oldSprite == null ? null : replacements.get(oldSprite);
            if (replacement == null || replacement == oldSprite) {
                if (out != null) out.add(original);
                continue;
            }
            BakedQuad changed = retexture(original, oldSprite, replacement);
            if (out == null) {
                out = new ArrayList<>(base.size());
                for (int j = 0; j < i; j++) out.add(base.get(j));
            }
            out.add(changed == null ? original : changed);
        }
        return out == null ? base : out;
    }

    private Map<TextureAtlasSprite, TextureAtlasSprite> replacements() {
        if (this.spriteMap != null) return this.spriteMap;
        Map<ResourceLocation, ResourceLocation> names = new LinkedHashMap<>();

        switch (this.kind) {
            case "super_button":
                map(names, "super_button_corner_1", "super_button_corner_1_disabled");
                map(names, "super_button_corner_1_active", "super_button_corner_1_disabled");
                map(names, "super_button_corner_2", "super_button_corner_2_disabled");
                map(names, "super_button_corner_2_active", "super_button_corner_2_disabled");
                map(names, "super_button_bottom_2", "super_button_bottom_2_disabled");
                map(names, "super_button_bottom_2_active", "super_button_bottom_2_disabled");
                map(names, "super_button_top_normal", "super_button_top_disabled");
                map(names, "super_button_top_persistent", "super_button_top_disabled");
                map(names, "super_button_top_toggle", "super_button_top_disabled");
                break;
            case "standing_button":
                map(names, "standing_button_off", "standing_button_disabled");
                map(names, "standing_button_on", "standing_button_disabled");
                map(names, "standing_button_cover_normal", "standing_button_cover_disabled");
                map(names, "standing_button_cover_persistent", "standing_button_cover_disabled");
                map(names, "standing_button_cover_toggle", "standing_button_cover_disabled");
                break;
            case "cube_dropper":
                map(names, "cube_dropper_ring_left", "cube_dropper_ring_left_disabled");
                map(names, "cube_dropper_ring_left_active", "cube_dropper_ring_left_disabled");
                map(names, "cube_dropper_ring_right", "cube_dropper_ring_right_disabled");
                map(names, "cube_dropper_ring_right_active", "cube_dropper_ring_right_disabled");
                break;
            case "antline_encoder":
                map(names, "antline_encoder_off", "antline_encoder_disabled");
                map(names, "antline_encoder_on", "antline_encoder_disabled");
                break;
            case "antline_decoder":
                map(names, "antline_decoder_off", "antline_decoder_disabled");
                map(names, "antline_decoder_on", "antline_decoder_disabled");
                break;
            case "antline_indicator":
                map(names, "antline_indicator_off", "antline_indicator_disabled");
                map(names, "antline_indicator_on", "antline_indicator_disabled");
                map(names, "antline_indicator_reversed_off", "antline_indicator_reversed_off");
                map(names, "antline_indicator_reversed_on", "antline_indicator_reversed_off");
                break;
            case "antline_timer":
                map(names, "antline_timer_off", "antline_timer_off");
                map(names, "antline_timer_reversed_off", "antline_timer_off");
                for (int i = 0; i <= 10; i++) {
                    map(names, "antline_timer_" + i, "antline_timer_off");
                }
                for (int i = 0; i <= 8; i++) {
                    map(names, "antline_timer_reversed_" + i, "antline_timer_off");
                }
                break;
            case "chamber_door":
                map(names, "chamber_door_bottom_sign", "chamber_door_bottom_sign");
                map(names, "chamber_door_middle_bottom_sign", "chamber_door_middle_bottom_sign_disabled");
                map(names, "chamber_door_middle_top_sign", "chamber_door_middle_top_sign_disabled");
                map(names, "chamber_door_side_bottom_sign", "chamber_door_side_bottom_sign_disabled");
                map(names, "chamber_door_side_top_sign", "chamber_door_side_top_sign_disabled");
                break;
            default:
                break;
        }

        IdentityHashMap<TextureAtlasSprite, TextureAtlasSprite> built = new IdentityHashMap<>();
        java.util.function.Function<ResourceLocation, TextureAtlasSprite> atlas =
                Minecraft.getInstance().getTextureAtlas(AtlasTexture.LOCATION_BLOCKS);
        for (Map.Entry<ResourceLocation, ResourceLocation> entry : names.entrySet()) {
            TextureAtlasSprite from = atlas.apply(entry.getKey());
            TextureAtlasSprite to = atlas.apply(entry.getValue());
            if (from != null && to != null) built.put(from, to);
        }
        this.spriteMap = built;
        return this.spriteMap;
    }

    private static void map(Map<ResourceLocation, ResourceLocation> map, String portalTexture, String disabledTexture) {
        map.put(new ResourceLocation("portalmod", "block/" + portalTexture),
                new ResourceLocation("glacier", GLACIER_DISABLED_PREFIX + disabledTexture));
    }

    @Nullable
    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite oldSprite, TextureAtlasSprite newSprite) {
        resolveAccessors();
        if (verticesAccessor == null || tintAccessor == null || directionAccessor == null) return null;
        try {
            int[] original = (int[])verticesAccessor.invoke(quad);
            if (original == null || original.length < 24 || original.length % 4 != 0) return null;
            int[] data = original.clone();
            int stride = data.length / 4;
            if (stride < 6) return null;

            float oldU0 = oldSprite.getU(0.0D);
            float oldU1 = oldSprite.getU(16.0D);
            float oldV0 = oldSprite.getV(0.0D);
            float oldV1 = oldSprite.getV(16.0D);
            float du = oldU1 - oldU0;
            float dv = oldV1 - oldV0;
            if (Math.abs(du) < 1.0E-8F || Math.abs(dv) < 1.0E-8F) return null;

            for (int vertex = 0; vertex < 4; vertex++) {
                int base = vertex * stride;
                float u = Float.intBitsToFloat(data[base + 4]);
                float v = Float.intBitsToFloat(data[base + 5]);
                double pixelU = ((u - oldU0) / du) * 16.0D;
                double pixelV = ((v - oldV0) / dv) * 16.0D;
                data[base + 4] = Float.floatToRawIntBits(newSprite.getU(pixelU));
                data[base + 5] = Float.floatToRawIntBits(newSprite.getV(pixelV));
            }

            int tint = ((Number)tintAccessor.invoke(quad)).intValue();
            Direction direction = (Direction)directionAccessor.invoke(quad);
            boolean shade = true;
            if (shadeAccessor != null) {
                Object value = shadeAccessor.invoke(quad);
                if (value instanceof Boolean) shade = (Boolean)value;
            }
            return new BakedQuad(data, tint, direction, newSprite, shade);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    @Nullable
    private static TextureAtlasSprite getSprite(BakedQuad quad) {
        resolveAccessors();
        if (spriteAccessor == null) return null;
        try {
            Object value = spriteAccessor.invoke(quad);
            return value instanceof TextureAtlasSprite ? (TextureAtlasSprite)value : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static synchronized void resolveAccessors() {
        if (accessorsResolved) return;
        verticesAccessor = find(BakedQuad.class, "getVertices", "func_178209_a");
        spriteAccessor = find(BakedQuad.class, "getSprite", "func_187508_a");
        tintAccessor = find(BakedQuad.class, "getTintIndex", "func_178211_c");
        directionAccessor = find(BakedQuad.class, "getDirection", "func_178210_d");
        shadeAccessor = find(BakedQuad.class, "isShade", "func_239287_f_");
        accessorsResolved = true;
    }

    @Nullable
    private static Method find(Class<?> type, String... names) {
        for (String name : names) {
            try {
                Method method = type.getMethod(name);
                method.setAccessible(true);
                return method;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return null;
    }

    @Override public boolean useAmbientOcclusion() { return this.delegate.useAmbientOcclusion(); }
    @Override public boolean isGui3d() { return this.delegate.isGui3d(); }
    @Override public boolean isCustomRenderer() { return this.delegate.isCustomRenderer(); }
    @Override public boolean usesBlockLight() { return this.delegate.usesBlockLight(); }
    @Override public TextureAtlasSprite getParticleIcon() { return this.delegate.getParticleIcon(); }
    @Override public ItemCameraTransforms getTransforms() { return this.delegate.getTransforms(); }
    @Override public TextureAtlasSprite getParticleTexture(@Nonnull IModelData data) { return this.delegate.getParticleTexture(data); }
    @Override public ItemOverrideList getOverrides() { return this.delegate.getOverrides(); }
}
