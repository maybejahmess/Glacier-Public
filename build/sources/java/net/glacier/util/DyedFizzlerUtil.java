package net.glacier.util;

import net.glacier.init.BlockInit;
import net.glacier.init.EntityInit;
import net.glacier.init.ItemInit;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.DyeColor;
import net.minecraft.item.DyeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.DyeableCube;
import net.portalmod.common.sorted.cube.glacier.StainedGlassCube;

public final class DyedFizzlerUtil {
    private DyedFizzlerUtil() {}

    public static DyeColor getDyeColor(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof DyeItem ? ((DyeItem) item).getDyeColor() : null;
    }

    public static int getRgb(DyeColor color) {
        if (color == null) return 0xFFFFFF;
        switch (color) {
            case WHITE: return 0xF9FFFE;
            case ORANGE: return 0xF9801D;
            case MAGENTA: return 0xC74EBD;
            case LIGHT_BLUE: return 0x3AB3DA;
            case YELLOW: return 0xFED83D;
            case LIME: return 0x80C71F;
            case PINK: return 0xF38BAA;
            case GRAY: return 0x474F52;
            case LIGHT_GRAY: return 0x9D9D97;
            case CYAN: return 0x169C9C;
            case PURPLE: return 0x8932B8;
            case BLUE: return 0x3C44AA;
            case BROWN: return 0x835432;
            case GREEN: return 0x5E7C16;
            case RED: return 0xB02E26;
            case BLACK: return 0x1D1D21;
            default: return 0xFFFFFF;
        }
    }

    /** Returns the dye category used by dyed fizzlers for every color-bearing cube family. */
    public static DyeColor getCubeColor(Entity entity) {
        if (entity instanceof DyeableCube) {
            return ((DyeableCube) entity).getDyedCubeColor();
        }
        if (entity instanceof StainedGlassCube) {
            return ((StainedGlassCube) entity).getLaserDyeColor();
        }
        if (entity instanceof CopyCubeBase) {
            return ((CopyCubeBase) entity).getCopiedDyedCubeColor();
        }
        return null;
    }

    public static int getBlockColor(Block block) {
        return getRgb(getColorForBlock(block));
    }

    public static int getItemColor(Item item) {
        return getRgb(getColorForEmitterItem(item));
    }

    public static int getReflectiveGlassBlockColor(Block block) {
        return getRgb(getColorForReflectiveGlassBlock(block));
    }

    public static int getReflectiveGlassItemColor(Item item) {
        return getRgb(getColorForReflectiveGlassItem(item));
    }

