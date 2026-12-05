package net.glacier.util;

import net.glacier.init.BlockInit;
import net.glacier.init.ItemInit;
import net.minecraft.block.Block;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

public final class DyedLaserUtil {
    private DyedLaserUtil() {}

    public static DyeColor getColorForLaserBlock(Block block) {
        if (block == null) return null;
        ResourceLocation id = block.getRegistryName();
        return getColorForDyedLaserPath(id == null ? null : id.getPath());
    }

    public static DyeColor getColorForLaserEmitterBlock(Block block) {
        DyeColor color = getColorForLaserBlock(block);
        return color != null && isLaserEmitterPath(block.getRegistryName().getPath()) ? color : null;
    }

    public static DyeColor getColorForLaserCatcherBlock(Block block) {
        DyeColor color = getColorForLaserBlock(block);
        return color != null && isLaserCatcherPath(block.getRegistryName().getPath()) ? color : null;
    }

    public static DyeColor getColorForLaserRelayBlock(Block block) {
        DyeColor color = getColorForLaserBlock(block);
        return color != null && isLaserRelayPath(block.getRegistryName().getPath()) ? color : null;
    }

    public static DyeColor getColorForLaserItem(Item item) {
        if (item == null) return null;
        ResourceLocation id = item.getRegistryName();
        return getColorForDyedLaserPath(id == null ? null : id.getPath());
    }

    public static boolean isDyedLaserBlock(Block block) {
        return getColorForLaserBlock(block) != null;
    }

    public static boolean isDyedLaserItem(Item item) {
        return getColorForLaserItem(item) != null;
    }

    public static boolean isDyedLaserEmitterBlock(Block block) {
        return getColorForLaserEmitterBlock(block) != null;
    }

    public static boolean isDyedLaserCatcherBlock(Block block) {
        return getColorForLaserCatcherBlock(block) != null;
    }

    public static boolean isDyedLaserRelayBlock(Block block) {
        return getColorForLaserRelayBlock(block) != null;
    }

    public static boolean isFullDyedLaserEmitterBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        String path = id.getPath();
        return !path.contains("_wall_laser_emitter")
                && (path.endsWith("_laser_emitter") || path.endsWith("_laser_emitter_lowered"));
    }

    public static boolean isFullLoweredDyedLaserEmitterBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().endsWith("_laser_emitter_lowered") && !id.getPath().contains("_wall_laser_emitter_lowered");
    }

    public static boolean isWallDyedLaserEmitterBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().contains("_wall_laser_emitter");
    }

    public static boolean isWallLoweredDyedLaserEmitterBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().endsWith("_wall_laser_emitter_lowered");
    }

    public static boolean isFullLoweredDyedLaserCatcherBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().endsWith("_laser_catcher_lowered") && !id.getPath().contains("_wall_laser_catcher_lowered");
    }

    public static boolean isWallLoweredDyedLaserCatcherBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().endsWith("_wall_laser_catcher_lowered");
    }

    public static boolean isWallDyedLaserCatcherBlock(Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        if (id == null || getColorForDyedLaserPath(id.getPath()) == null) return false;
        return id.getPath().contains("_wall_laser_catcher");
    }

    public static final int VANILLA_DEFAULT_LASER_BEAM_RGB = 0xFF0000;
    private static final int BLACK_LASER_BEAM_RGB = 0x1D1D21;

    public static int getLaserBlockColor(Block block) {
        return getTextureTintRgb(getColorForLaserBlock(block));
    }

    public static int getLaserItemColor(Item item) {
        return getTextureTintRgb(getColorForLaserItem(item));
    }

    /** Beam color, not hardware/model tint. */
    public static int getRgb(DyeColor color) {
        return getBeamRgb(color);
    }

    public static int getBeamRgb(DyeColor color) {
        if (color == null) {
            return VANILLA_DEFAULT_LASER_BEAM_RGB;
        }

        /* Beam colors should read like actual colored lasers, not like the lower-saturation dyed fizzler/glass palette. */
        switch (color) {
            case WHITE: return 0xFFFFFF;
            case ORANGE: return 0xFF8A00;
            case MAGENTA: return 0xFF00FF;
            case LIGHT_BLUE: return 0x55CCFF;
            case YELLOW: return 0xFFFF00;
            case LIME: return 0x80FF00;
            case PINK: return 0xFF66AA;
            case GRAY: return 0x7A8588;
            case LIGHT_GRAY: return 0xC8C8C0;
            case CYAN: return 0x00FFFF;
            case PURPLE: return 0xAA00FF;
            case BLUE: return 0x0055FF;
            case BROWN: return 0xA85A24;
            case GREEN: return 0x00B000;
            case RED: return VANILLA_DEFAULT_LASER_BEAM_RGB;
            case BLACK: return BLACK_LASER_BEAM_RGB;
            default: return VANILLA_DEFAULT_LASER_BEAM_RGB;
        }
    }

    public static int getDefaultLaserBeamRgb() {
        return DyedFizzlerUtil.getRgb(DyeColor.RED);
    }

    /** Hardware/model texture tint. */
    public static int getTextureTintRgb(DyeColor color) {
        if (color == null || color == DyeColor.WHITE) {
            return 0xFFFFFF;
        }
        if (color == DyeColor.BLACK) {
            return 0x33333A;
        }
        return brightenRgb(DyedFizzlerUtil.getRgb(color), 1.20F);
    }

    private static int brightenRgb(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 255) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 255) * factor));
        int b = Math.min(255, Math.round((rgb & 255) * factor));
        return (r << 16) | (g << 8) | b;
    }

    public static boolean isBlackLaserRgb(int colorRgb) {
        return (colorRgb & 0xFFFFFF) == BLACK_LASER_BEAM_RGB;
    }

    public static float red(DyeColor color) {
        return ((getTextureTintRgb(color) >> 16) & 255) / 255.0F;
    }

    public static float green(DyeColor color) {
        return ((getTextureTintRgb(color) >> 8) & 255) / 255.0F;
    }

    public static float blue(DyeColor color) {
        return (getTextureTintRgb(color) & 255) / 255.0F;
    }

    public static float red(Block block) {
        return red(getColorForLaserBlock(block));
    }

    public static float green(Block block) {
        return green(getColorForLaserBlock(block));
    }

    public static float blue(Block block) {
        return blue(getColorForLaserBlock(block));
    }

    public static float red(Item item) {
        return red(getColorForLaserItem(item));
    }

    public static float green(Item item) {
        return green(getColorForLaserItem(item));
    }

    public static float blue(Item item) {
        return blue(getColorForLaserItem(item));
    }

    public static DyeColor getColorForDyedLaserPath(String path) {
        if (path == null) return null;
        if (!isAnyDyedLaserPath(path)) return null;
        for (DyeColor color : BlockInit.DYED_LASER_DYE_ORDER) {
            String prefix = color.getName() + "_";
            if (path.startsWith(prefix)) {
                return color;
            }
        }
        return null;
    }

    private static boolean isAnyDyedLaserPath(String path) {
        return isLaserEmitterPath(path) || isLaserCatcherPath(path) || isLaserRelayPath(path);
    }

    private static boolean isLaserEmitterPath(String path) {
        return path != null && (path.endsWith("_laser_emitter")
                || path.endsWith("_laser_emitter_lowered")
                || path.endsWith("_wall_laser_emitter")
                || path.endsWith("_wall_laser_emitter_lowered"));
    }

    private static boolean isLaserCatcherPath(String path) {
        return path != null && (path.endsWith("_laser_catcher")
                || path.endsWith("_laser_catcher_lowered")
                || path.endsWith("_wall_laser_catcher")
                || path.endsWith("_wall_laser_catcher_lowered"));
    }

    private static boolean isLaserRelayPath(String path) {
        return path != null && path.endsWith("_laser_relay");
    }
}
