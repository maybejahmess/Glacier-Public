package net.portalmod.common.sorted.cube.glacier;

import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.item.DyeColor;
import net.minecraft.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

public final class DyeableCubeDynamicGlowTextures {
    private static final ResourceLocation BASE_GLOW =
            new ResourceLocation("glacier", "textures/entity/cube/dyed_cube_base_glow.png");
    private static final ResourceLocation BASE_ACTIVE_GLOW =
            new ResourceLocation("glacier", "textures/entity/cube/dyed_cube_base_active_glow.png");

    private static final Map<DyeColor, ResourceLocation> GLOW_TEXTURES = new EnumMap<>(DyeColor.class);
    private static final Map<DyeColor, ResourceLocation> ACTIVE_GLOW_TEXTURES = new EnumMap<>(DyeColor.class);

    private DyeableCubeDynamicGlowTextures() {}

    public static void registerStartupTextures() {
        try {
            NativeImage baseGlow = readImage(BASE_GLOW);
            NativeImage baseActiveGlow = readImage(BASE_ACTIVE_GLOW);

            for (DyeColor color : DyeColor.values()) {
                ResourceLocation glowLocation = generatedLocation(color, false);
                ResourceLocation activeLocation = generatedLocation(color, true);

                Minecraft.getInstance().getTextureManager().register(
                        glowLocation,
                        new DynamicTexture(hueShift(baseGlow, color, 1.0F))
                );
                Minecraft.getInstance().getTextureManager().register(
                        activeLocation,
                        new DynamicTexture(hueShift(baseActiveGlow, color, 0.90F))
                );

                GLOW_TEXTURES.put(color, glowLocation);
                ACTIVE_GLOW_TEXTURES.put(color, activeLocation);
            }

            baseGlow.close();
            baseActiveGlow.close();
        } catch (Exception e) {
            // If texture generation fails, keep fallback base files instead of crashing the mod.
            for (DyeColor color : DyeColor.values()) {
                GLOW_TEXTURES.put(color, BASE_GLOW);
                ACTIVE_GLOW_TEXTURES.put(color, BASE_ACTIVE_GLOW);
            }
        }
    }

    public static ResourceLocation getGlow(DyeColor color, boolean active) {
        if (color == null) {
            return active ? BASE_ACTIVE_GLOW : BASE_GLOW;
        }

        ResourceLocation generated = active ? ACTIVE_GLOW_TEXTURES.get(color) : GLOW_TEXTURES.get(color);
        return generated != null ? generated : (active ? BASE_ACTIVE_GLOW : BASE_GLOW);
    }

    private static ResourceLocation generatedLocation(DyeColor color, boolean active) {
        return new ResourceLocation(
                "glacier",
                "generated/dyeable_cube/" + color.getName() + (active ? "_active_glow" : "_glow")
        );
    }

    private static NativeImage readImage(ResourceLocation location) throws IOException {
        IResource resource = Minecraft.getInstance().getResourceManager().getResource(location);
        try (InputStream stream = resource.getInputStream()) {
            return NativeImage.read(stream);
        }
    }

    private static NativeImage hueShift(NativeImage source, DyeColor color, float brightnessMultiplier) {
        int width = source.getWidth();
        int height = source.getHeight();
        NativeImage out = new NativeImage(width, height, true);

        int rgb = DyedFizzlerUtil.getRgb(color);
        int targetR = (rgb >> 16) & 255;
        int targetG = (rgb >> 8) & 255;
        int targetB = rgb & 255;


        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source.getPixelRGBA(x, y);

                int a = (argb >>> 24) & 255;
                int r = argb & 255;
                int g = (argb >>> 8) & 255;
                int b = (argb >>> 16) & 255;

                if (a == 0) {
                    out.setPixelRGBA(x, y, 0);
                    continue;
                }

                float luma = ((0.2126F * r) + (0.7152F * g) + (0.0722F * b)) / 255.0F;
                float mask = clamp((0.35F + (luma * 0.65F)) * brightnessMultiplier, 0.0F, 1.0F);

                int outR = Math.round(targetR * mask);
                int outG = Math.round(targetG * mask);
                int outB = Math.round(targetB * mask);

                // NativeImage stores bytes as ABGR in the int value used by getPixelRGBA/setPixelRGBA.
                int shifted = ((a & 255) << 24) | ((outB & 255) << 16) | ((outG & 255) << 8) | (outR & 255);
                out.setPixelRGBA(x, y, shifted);
            }
        }

        return out;
    }

    private static float[] rgbToHsv(int r, int g, int b) {
        float rf = r / 255.0F;
        float gf = g / 255.0F;
        float bf = b / 255.0F;

        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float delta = max - min;

        float h;
        if (delta == 0.0F) {
            h = 0.0F;
        } else if (max == rf) {
            h = ((gf - bf) / delta) % 6.0F;
        } else if (max == gf) {
            h = ((bf - rf) / delta) + 2.0F;
        } else {
            h = ((rf - gf) / delta) + 4.0F;
        }

        h /= 6.0F;
        if (h < 0.0F) h += 1.0F;

        float s = max == 0.0F ? 0.0F : delta / max;
        return new float[] { h, s, max };
    }

    private static int hsvToNativeRgba(float h, float s, float v, int a) {
        float c = v * s;
        float hp = h * 6.0F;
        float x = c * (1.0F - Math.abs((hp % 2.0F) - 1.0F));
        float m = v - c;

        float rf;
        float gf;
        float bf;

        if (hp < 1.0F) {
            rf = c; gf = x; bf = 0.0F;
        } else if (hp < 2.0F) {
            rf = x; gf = c; bf = 0.0F;
        } else if (hp < 3.0F) {
            rf = 0.0F; gf = c; bf = x;
        } else if (hp < 4.0F) {
            rf = 0.0F; gf = x; bf = c;
        } else if (hp < 5.0F) {
            rf = x; gf = 0.0F; bf = c;
        } else {
            rf = c; gf = 0.0F; bf = x;
        }

        int r = (int)((rf + m) * 255.0F);
        int g = (int)((gf + m) * 255.0F);
        int b = (int)((bf + m) * 255.0F);

        // NativeImage uses ABGR packing for get/setPixelRGBA in 1.16.
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
