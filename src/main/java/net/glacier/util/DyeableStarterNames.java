package net.glacier.util;

import net.glacier.GlacierConfig;
import net.glacier.init.ItemInit;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

public final class DyeableStarterNames {
    private DyeableStarterNames() {}

    public static ITextComponent getOverrideName(Item item) {
        if (item == null) return null;

        if (GlacierConfig.hideNonWhiteDyedFizzlers() && item == ItemInit.WHITE_FIZZLER_EMITTER.get()) {
            return new TranslationTextComponent("item.glacier.dyeable_fizzler");
        }

        if (GlacierConfig.hideNonWhiteDyedReflectiveGlass()) {
            if (item == ItemInit.WHITE_STAINED_REFLECTIVE_GLASS.get()) {
                return new TranslationTextComponent("block.glacier.dyeable_reflective_glass");
            }
            if (item == ItemInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get()) {
                return new TranslationTextComponent("block.glacier.dyeable_reflective_glass_pane");
            }
        }

        if (GlacierConfig.hideNonWhiteDyedCubes() && item == ItemInit.WHITE_CUBE.get()) {
            return new TranslationTextComponent("item.glacier.dyeable_cube");
        }

        if (GlacierConfig.hideNonWhiteDyedGlassCubes() && item == ItemInit.WHITE_STAINED_GLASS_CUBE.get()) {
            return new TranslationTextComponent("item.glacier.dyeable_glass_cube");
        }

        if (GlacierConfig.hideNonWhiteDyedLasers()) {
            if (item == ItemInit.DYED_LASER_EMITTERS.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_laser_emitter");
            }
            if (item == ItemInit.DYED_LASER_EMITTERS_LOWERED.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_laser_emitter_lowered");
            }
            if (item == ItemInit.DYED_LASER_CATCHERS.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_laser_catcher");
            }
            if (item == ItemInit.DYED_LASER_CATCHERS_LOWERED.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_laser_catcher_lowered");
            }
            if (item == ItemInit.DYED_LASER_RELAYS.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_laser_relay");
            }
            if (item == ItemInit.DYED_WALL_LASER_EMITTERS.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_wall_laser_emitter");
            }
            if (item == ItemInit.DYED_WALL_LASER_EMITTERS_LOWERED.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_wall_laser_emitter_lowered");
            }
            if (item == ItemInit.DYED_WALL_LASER_CATCHERS.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_wall_laser_catcher");
            }
            if (item == ItemInit.DYED_WALL_LASER_CATCHERS_LOWERED.get(DyeColor.WHITE).get()) {
                return new TranslationTextComponent("block.glacier.dyeable_wall_laser_catcher_lowered");
            }
        }

        return null;
    }
}
