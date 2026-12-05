package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.compat.GravityModCompat;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Gravity Mod-backed direction/strength overrides for one Clipbrush boundary. */
public final class ClipbrushGravityOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private TextFieldWidget strengthField;

    public ClipbrushGravityOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Gravity");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(201);
        int y = top + 43;

        boolean directionEnabled = data.getBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT);
        addOption(left + LEFT_COLUMN_X, y, "Change Gravity", directionEnabled,
                this::toggleDirection,
                "While inside, force the player's Gravity Mod direction to the selected direction; restore the entry direction outside.");
        int directionValue = ClipbrushZoneConfiguration.sanitizeGravityDirection(
                data.getInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT));
        addNavigation(left + RIGHT_COLUMN_X, y, "Direction: " + pretty(Direction.from3DDataValue(directionValue)),
                this::cycleDirection,
                "Gravity Mod direction used while Change Gravity is enabled.");

        y += ROW_SPACING;
        boolean strengthEnabled = data.getBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT);
        addOption(left + LEFT_COLUMN_X, y, "Gravity Strength", strengthEnabled,
                this::toggleStrength,
                "Override Gravity Mod's exact gravity-strength multiplier while inside; restore the entry strength outside.");
        this.strengthField = numericField(y, ClipbrushZoneConfiguration.clampGravityStrength(
                data.contains(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT, 6)
                        ? data.getDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT) : 1.0D));
        this.strengthField.active = strengthEnabled;
        tooltips.add(new TooltipArea(left + RIGHT_COLUMN_X, y, COLUMN_WIDTH, FIELD_HEIGHT,
                "Exact Gravity Mod multiplier. Type the number directly (for example 0.165 for Moon-like gravity).",
                "Installed Gravity Mod limits: " + format(GravityModCompat.getMinStrengthLimit())
                        + "x to " + format(GravityModCompat.getMaxStrengthLimit()) + "x. 1.0x is normal."));

        y += ROW_SPACING;
        int mode = ClipbrushZoneConfiguration.clampBoundaryMode(
                data.getInt(ClipbrushZoneConfiguration.GRAVITY_BOUNDARY_MODE_NBT));
        addNavigation(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                "Zone: " + (mode == 0 ? "Inside" : mode == 1 ? "Keep" : "Reset"),
                () -> { saveFields();
                    data.putInt(ClipbrushZoneConfiguration.GRAVITY_BOUNDARY_MODE_NBT, (mode + 1) % 3);
                    reopen(); },
                "Inside Only: restore gravity when leaving. Keep Gravity: apply on entry "
                        + "and retain afterward. Reset Gravity: restore original pre-latch values on entry.");

        addDoneBack(this::saveAndClose, this::back);
    }

    private TextFieldWidget numericField(int y, double value) {
        TextFieldWidget field = new TextFieldWidget(font, left + RIGHT_COLUMN_X, y,
                COLUMN_WIDTH, FIELD_HEIGHT, StringTextComponent.EMPTY);
        field.setMaxLength(24);
        field.setValue(format(value));
        field.setFilter(ClipbrushGravityOptionsScreen::validStrengthText);
        addButton(field);
        return field;
    }

    private static boolean validStrengthText(String value) {
        if (value == null || value.isEmpty()) return true;
        if (!value.matches("[0-9]{0,2}(\\.[0-9]{0,16})?")) return false;
        try {
            double parsed = Double.parseDouble(value);
            return Double.isFinite(parsed)
                    && parsed >= GravityModCompat.getMinStrengthLimit()
                    && parsed <= GravityModCompat.getMaxStrengthLimit();
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private void toggleDirection() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT));
        reopen();
    }

    private void cycleDirection() {
        saveFields();
        int value = ClipbrushZoneConfiguration.sanitizeGravityDirection(
                data.getInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT));
        data.putInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT, (value + 1) % 6);
        reopen();
    }

    private void toggleStrength() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT));
        reopen();
    }

    private void saveFields() {
        if (strengthField == null || strengthField.getValue().isEmpty()) return;
        try {
            double value = Double.parseDouble(strengthField.getValue());
            value = Math.max(GravityModCompat.getMinStrengthLimit(),
                    Math.min(GravityModCompat.getMaxStrengthLimit(), value));
            data.putDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,
                    ClipbrushZoneConfiguration.clampGravityStrength(value));
        } catch (NumberFormatException ignored) {
        }
    }

    private void reopen() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushGravityOptionsScreen(data));
    }

    private void back() {
        saveFields();
        if (minecraft != null) ClipbrushZoneScreen.openEditor(data);
    }

    private void saveAndClose() {
        saveFields();
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,
                ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(
                new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private static String pretty(Direction direction) {
        String name = direction == null ? "down" : direction.getName();
        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

    private static String format(double value) {
        String text = String.format(Locale.ROOT, "%.6f", value);
        while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            saveAndClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Gravity Mod zone override");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
