package net.glacier.item;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.TextFormatting;

import java.util.List;

public final class BasicCubeTooltip {
    private BasicCubeTooltip() {}

    public static void addBatteryCubeTooltip(List<ITextComponent> tooltip) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.battery_cube_extra_1"));
        tooltip.add(new TranslationTextComponent(
                "tooltip.glacier.battery_cube_credit",
                new StringTextComponent("Lemo").withStyle(TextFormatting.GOLD)
        ).withStyle(TextFormatting.GRAY));
    }

    public static void addTooltip(List<ITextComponent> tooltip) {
        addTooltip(tooltip, "");
    }

    public static void addTooltip(List<ITextComponent> tooltip, String descriptionId) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        addDetailedTooltip(tooltip, descriptionId);
    }

    /** Full behavior text used by Hammer -> Cube Selection without requiring Ctrl. */
    public static void addDropperSelectionTooltip(List<ITextComponent> tooltip, String descriptionId) {
        addDetailedTooltip(tooltip, descriptionId);
        if (descriptionId != null && descriptionId.contains("copy_cube")) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.copy_cube_extra_4"));
        }
        if (descriptionId != null && descriptionId.contains("battery_cube")) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.battery_cube_extra_1"));
        }
    }

    private static void addDetailedTooltip(List<ITextComponent> tooltip, String descriptionId) {
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_3"));

        addDyedCubeTooltip(tooltip, descriptionId);

        if (isFireCubeDescription(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.fire_cube_extra_1"));
        }
        if (isIceCubeDescription(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.ice_cube_extra_1"));
        }
        if ("item.glacier.water_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.water_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.water_cube_extra_3"));
        }
        if ("item.glacier.ascension_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.ascension_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.ascension_cube_extra_2"));
        }
        if ("item.glacier.air_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.air_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.air_cube_extra_2"));
        }
        if ("item.glacier.boulder_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.boulder_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.boulder_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.boulder_cube_extra_3"));
        }
        if ("item.glacier.fizzle_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_cube_extra_3"));
        }
        if ("item.glacier.xoko_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.xoko_cube_credit"));
        }
        if ("item.glacier.null_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.null_cube_credit"));
        }
        if ("item.glacier.gopro_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.gopro_cube_credit"));
        }
        if ("item.glacier.space_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.space_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.space_cube_extra_2"));
        }

        if ("item.glacier.orbit_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.orbit_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.orbit_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.orbit_cube_extra_3"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.orbit_cube_extra_4"));
        }
        if ("item.glacier.hopping_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hopping_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hopping_cube_extra_2"));
        }
        if ("item.glacier.bunny_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.bunny_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.bunny_cube_extra_2"));
        }
        if ("item.glacier.silly_bunny_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.bunny_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.bunny_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.silly_bunny_cube_credit"));
        }
        if ("item.glacier.gravity_changing_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.gravity_changing_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.gravity_changing_cube_extra_2"));
        }
        if ("item.glacier.glass_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.glass_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.glass_cube_extra_2"));
        }
        if ("item.glacier.reflective_glass_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.reflective_glass_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.reflective_glass_cube_extra_2"));
        }
        if ("item.glacier.wire_mesh_cube".equals(descriptionId) || "item.glacier.dirty_wire_mesh_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.wire_mesh_cube_extra_1"));
        }
        if ("item.glacier.evil_companion_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.evil_companion_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.evil_companion_cube_extra_2"));
        }
        if (descriptionId.startsWith("item.glacier.copy_cube") || "item.glacier.permanent_copy_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.copy_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.copy_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.copy_cube_extra_3"));
        }
        if ("item.glacier.resize_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.resize_cube_extra_1"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.resize_cube_extra_2"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.resize_cube_extra_3"));
            tooltip.add(new TranslationTextComponent("tooltip.glacier.resize_cube_extra_4"));
        }
        if ("item.glacier.schrodingers_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.schrodingers_cube_extra_1"));
        }
        if ("item.glacier.redirection_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.redirection_cube_extra_1"));
        }
        if ("item.glacier.hyperfluid_redirection_cube".equals(descriptionId)) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_redirection_cube_extra_1"));
        }
    }

    private static boolean isFireCubeDescription(String descriptionId) {
        return "item.glacier.fire_cube".equals(descriptionId)
                || "item.glacier.dirty_fire_cube".equals(descriptionId)
                || "item.glacier.old_aperture_fire_cube".equals(descriptionId);
    }

    private static boolean isIceCubeDescription(String descriptionId) {
        return "item.glacier.ice_cube".equals(descriptionId)
                || "item.glacier.dirty_ice_cube".equals(descriptionId)
                || "item.glacier.old_aperture_ice_cube".equals(descriptionId);
    }

    private static void addDyedCubeTooltip(List<ITextComponent> tooltip, String descriptionId) {
        DyeText dye = dyeFromCubeDescription(descriptionId);
        if (dye == null) {
            return;
        }

        tooltip.add(new TranslationTextComponent(
                "tooltip.glacier.dyed_cube_behavior",
                new TranslationTextComponent(dye.translationKey).withStyle(dye.formatting)
        ).withStyle(TextFormatting.GRAY));
    }

    private static DyeText dyeFromCubeDescription(String descriptionId) {
        if ("item.glacier.white_cube".equals(descriptionId)) return new DyeText("color.minecraft.white", TextFormatting.WHITE);
        if ("item.glacier.orange_cube".equals(descriptionId)) return new DyeText("color.minecraft.orange", TextFormatting.GOLD);
        if ("item.glacier.magenta_cube".equals(descriptionId)) return new DyeText("color.minecraft.magenta", TextFormatting.LIGHT_PURPLE);
        if ("item.glacier.light_blue_cube".equals(descriptionId)) return new DyeText("color.minecraft.light_blue", TextFormatting.AQUA);
        if ("item.glacier.yellow_cube".equals(descriptionId)) return new DyeText("color.minecraft.yellow", TextFormatting.YELLOW);
        if ("item.glacier.lime_cube".equals(descriptionId)) return new DyeText("color.minecraft.lime", TextFormatting.GREEN);
        if ("item.glacier.pink_cube".equals(descriptionId)) return new DyeText("color.minecraft.pink", TextFormatting.LIGHT_PURPLE);
        if ("item.glacier.gray_cube".equals(descriptionId)) return new DyeText("color.minecraft.gray", TextFormatting.DARK_GRAY);
        if ("item.glacier.light_gray_cube".equals(descriptionId)) return new DyeText("color.minecraft.light_gray", TextFormatting.GRAY);
        if ("item.glacier.cyan_cube".equals(descriptionId)) return new DyeText("color.minecraft.cyan", TextFormatting.DARK_AQUA);
        if ("item.glacier.purple_cube".equals(descriptionId)) return new DyeText("color.minecraft.purple", TextFormatting.DARK_PURPLE);
        if ("item.glacier.blue_cube".equals(descriptionId)) return new DyeText("color.minecraft.blue", TextFormatting.BLUE);
        if ("item.glacier.brown_cube".equals(descriptionId)) return new DyeText("color.minecraft.brown", TextFormatting.GOLD);
        if ("item.glacier.green_cube".equals(descriptionId)) return new DyeText("color.minecraft.green", TextFormatting.DARK_GREEN);
        if ("item.glacier.red_cube".equals(descriptionId)) return new DyeText("color.minecraft.red", TextFormatting.RED);
        if ("item.glacier.black_cube".equals(descriptionId)) return new DyeText("color.minecraft.black", TextFormatting.BLACK);
        return null;
    }

    private static final class DyeText {
        private final String translationKey;
        private final TextFormatting formatting;

        private DyeText(String translationKey, TextFormatting formatting) {
            this.translationKey = translationKey;
            this.formatting = formatting;
        }
    }


}
