package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Boundary-crossing fog transition controls; separate from the Darkness-style pulse. */
public final class ClipbrushFogTransitionOptionsScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 164;
    private final CompoundNBT data;
    private TextFieldWidget fadeInField;
    private TextFieldWidget fadeOutField;

    public ClipbrushFogTransitionOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Fog - Fade");
        this.data = source == null ? new CompoundNBT() : source.copy();
        ensureDefaults();
    }

    private void ensureDefaults() {
        CompoundNBT defaults = ClipbrushZoneConfiguration.defaultBrushProfile();
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT, 1))
            data.putBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT, false);
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT, 6))
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT, defaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT));
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT, 6))
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT, defaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT));
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);
        int y = top + 48;
        addOption(left + LEFT_COLUMN_X, y, "Fade",
                data.getBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT),
                this::toggleTransition,
                "Smoothly fades fog in after entering a boundary and fades it out after leaving. Off keeps instant boundary transitions.");

        y = top + 79;
        fadeInField = numberFieldAt(left + LEFT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT),
                "Fade In Time in seconds: how long fog takes to reach full strength after entering the boundary.");
        fadeOutField = numberFieldAt(left + RIGHT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT),
                "Fade Out Time in seconds: how long the previous fog remains while smoothly disappearing after leaving the boundary.");

        setFieldStates();
        addDoneBack(this::saveAndClose, this::back);
    }

    private void setFieldStates() {
        boolean active = data.getBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT);
        if (fadeInField != null) fadeInField.active = active;
        if (fadeOutField != null) fadeOutField.active = active;
    }

    private TextFieldWidget numberFieldAt(int x, int y, double value, String tooltip) {
        String text = Math.abs(value - Math.rint(value)) < 0.0001D ? Integer.toString((int)Math.rint(value)) : String.format(Locale.ROOT, "%.2f", value);
        TextFieldWidget field = new TextFieldWidget(font, x, y, COLUMN_WIDTH, FIELD_HEIGHT, StringTextComponent.EMPTY);
        field.setMaxLength(8);
        field.setFilter(v -> v.isEmpty() || v.matches("[0-9]{0,2}(\\.[0-9]{0,2})?"));
        field.setValue(text);
        addButton(field);
        tooltips.add(new TooltipArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, tooltip));
        return field;
    }

    private void toggleTransition() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT));
        if (minecraft != null) minecraft.setScreen(new ClipbrushFogTransitionOptionsScreen(data));
    }

    private void saveFields() {
        saveSpeed(fadeInField, ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT);
        saveSpeed(fadeOutField, ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT);
    }

    private void saveSpeed(TextFieldWidget field, String key) {
        if (field == null) return;
        try { data.putDouble(key, ClipbrushZoneConfiguration.clampFadeSpeed(Double.parseDouble(field.getValue()))); }
        catch (NumberFormatException ignored) {}
    }

    private void saveAndClose() {
        saveFields();
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() { saveFields(); if (minecraft != null) minecraft.setScreen(new ClipbrushFogOptionsScreen(data)); }
    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { saveAndClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Fog / Fade");
        font.draw(ms, "Fade In Time", left + LEFT_COLUMN_X, top + 70, COLOR_LABEL);
        font.draw(ms, "Fade Out Time", left + RIGHT_COLUMN_X, top + 70, COLOR_LABEL);
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