    public static DyeColor getColorForReflectiveGlassBlock(Block block) {
        if (block == BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.WHITE;
        if (block == BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.WHITE;
        if (block == BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.ORANGE;
        if (block == BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.ORANGE;
        if (block == BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.MAGENTA;
        if (block == BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.MAGENTA;
        if (block == BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIGHT_BLUE;
        if (block == BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.LIGHT_BLUE;
        if (block == BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.YELLOW;
        if (block == BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.YELLOW;
        if (block == BlockInit.LIME_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIME;
        if (block == BlockInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.LIME;
        if (block == BlockInit.PINK_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.PINK;
        if (block == BlockInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.PINK;
        if (block == BlockInit.GRAY_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.GRAY;
        if (block == BlockInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.GRAY;
        if (block == BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIGHT_GRAY;
        if (block == BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.LIGHT_GRAY;
        if (block == BlockInit.CYAN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.CYAN;
        if (block == BlockInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.CYAN;
        if (block == BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.PURPLE;
        if (block == BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.PURPLE;
        if (block == BlockInit.BLUE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BLUE;
        if (block == BlockInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.BLUE;
        if (block == BlockInit.BROWN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BROWN;
        if (block == BlockInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.BROWN;
        if (block == BlockInit.GREEN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.GREEN;
        if (block == BlockInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.GREEN;
        if (block == BlockInit.RED_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.RED;
        if (block == BlockInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.RED;
        if (block == BlockInit.BLACK_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BLACK;
        if (block == BlockInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get()) return DyeColor.BLACK;
        return null;
    }

    public static DyeColor getColorForReflectiveGlassItem(Item item) {
        if (item == ItemInit.WHITE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.WHITE;
        if (item == ItemInit.ORANGE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.ORANGE;
        if (item == ItemInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.MAGENTA;
        if (item == ItemInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIGHT_BLUE;
        if (item == ItemInit.YELLOW_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.YELLOW;
        if (item == ItemInit.LIME_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIME;
        if (item == ItemInit.PINK_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.PINK;
        if (item == ItemInit.GRAY_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.GRAY;
        if (item == ItemInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.LIGHT_GRAY;
        if (item == ItemInit.CYAN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.CYAN;
        if (item == ItemInit.PURPLE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.PURPLE;
        if (item == ItemInit.BLUE_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BLUE;
        if (item == ItemInit.BROWN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BROWN;
        if (item == ItemInit.GREEN_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.GREEN;
        if (item == ItemInit.RED_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.RED;
        if (item == ItemInit.BLACK_STAINED_REFLECTIVE_GLASS.get()) return DyeColor.BLACK;
        return null;
    }

    public static DyeColor getColorForBlock(Block block) {
        if (block == BlockInit.WHITE_FIZZLER_EMITTER.get() || block == BlockInit.WHITE_FIZZLER_FIELD.get()) return DyeColor.WHITE;
        if (block == BlockInit.ORANGE_FIZZLER_EMITTER.get() || block == BlockInit.ORANGE_FIZZLER_FIELD.get()) return DyeColor.ORANGE;
        if (block == BlockInit.MAGENTA_FIZZLER_EMITTER.get() || block == BlockInit.MAGENTA_FIZZLER_FIELD.get()) return DyeColor.MAGENTA;
        if (block == BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get() || block == BlockInit.LIGHT_BLUE_FIZZLER_FIELD.get()) return DyeColor.LIGHT_BLUE;
        if (block == BlockInit.YELLOW_FIZZLER_EMITTER.get() || block == BlockInit.YELLOW_FIZZLER_FIELD.get()) return DyeColor.YELLOW;
        if (block == BlockInit.LIME_FIZZLER_EMITTER.get() || block == BlockInit.LIME_FIZZLER_FIELD.get()) return DyeColor.LIME;
        if (block == BlockInit.PINK_FIZZLER_EMITTER.get() || block == BlockInit.PINK_FIZZLER_FIELD.get()) return DyeColor.PINK;
        if (block == BlockInit.GRAY_FIZZLER_EMITTER.get() || block == BlockInit.GRAY_FIZZLER_FIELD.get()) return DyeColor.GRAY;
        if (block == BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get() || block == BlockInit.LIGHT_GRAY_FIZZLER_FIELD.get()) return DyeColor.LIGHT_GRAY;
        if (block == BlockInit.CYAN_FIZZLER_EMITTER.get() || block == BlockInit.CYAN_FIZZLER_FIELD.get()) return DyeColor.CYAN;
        if (block == BlockInit.PURPLE_FIZZLER_EMITTER.get() || block == BlockInit.PURPLE_FIZZLER_FIELD.get()) return DyeColor.PURPLE;
        if (block == BlockInit.BLUE_FIZZLER_EMITTER.get() || block == BlockInit.BLUE_FIZZLER_FIELD.get()) return DyeColor.BLUE;
        if (block == BlockInit.BROWN_FIZZLER_EMITTER.get() || block == BlockInit.BROWN_FIZZLER_FIELD.get()) return DyeColor.BROWN;
        if (block == BlockInit.GREEN_FIZZLER_EMITTER.get() || block == BlockInit.GREEN_FIZZLER_FIELD.get()) return DyeColor.GREEN;
        if (block == BlockInit.RED_FIZZLER_EMITTER.get() || block == BlockInit.RED_FIZZLER_FIELD.get()) return DyeColor.RED;
        if (block == BlockInit.BLACK_FIZZLER_EMITTER.get() || block == BlockInit.BLACK_FIZZLER_FIELD.get()) return DyeColor.BLACK;
        return null;
    }

    public static DyeColor getColorForEmitterItem(Item item) {
        if (item == ItemInit.WHITE_FIZZLER_EMITTER.get()) return DyeColor.WHITE;
        if (item == ItemInit.ORANGE_FIZZLER_EMITTER.get()) return DyeColor.ORANGE;
        if (item == ItemInit.MAGENTA_FIZZLER_EMITTER.get()) return DyeColor.MAGENTA;
        if (item == ItemInit.LIGHT_BLUE_FIZZLER_EMITTER.get()) return DyeColor.LIGHT_BLUE;
        if (item == ItemInit.YELLOW_FIZZLER_EMITTER.get()) return DyeColor.YELLOW;
        if (item == ItemInit.LIME_FIZZLER_EMITTER.get()) return DyeColor.LIME;
        if (item == ItemInit.PINK_FIZZLER_EMITTER.get()) return DyeColor.PINK;
        if (item == ItemInit.GRAY_FIZZLER_EMITTER.get()) return DyeColor.GRAY;
        if (item == ItemInit.LIGHT_GRAY_FIZZLER_EMITTER.get()) return DyeColor.LIGHT_GRAY;
        if (item == ItemInit.CYAN_FIZZLER_EMITTER.get()) return DyeColor.CYAN;
        if (item == ItemInit.PURPLE_FIZZLER_EMITTER.get()) return DyeColor.PURPLE;
        if (item == ItemInit.BLUE_FIZZLER_EMITTER.get()) return DyeColor.BLUE;
        if (item == ItemInit.BROWN_FIZZLER_EMITTER.get()) return DyeColor.BROWN;
        if (item == ItemInit.GREEN_FIZZLER_EMITTER.get()) return DyeColor.GREEN;
        if (item == ItemInit.RED_FIZZLER_EMITTER.get()) return DyeColor.RED;
        if (item == ItemInit.BLACK_FIZZLER_EMITTER.get()) return DyeColor.BLACK;
        return null;
    }

    public static DyeColor getColorForCubeEntityType(EntityType<?> type) {
        if (type == EntityInit.WHITE_CUBE.get()) return DyeColor.WHITE;
        if (type == EntityInit.ORANGE_CUBE.get()) return DyeColor.ORANGE;
        if (type == EntityInit.MAGENTA_CUBE.get()) return DyeColor.MAGENTA;
        if (type == EntityInit.LIGHT_BLUE_CUBE.get()) return DyeColor.LIGHT_BLUE;
        if (type == EntityInit.YELLOW_CUBE.get()) return DyeColor.YELLOW;
        if (type == EntityInit.LIME_CUBE.get()) return DyeColor.LIME;
        if (type == EntityInit.PINK_CUBE.get()) return DyeColor.PINK;
        if (type == EntityInit.GRAY_CUBE.get()) return DyeColor.GRAY;
        if (type == EntityInit.LIGHT_GRAY_CUBE.get()) return DyeColor.LIGHT_GRAY;
        if (type == EntityInit.CYAN_CUBE.get()) return DyeColor.CYAN;
        if (type == EntityInit.PURPLE_CUBE.get()) return DyeColor.PURPLE;
        if (type == EntityInit.BLUE_CUBE.get()) return DyeColor.BLUE;
        if (type == EntityInit.BROWN_CUBE.get()) return DyeColor.BROWN;
        if (type == EntityInit.GREEN_CUBE.get()) return DyeColor.GREEN;
        if (type == EntityInit.RED_CUBE.get()) return DyeColor.RED;
        if (type == EntityInit.BLACK_CUBE.get()) return DyeColor.BLACK;
        return null;
    }

    public static boolean shouldFizzleCube(DyeColor fizzlerColor, boolean fizzleMatchingColor, DyeColor cubeColor) {
        if (fizzlerColor == null || cubeColor == null) return false;
        return fizzleMatchingColor ? cubeColor == fizzlerColor : cubeColor != fizzlerColor;
    }

    public static String modeName(boolean fizzleMatchingColor) {
        return fizzleMatchingColor ? "FIZZLES SAME COLOR" : "FIZZLES OTHER COLORS";
    }

    public static Block getEmitterBlock(DyeColor color) {
        if (color == null) return null;
        switch (color) {
            case WHITE: return BlockInit.WHITE_FIZZLER_EMITTER.get();
            case ORANGE: return BlockInit.ORANGE_FIZZLER_EMITTER.get();
            case MAGENTA: return BlockInit.MAGENTA_FIZZLER_EMITTER.get();
            case LIGHT_BLUE: return BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get();
            case YELLOW: return BlockInit.YELLOW_FIZZLER_EMITTER.get();
            case LIME: return BlockInit.LIME_FIZZLER_EMITTER.get();
            case PINK: return BlockInit.PINK_FIZZLER_EMITTER.get();
            case GRAY: return BlockInit.GRAY_FIZZLER_EMITTER.get();
            case LIGHT_GRAY: return BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get();
            case CYAN: return BlockInit.CYAN_FIZZLER_EMITTER.get();
            case PURPLE: return BlockInit.PURPLE_FIZZLER_EMITTER.get();
            case BLUE: return BlockInit.BLUE_FIZZLER_EMITTER.get();
            case BROWN: return BlockInit.BROWN_FIZZLER_EMITTER.get();
            case GREEN: return BlockInit.GREEN_FIZZLER_EMITTER.get();
            case RED: return BlockInit.RED_FIZZLER_EMITTER.get();
            case BLACK: return BlockInit.BLACK_FIZZLER_EMITTER.get();
            default: return null;
        }
    }
}
