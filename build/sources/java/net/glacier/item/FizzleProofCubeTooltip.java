package net.glacier.item;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.List;

/** Tooltip helper copied from the working Mortality Sensitive Sensor tooltip pattern. */
public final class FizzleProofCubeTooltip {
    private FizzleProofCubeTooltip() {}

    public static void addTooltip(List<ITextComponent> tooltip) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_proof_cube_extra_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_proof_cube_extra_2"));
    }
    /** Full behavior text used by Hammer -> Cube Selection without requiring Ctrl. */
    public static void addDropperSelectionTooltip(List<ITextComponent> tooltip) {
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_proof_cube_extra_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.fizzle_proof_cube_extra_2"));
    }

}
