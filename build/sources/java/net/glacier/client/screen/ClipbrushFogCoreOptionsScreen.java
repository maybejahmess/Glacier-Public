package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Basic fog appearance controls. Old Density/Visibility NBT is retained for map compatibility. */
public final class ClipbrushFogCoreOptionsScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 164;
    private final CompoundNBT data;
    private TextFieldWidget colorField;
    private TextFieldWidget distanceField;
    private TextFieldWidget strengthField;

    public ClipbrushFogCoreOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Fog - Fog");
        this.data = source == null ? new CompoundNBT() : source.copy();
        ensureDefaults();
    }

    private void ensureDefaults() {
        CompoundNBT defaults = ClipbrushZoneConfiguration.defaultBrushProfile();
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT, 3))
            data.putInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT, defaults.getInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT));
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT, 6))
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT, defaults.getDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT));
        if (!data.contains(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT, 6))
            data.putDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT, defaults.getDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT));
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);
        int y = top + 48;
        addOption(left + LEFT_COLUMN_X, y, "Fog",
                data.getBoolean(ClipbrushZoneConfiguration.SMOKE_NBT),
                this::toggleFog,
                "Enables camera fog inside this boundary. No particles are spawned.");
        colorField = fieldAt(left + RIGHT_COLUMN_X, y, 7,
                v -> v.isEmpty() || v.matches("#?[0-9a-fA-F]{0,6}"),
                String.format(Locale.ROOT, "#%06X", data.getInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT) & 0xFFFFFF),
                "Fog color as a 6-digit RGB hex value, for example #5C5752.");

        y = top + 79;
        distanceField = numberFieldAt(left + LEFT_COLUMN_X, y,
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT),
                "Fog Distance 0-100. Higher values bring the fog closer to the camera; lower values keep it farther away.");
        double strength = 100.0D - ClipbrushZoneConfiguration.clampPercent(
                data.getDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT));
        strengthField = numberFieldAt(left + RIGHT_COLUMN_X, y, strength,
                "Fog Strength 0-100. Higher values make the fog thicker and more obscuring; lower values keep it easier to see through.");

        setFieldStates();
        addDoneBack(this::saveAndClose, this::back);
    }

    private void setFieldStates() {
        boolean fog = data.getBoolean(ClipbrushZoneConfiguration.SMOKE_NBT);
        if (colorField != null) colorField.active = fog;
        if (distanceField != null) distanceField.active = fog;
        if (strengthField != null) strengthField.active = fog;
    }

    private TextFieldWidget fieldAt(int x, int y, int maxLength,
                                    java.util.function.Predicate<String> filter,
                                    String value, String tooltip) {
        TextFieldWidget field = new TextFieldWidget(font, x, y, COLUMN_WIDTH, FIELD_HEIGHT, StringTextComponent.EMPTY);
        field.setMaxLength(maxLength);
        field.setFilter(filter);
        field.setValue(value);
        addButton(field);
        tooltips.add(new TooltipArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, tooltip));
        return field;
    }

    private TextFieldWidget numberFieldAt(int x, int y, double value, String tooltip) {
        String text = Math.abs(value - Math.rint(value)) < 0.0001D
                ? Integer.toString((int)Math.rint(value))
                : String.format(Locale.ROOT, "%.2f", value);
        return fieldAt(x, y, 8,
                v -> v.isEmpty() || v.matches("[0-9]{0,3}(\\.[0-9]{0,2})?"), text, tooltip);
    }

    private void toggleFog() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.SMOKE_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.SMOKE_NBT));
        if (minecraft != null) minecraft.setScreen(new ClipbrushFogCoreOptionsScreen(data));
    }

    private void saveFields() {
        if (colorField != null) {
            String raw = colorField.getValue().trim();
            if (raw.startsWith("#")) raw = raw.substring(1);
            try {
                if (raw.length() == 6)
                    data.putInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT, Integer.parseInt(raw, 16));
            } catch (NumberFormatException ignored) {}
        }
        savePercent(distanceField, ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT);
        if (strengthField != null) {
            try {
                double strength = ClipbrushZoneConfiguration.clampPercent(Double.parseDouble(strengthField.getValue()));
                // Keep the old stored Visibility value inverted so v261-v265 worlds retain identical fog behavior.
                data.putDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT, 100.0D - strength);
            } catch (NumberFormatException ignored) {}
        }
    }

    private void savePercent(TextFieldWidget field, String key) {
        if (field == null) return;
        try {
            data.putDouble(key, ClipbrushZoneConfiguration.clampPercent(Double.parseDouble(field.getValue())));
        } catch (NumberFormatException ignored) {}
    }

    private void saveAndClose() {
        saveFields();
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(
                new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() {
        saveFields();
        if (minecraft != null) minecraft.setScreen(new ClipbrushFogOptionsScreen(data));
    }

    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { saveAndClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Fog / Fog");
        font.draw(ms, "Color", left + RIGHT_COLUMN_X, top + 39, COLOR_LABEL);
        font.draw(ms, "Fog Distance", left + LEFT_COLUMN_X, top + 70, COLOR_LABEL);
        font.draw(ms, "Fog Strength", left + RIGHT_COLUMN_X, top + 70, COLOR_LABEL);
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
