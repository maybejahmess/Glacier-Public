package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.compat.TriShotCpgsSettings;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.text.StringTextComponent;
import net.portalmod.common.sorted.portalgun.skins.ColorPickerWidget;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.util.Colour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

/** Adds an independent Tertiary picker/hex field to CPGS's Portal Colors screen. */
@Pseudo
@Mixin(targets = "com.openai.portalmodskinsearch.ui.PortalColorOverrideScreen", remap = false)
public abstract class TriShotCpgsPortalColorScreenMixin extends Screen {
    @Unique private ColorPickerWidget glacier$tertiaryPicker;
    @Unique private TextFieldWidget glacier$tertiaryHexField;
    @Unique private boolean glacier$syncingHex;

    protected TriShotCpgsPortalColorScreenMixin() {
        super(StringTextComponent.EMPTY);
    }

    @Inject(method = "func_231160_c_", at = @At("RETURN"), require = 0, remap = false)
    private void glacier$addTertiaryColorPicker(CallbackInfo ci) {
        int center = this.width / 2;
        int pickerY = Math.max(48, this.height / 2 - 58);
        int pickerX = center - 37;

        this.glacier$tertiaryPicker = new ColorPickerWidget(pickerX, pickerY, 75, 57);
        glacier$setPickerColor(this.glacier$tertiaryPicker, new Colour(TriShotCpgsSettings.getTertiaryRgb()));
        this.addWidget(this.glacier$tertiaryPicker);

        this.glacier$tertiaryHexField = new TextFieldWidget(this.font, pickerX, pickerY + 69, 75, 14,
                new StringTextComponent("Tertiary Hex Code"));
        this.glacier$tertiaryHexField.setMaxLength(7);
        this.glacier$tertiaryHexField.setFilter(TriShotCpgsPortalColorScreenMixin::glacier$isHexText);
        this.glacier$tertiaryHexField.setValue(TriShotCpgsSettings.toHex(TriShotCpgsSettings.getTertiaryRgb()));
        this.glacier$tertiaryHexField.setResponder(text -> {
            if (this.glacier$syncingHex) return;
            Colour colour = glacier$parseHexColour(text);
            if (colour != null && this.glacier$tertiaryPicker != null) {
                glacier$setPickerColor(this.glacier$tertiaryPicker, colour);
                glacier$saveTertiary();
            }
        });
        this.addButton(this.glacier$tertiaryHexField);
    }

    @Inject(method = "func_230430_a_", at = @At("TAIL"), require = 0, remap = false)
    private void glacier$renderTertiary(MatrixStack stack, int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (this.glacier$tertiaryPicker == null) return;
        int pickerX = this.width / 2 - 37;
        int labelY = Math.max(36, this.height / 2 - 73);
        this.font.draw(stack, "Tertiary", (float) pickerX, (float) labelY, 0xFFFFFF);
        this.glacier$tertiaryPicker.render(stack, mouseX, mouseY, partialTicks);
        glacier$syncHexFromPicker();
    }

    @Inject(method = "func_231044_a_", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (this.glacier$tertiaryHexField != null) {
            this.glacier$tertiaryHexField.setFocus(false);
            if (this.glacier$tertiaryHexField.mouseClicked(mouseX, mouseY, button)) {
                this.glacier$tertiaryHexField.setFocus(true);
                this.setFocused(this.glacier$tertiaryHexField);
                cir.setReturnValue(true);
                return;
            }
        }
        if (this.glacier$tertiaryPicker != null && this.glacier$tertiaryPicker.mouseClicked(mouseX, mouseY, button)) {
            glacier$saveTertiary();
            glacier$syncHexFromPicker();
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "func_231046_a_", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$keyPressed(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (this.glacier$tertiaryHexField != null && this.glacier$tertiaryHexField.isFocused()) {
            cir.setReturnValue(this.glacier$tertiaryHexField.keyPressed(key, scanCode, modifiers));
        }
    }

    @Inject(method = "func_231042_a_", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$charTyped(char codePoint, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (this.glacier$tertiaryHexField != null && this.glacier$tertiaryHexField.isFocused()) {
            cir.setReturnValue(this.glacier$tertiaryHexField.charTyped(codePoint, modifiers));
        }
    }

    @Inject(method = "func_231048_c_", at = @At("TAIL"), require = 0, remap = false)
    private void glacier$mouseReleased(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (this.glacier$tertiaryPicker != null) {
            this.glacier$tertiaryPicker.mouseReleasedAnywhere(button);
            glacier$saveTertiary();
            glacier$syncHexFromPicker();
        }
    }

    @Inject(method = "func_212927_b", at = @At("TAIL"), require = 0, remap = false)
    private void glacier$mouseMoved(double mouseX, double mouseY, CallbackInfo ci) {
        if (this.glacier$tertiaryPicker != null) {
            this.glacier$tertiaryPicker.mouseMoved(mouseX, mouseY);
            glacier$saveTertiary();
            glacier$syncHexFromPicker();
        }
    }

    @Unique
    private void glacier$saveTertiary() {
        if (this.glacier$tertiaryPicker != null) {
            TriShotCpgsSettings.setTertiaryRgb(this.glacier$tertiaryPicker.getTint().getRGBValue());
        }
    }

    @Unique
    private void glacier$syncHexFromPicker() {
        if (this.glacier$tertiaryPicker == null || this.glacier$tertiaryHexField == null
                || this.glacier$tertiaryHexField.isFocused()) return;
        this.glacier$syncingHex = true;
        try {
            String value = TriShotCpgsSettings.toHex(this.glacier$tertiaryPicker.getTint().getRGBValue());
            if (!value.equals(this.glacier$tertiaryHexField.getValue())) {
                this.glacier$tertiaryHexField.setValue(value);
            }
        } finally {
            this.glacier$syncingHex = false;
        }
    }

    @Unique
    private static void glacier$setPickerColor(ColorPickerWidget picker, Colour colour) {
        if (picker == null || colour == null) return;
        try {
            Vec3 hsv = colour.getHSV();
            Method hue = ColorPickerWidget.class.getDeclaredMethod("setHue", float.class);
            Method saturation = ColorPickerWidget.class.getDeclaredMethod("setSaturation", float.class);
            Method value = ColorPickerWidget.class.getDeclaredMethod("setValue", float.class);
            Method svCursor = ColorPickerWidget.class.getDeclaredMethod("updateSVPickerCursor");
            Method hueCursor = ColorPickerWidget.class.getDeclaredMethod("updateHuePickerCursor");
            hue.setAccessible(true);
            saturation.setAccessible(true);
            value.setAccessible(true);
            svCursor.setAccessible(true);
            hueCursor.setAccessible(true);
            hue.invoke(picker, (float) hsv.x);
            saturation.invoke(picker, (float) hsv.y);
            value.invoke(picker, (float) hsv.z);
            svCursor.invoke(picker);
            hueCursor.invoke(picker);
        } catch (Throwable ignored) {
        }
    }

    @Unique
    private static boolean glacier$isHexText(String text) {
        if (text == null || text.isEmpty() || "#".equals(text)) return true;
        String value = text.charAt(0) == '#' ? text.substring(1) : text;
        if (value.length() > 6) return false;
        for (int i = 0; i < value.length(); i++) {
            if (Character.digit(value.charAt(i), 16) < 0) return false;
        }
        return true;
    }

    @Unique
    private static Colour glacier$parseHexColour(String text) {
        if (text == null) return null;
        String value = text.trim();
        if (value.startsWith("#")) value = value.substring(1);
        if (value.length() != 6) return null;
        try {
            return new Colour(Integer.parseInt(value, 16) & 0xFFFFFF);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
