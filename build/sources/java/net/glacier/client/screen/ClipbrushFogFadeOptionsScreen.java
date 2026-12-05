package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Darkness-style internal fog pulse controls. */
public final class ClipbrushFogFadeOptionsScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 187;
    private final CompoundNBT data;
    private TextFieldWidget fadeMinField;
    private TextFieldWidget fadeMaxField;
    private TextFieldWidget speedMinField;
    private TextFieldWidget speedMaxField;

    public ClipbrushFogFadeOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Fog - Pulse");
        this.data = source == null ? new CompoundNBT() : source.copy();
        ensureDefaults();
    }

    private void ensureDefaults() {
        CompoundNBT defaults = ClipbrushZoneConfiguration.defaultBrushProfile();
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_FADE_NBT, 1))
            data.putBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT, false);
        String[] keys = {ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT, ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT,
                ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT, ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT};
        for (String key : keys) if (!data.contains(key, 6)) data.putDouble(key, defaults.getDouble(key));
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);
        int y = top + 48;
        addOption(left + LEFT_COLUMN_X, y, "Pulse",
                data.getBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT),
                this::toggleFade,
                "Pulses the fog in and out like the newer Darkness effect. Off keeps fog strength static.");

        y = top + 79;
        fadeMinField = numberFieldAt(left + LEFT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT),
                "Pulse Min 0-100: weakest fog point during the Darkness-style pulse.");
        fadeMaxField = numberFieldAt(left + RIGHT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT),
                "Pulse Max 0-100: strongest fog point during the Darkness-style pulse.");

        y = top + 110;
        speedMinField = numberFieldAt(left + LEFT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT),
                "Speed Min in seconds. Each pulse chooses a transition duration between Min and Max.");
        speedMaxField = numberFieldAt(left + RIGHT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT),
                "Speed Max in seconds. A wider range makes pulsing feel less mechanical.");

        setFieldStates();
        addDoneBack(this::saveAndClose, this::back);
    }

    private void setFieldStates() {
        boolean active = data.getBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT);
        if (fadeMinField != null) fadeMinField.active = active;
        if (fadeMaxField != null) fadeMaxField.active = active;
        if (speedMinField != null) speedMinField.active = active;
        if (speedMaxField != null) speedMaxField.active = active;
    }

    private TextFieldWidget numberFieldAt(int x, int y, double value, String tooltip) {
        String text = Math.abs(value - Math.rint(value)) < 0.0001D ? Integer.toString((int)Math.rint(value)) : String.format(Locale.ROOT, "%.2f", value);
        TextFieldWidget field = new TextFieldWidget(font, x, y, COLUMN_WIDTH, FIELD_HEIGHT, StringTextComponent.EMPTY);
        field.setMaxLength(8);
        field.setFilter(v -> v.isEmpty() || v.matches("[0-9]{0,3}(\\.[0-9]{0,2})?"));
        field.setValue(text);
        addButton(field);
        tooltips.add(new TooltipArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, tooltip));
        return field;
    }

    private void toggleFade() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT));
        if (minecraft != null) minecraft.setScreen(new ClipbrushFogFadeOptionsScreen(data));
    }

    private void saveFields() {
        savePercent(fadeMinField, ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT);
        savePercent(fadeMaxField, ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT);
        saveSpeed(speedMinField, ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT);
        saveSpeed(speedMaxField, ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT);
        if (data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT) > data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT)) {
            double v = data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT);
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT, data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT));
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT, v);
        }
        if (data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT) > data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT)) {
            double v = data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT);
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT, data.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT));
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT, v);
        }
    }

    private void savePercent(TextFieldWidget field, String key) {
        if (field == null) return;
        try { data.putDouble(key, ClipbrushZoneConfiguration.clampPercent(Double.parseDouble(field.getValue()))); }
        catch (NumberFormatException ignored) {}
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
        renderFrame(ms, "Fog / Pulse");
        font.draw(ms, "Pulse Min", left + LEFT_COLUMN_X, top + 70, COLOR_LABEL);
        font.draw(ms, "Pulse Max", left + RIGHT_COLUMN_X, top + 70, COLOR_LABEL);
        font.draw(ms, "Speed Min", left + LEFT_COLUMN_X, top + 101, COLOR_LABEL);
        font.draw(ms, "Speed Max", left + RIGHT_COLUMN_X, top + 101, COLOR_LABEL);
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
