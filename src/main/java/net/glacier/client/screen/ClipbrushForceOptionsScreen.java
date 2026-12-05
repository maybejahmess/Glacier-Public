package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.Locale;

/** Configurable player wind/force volume. */
public final class ClipbrushForceOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private TextFieldWidget strengthField;

    public ClipbrushForceOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Force");
        data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(176);
        int y = top + 43;
        addOption(left + LEFT_COLUMN_X, y, "Force",
                data.getBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT), this::toggle,
                "Pushes the selected entity types inside the Clipbrush while the zone is enabled.");

        int mode = ClipbrushZoneConfiguration.sanitizeDirection(data.getInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT));
        addNavigation(left + RIGHT_COLUMN_X, y, "Direction: " + prettyMode(mode), this::cycleDirection,
                "All Directions pushes away from the Clipbrush face you walk into. It never pulls you farther into the volume.");

        y += ROW_SPACING;
        addNavigation(left + LEFT_COLUMN_X, y, "Push >", this::openPushFilters,
                "Choose which entity types this Force pushes.");
        strengthField = numericField(y, ClipbrushZoneConfiguration.clampForce(
                data.getDouble(ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT)));
        tooltips.add(new TooltipArea(left + RIGHT_COLUMN_X, y, COLUMN_WIDTH, FIELD_HEIGHT,
                "Strength: force added to selected entity velocity each tick.",
                "GUI range: 0-10; higher NBT values are supported."));

        boolean enabled = data.getBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT);
        strengthField.active = enabled;
        addDoneBack(this::saveAndClose, this::back);
    }

    private TextFieldWidget numericField(int y, double value) {
        TextFieldWidget field = new TextFieldWidget(font, left + RIGHT_COLUMN_X, y,
                COLUMN_WIDTH, FIELD_HEIGHT, StringTextComponent.EMPTY);
        field.setMaxLength(64);
        // Set an existing NBT value first so mapper-edited values above 10 remain visible/preserved.
        field.setValue(format(value));
        field.setFilter(ClipbrushForceOptionsScreen::validGuiNumber);
        addButton(field);
        return field;
    }


    private static boolean validGuiNumber(String value) {
        if (value == null || value.isEmpty()) return true;
        if (!value.matches("[0-9]{0,2}(\\.[0-9]{0,3})?")) return false;
        try {
            return Double.parseDouble(value) <= 10.0D;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private void toggle() {
        saveFields();
        data.putBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT));
        minecraft.setScreen(new ClipbrushForceOptionsScreen(data));
    }

    private void cycleDirection() {
        saveFields();
        int v = ClipbrushZoneConfiguration.sanitizeDirection(data.getInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT));
        data.putInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,
                (v + 1) % (ClipbrushZoneConfiguration.FORCE_DIRECTION_ALL + 1));
        minecraft.setScreen(new ClipbrushForceOptionsScreen(data));
    }

    private void openPushFilters() {
        saveFields();
        minecraft.setScreen(new ClipbrushForceFilterScreen(data));
    }

    private void saveFields() {
        if (strengthField != null) {
            try {
                data.putDouble(ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT,
                        ClipbrushZoneConfiguration.clampForce(Double.parseDouble(strengthField.getValue())));
            } catch (NumberFormatException ignored) {}
        }
    }

    private void back() {
        saveFields();
        ClipbrushZoneScreen.openEditor(data);
    }

    private void saveAndClose() {
        saveFields();
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(
                new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private static String prettyMode(int mode) {
        if (mode == ClipbrushZoneConfiguration.FORCE_DIRECTION_ALL) return "All Directions";
        Direction d = Direction.from3DDataValue(mode);
        String n = d.getName();
        return n.substring(0, 1).toUpperCase(Locale.ROOT) + n.substring(1);
    }

    private static String format(double v) {
        if (v > 10.0D) return Double.toString(v);
        String s = String.format(Locale.ROOT, "%.3f", v);
        while (s.contains(".") && (s.endsWith("0") || s.endsWith("."))) s = s.substring(0, s.length() - 1);
        return s;
    }

    @Override public void onClose() { back(); }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { saveAndClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Force / Wind");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
