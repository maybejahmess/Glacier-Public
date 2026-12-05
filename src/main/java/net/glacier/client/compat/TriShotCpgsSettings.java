package net.glacier.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.item.DyeColor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Glacier-owned third-end settings for optional CPGS integration.
 * CPGS 1.2 only persists PRIMARY/SECONDARY, so Tertiary lives here while
 * still using CPGS's catalog, picker screens and rendering pipeline.
 */
public final class TriShotCpgsSettings {
    private static boolean loaded;
    private static String tertiarySkin = "";
    private static int tertiaryRgb = DyeColor.LIME.getColorValue() & 0xFFFFFF;

    private TriShotCpgsSettings() {}

    public static String getTertiarySkinId() {
        ensureLoaded();
        return tertiarySkin == null ? "" : tertiarySkin.trim();
    }

    public static void setTertiarySkinId(String id) {
        ensureLoaded();
        tertiarySkin = id == null ? "" : id.trim();
        save();
        CustomizablePortalGunSkinsCompat.onTertiarySettingsChanged();
    }

    public static void clearTertiarySkin() {
        setTertiarySkinId("");
    }

    public static int getTertiaryRgb() {
        ensureLoaded();
        return tertiaryRgb & 0xFFFFFF;
    }

    public static void setTertiaryRgb(int rgb) {
        ensureLoaded();
        tertiaryRgb = rgb & 0xFFFFFF;
        save();
        CustomizablePortalGunSkinsCompat.onTertiarySettingsChanged();
    }

    public static void resetTertiaryColor() {
        setTertiaryRgb(DyeColor.LIME.getColorValue());
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        File file = file();
        if (!file.isFile()) return;

        Properties properties = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            properties.load(in);
            tertiarySkin = properties.getProperty("tertiarySkin", "").trim();
            tertiaryRgb = parseRgb(properties.getProperty("tertiaryColor"),
                    DyeColor.LIME.getColorValue());
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        ensureLoaded();
        Properties properties = new Properties();
        properties.setProperty("tertiarySkin", getTertiarySkinId());
        properties.setProperty("tertiaryColor", toHex(tertiaryRgb));
        File file = file();
        File parent = file.getParentFile();
        if (parent != null) parent.mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            properties.store(out, "Glacier Tri-Shot CPGS tertiary portal settings");
        } catch (IOException ignored) {
        }
    }

    private static int parseRgb(String text, int fallback) {
        if (text == null) return fallback & 0xFFFFFF;
        String value = text.trim();
        if (value.startsWith("#")) value = value.substring(1);
        if (value.length() != 6) return fallback & 0xFFFFFF;
        try {
            return Integer.parseInt(value, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return fallback & 0xFFFFFF;
        }
    }

    public static String toHex(int rgb) {
        String value = Integer.toHexString(rgb & 0xFFFFFF).toUpperCase();
        while (value.length() < 6) value = "0" + value;
        return "#" + value;
    }

    private static File file() {
        File gameDir = Minecraft.getInstance().gameDirectory;
        return new File(new File(gameDir, "portalmod"), "glacier_trishot_cpgs.properties");
    }
}
