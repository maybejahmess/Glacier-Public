package net.portalmod.common.sorted.mss;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.List;

/** Local tooltip helper for the Mortality Sensitive Sensor. */
public final class MoralitySensorTooltip {
    private MoralitySensorTooltip() {}

    public static void addTooltip(List<ITextComponent> tooltip) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_5"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.morality_sensitivity_sensor_emitter_6"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.mortality_sensitive_sensor_emitter_mode_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.mortality_sensitive_sensor_emitter_mode_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.mortality_sensitive_sensor_emitter_mode_3"));
    }
}
