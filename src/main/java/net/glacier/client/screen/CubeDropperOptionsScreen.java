package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CubeTimerConfig;
import net.glacier.util.IcePickConfig;
import net.glacier.util.RedirectionCubeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Ordered per-cube timer/channel editor for multi-selection Cube Droppers. */
public final class CubeDropperOptionsScreen extends ClipbrushGuiBase {
    private static final int CUBE_ROW_HEIGHT = 32;
    private static final int FIRST_ROW_Y = 39;

    private final CompoundNBT originalData;
    private final CompoundNBT data;
    private final List<OptionState> states = new ArrayList<>();

    public CubeDropperOptionsScreen(CompoundNBT data) {
        super("Hammer - Cube Dropper - Cube Options");
        this.originalData = data == null ? new CompoundNBT() : data.copy();
        this.data = data == null ? new CompoundNBT() : data.copy();
    }

    @Override
    protected void init() {
        this.states.clear();
        if (this.minecraft != null && this.minecraft.level != null) {
            CubeDropperConfiguration.ensureCubeOptionsForSelection(this.minecraft.level, this.data);
        }

        List<String> selection = CubeDropperConfiguration.readSelectionList(this.data);
        List<CompoundNBT> options = CubeDropperConfiguration.readCubeOptions(this.data);
        int configurableCount = 0;
        for (int selectionIndex = 0; selectionIndex < selection.size(); selectionIndex++) {
            String id = selection.get(selectionIndex);
            CompoundNBT option = findOption(options, selectionIndex, id);
            if (option != null && CubeDropperConfiguration.isHammerConfigurableOption(option)) {
                configurableCount++;
            }
        }

        int height = 70 + Math.max(1, configurableCount) * CUBE_ROW_HEIGHT;
        begin(height);

        int visibleOrder = 0;
        for (int selectionIndex = 0; selectionIndex < selection.size(); selectionIndex++) {
            String id = selection.get(selectionIndex);
            CompoundNBT option = findOption(options, selectionIndex, id);
            if (option == null || !CubeDropperConfiguration.isHammerConfigurableOption(option)) continue;
            OptionState state = new OptionState(selectionIndex, selectionIndex + 1, id, option.copy());
            int y = this.top + FIRST_ROW_Y + visibleOrder * CUBE_ROW_HEIGHT;
            createControls(state, y);
            this.states.add(state);
            visibleOrder++;
        }

        int actionY = this.top + this.panelHeight - 28;
        this.addButton(new FlatButton(this.left + 24, actionY, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Done"), 0xFFFFFFFF, button -> commitAndReturn()));
        this.addButton(new FlatButton(this.left + PANEL_WIDTH - 24 - ACTION_WIDTH, actionY,
                ACTION_WIDTH, FIELD_HEIGHT, new StringTextComponent("Back"), 0xFFFFFFFF,
                button -> returnWithoutSaving()));
    }

    private void createControls(OptionState state, int y) {
        int controlY = y + 11;
        if (state.option.getBoolean("Timed")) {
            state.permanent = state.option.getBoolean("Permanent");
            state.minusButton = new FlatButton(this.left + 30, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), COLOR_LABEL, button -> changeTime(state, -1));
            this.addButton(state.minusButton);

            state.valueField = new TextFieldWidget(this.font, this.left + 57, controlY,
                    44, FIELD_HEIGHT, StringTextComponent.EMPTY);
            state.valueField.setMaxLength(3);
            state.valueField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,3}"));
            state.valueField.setValue(Integer.toString(Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                    state.option.contains("TimeSeconds") ? state.option.getInt("TimeSeconds") : 1))));
            this.addButton(state.valueField);

            state.plusButton = new FlatButton(this.left + 106, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), COLOR_LABEL, button -> changeTime(state, 1));
            this.addButton(state.plusButton);

            state.permanentButton = new FlatButton(this.left + 134, controlY, 76, FIELD_HEIGHT,
                    timerModeText(state), COLOR_LABEL, button -> togglePermanent(state));
            this.addButton(state.permanentButton);
            updateTimerState(state);
        } else if (state.option.getBoolean("ChannelCapable")) {
            state.valueField = new TextFieldWidget(this.font, this.left + 30, controlY,
                    180, FIELD_HEIGHT, StringTextComponent.EMPTY);
            state.valueField.setMaxLength(16);
            state.valueField.setValue(state.option.getString("Channel"));
            this.addButton(state.valueField);
        } else if (state.option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
            state.minusButton = new FlatButton(this.left + 30, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), COLOR_LABEL, button -> changeDistance(state, -1));
            this.addButton(state.minusButton);
            state.valueField = new TextFieldWidget(this.font, this.left + 57, controlY, 98, FIELD_HEIGHT, StringTextComponent.EMPTY);
            state.valueField.setMaxLength(2);
            state.valueField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,2}"));
            state.valueField.setValue(Integer.toString(RedirectionCubeConfig.clampLaserDistance(
                    state.option.contains(RedirectionCubeConfig.RANGE_VALUE_NBT, 99)
                            ? state.option.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT)
                            : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE)));
            this.addButton(state.valueField);
            state.plusButton = new FlatButton(this.left + 160, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), COLOR_LABEL, button -> changeDistance(state, 1));
            this.addButton(state.plusButton);
        } else if (state.option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
            state.minusButton = new FlatButton(this.left + 30, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), COLOR_LABEL, button -> changeDistance(state, -1));
            this.addButton(state.minusButton);
            state.valueField = new TextFieldWidget(this.font, this.left + 57, controlY, 98, FIELD_HEIGHT, StringTextComponent.EMPTY);
            state.valueField.setMaxLength(5);
            state.valueField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,2}(\\.[0-9]{0,2})?"));
            state.valueField.setValue(formatBendDistance(state.option.contains(RedirectionCubeConfig.BEND_VALUE_NBT, 99)
                    ? state.option.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT)
                    : RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE));
            this.addButton(state.valueField);
            state.plusButton = new FlatButton(this.left + 160, controlY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), COLOR_LABEL, button -> changeDistance(state, 1));
            this.addButton(state.plusButton);
        }
    }

    private void changeTime(OptionState state, int delta) {
        if (state == null || state.permanent || state.valueField == null) return;
        state.valueField.setValue(Integer.toString(Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                parsedTime(state) + Integer.signum(delta)))));
    }

    private int parsedTime(OptionState state) {
        if (state == null || state.valueField == null) return 1;
        try {
            return Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                    Integer.parseInt(state.valueField.getValue())));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private void changeDistance(OptionState state, int delta) {
        if (state == null || state.valueField == null) return;
        if (state.option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
            int current;
            try { current = Integer.parseInt(state.valueField.getValue()); }
            catch (NumberFormatException ignored) { current = RedirectionCubeConfig.DEFAULT_LASER_DISTANCE; }
            state.valueField.setValue(Integer.toString(RedirectionCubeConfig.clampLaserDistance(current + Integer.signum(delta))));
        } else if (state.option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
            double current;
            try { current = Double.parseDouble(state.valueField.getValue()); }
            catch (NumberFormatException ignored) { current = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE; }
            state.valueField.setValue(formatBendDistance(RedirectionCubeConfig.clampBendDistance(current + Integer.signum(delta))));
        }
    }

    private int parsedRange(OptionState state) {
        try { return RedirectionCubeConfig.clampLaserDistance(Integer.parseInt(state.valueField.getValue())); }
        catch (Exception ignored) { return RedirectionCubeConfig.DEFAULT_LASER_DISTANCE; }
    }

    private double parsedBend(OptionState state) {
        try { return RedirectionCubeConfig.clampBendDistance(Double.parseDouble(state.valueField.getValue())); }
        catch (Exception ignored) { return RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE; }
    }

    private static String formatBendDistance(double value) {
        double clean = RedirectionCubeConfig.clampBendDistance(value);
        return Math.abs(clean - Math.rint(clean)) < 0.0001D
                ? Integer.toString((int)Math.rint(clean)) : String.format(java.util.Locale.ROOT, "%.2f", clean);
    }

    private void togglePermanent(OptionState state) {
        if (state == null) return;
        state.permanent = !state.permanent;
        if (state.permanentButton != null) state.permanentButton.setMessage(timerModeText(state));
        updateTimerState(state);
    }

    private StringTextComponent timerModeText(OptionState state) {
        return new StringTextComponent(state.permanent ? "Permanent" : "Timed");
    }

    private void updateTimerState(OptionState state) {
        if (state.valueField != null) state.valueField.setEditable(!state.permanent);
        if (state.minusButton != null) state.minusButton.active = !state.permanent;
        if (state.plusButton != null) state.plusButton.active = !state.permanent;
    }

    private void commitAndReturn() {
        List<CompoundNBT> options = CubeDropperConfiguration.readCubeOptions(this.data);
        for (OptionState state : this.states) {
            CompoundNBT option = findOption(options, state.selectionIndex, state.entityId);
            if (option == null) continue;
            if (option.getBoolean("Timed")) {
                option.putBoolean("Permanent", state.permanent);
                option.putInt("TimeSeconds", parsedTime(state));
            }
            if (option.getBoolean("ChannelCapable") && state.valueField != null) {
                option.putString("Channel", IcePickConfig.sanitizeChannel(state.valueField.getValue()));
            }
            if (option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT) && state.valueField != null) {
                option.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, parsedRange(state));
            }
            if (option.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT) && state.valueField != null) {
                option.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, parsedBend(state));
            }
        }
        CubeDropperConfiguration.writeCubeOptions(this.data, options);
        CubeDropperConfiguration.projectSingleConfigurableOptionToLegacyFields(this.data);
        HammerScreen.open(this.data);
    }

    private void returnWithoutSaving() {
        HammerScreen.open(this.originalData);
    }

    @Override
    public void onClose() {
        returnWithoutSaving();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            commitAndReturn();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            returnWithoutSaving();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, "Options in drop order");
        int visibleOrder = 0;
        for (OptionState state : this.states) {
            int y = this.top + FIRST_ROW_Y + visibleOrder * CUBE_ROW_HEIGHT;
            renderOptionLabel(matrixStack, state, y);
            visibleOrder++;
        }
        if (this.states.isEmpty()) {
            drawCenteredString(matrixStack, this.font, "No selected cubes have Hammer options.",
                    this.left + PANEL_WIDTH / 2, this.top + 57, COLOR_LABEL);
        }
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    private void renderOptionLabel(MatrixStack matrixStack, OptionState state, int y) {
        ItemStack icon = CubeDropperSelectionScreen.iconForEntityId(state.entityId);
        if (!icon.isEmpty() && this.minecraft != null) {
            this.minecraft.getItemRenderer().renderAndDecorateItem(icon, this.left + 12, y - 3);
        }
        String name = icon.isEmpty() ? state.entityId : icon.getHoverName().getString();
        String suffix = state.option.getBoolean("Timed") ? " Time"
                : state.option.getBoolean("ChannelCapable") ? " Channel"
                : state.option.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT) ? " Laser Distance"
                : " Bend Distance";
        String label = state.dropOrder + ". " + name + suffix;
        this.font.draw(matrixStack, label, this.left + 32, y + 1, COLOR_ACCENT);
    }

    @Nullable
    private static CompoundNBT findOption(List<CompoundNBT> options, int selectionIndex, String id) {
        if (options == null || id == null) return null;
        CompoundNBT legacy = null;
        for (CompoundNBT option : options) {
            if (!id.equals(option.getString(CubeDropperConfiguration.OPTION_ENTITY_ID_NBT))) continue;
            if (option.contains(CubeDropperConfiguration.SELECTION_SLOT_NBT)
                    && option.getInt(CubeDropperConfiguration.SELECTION_SLOT_NBT) == selectionIndex) return option;
            if (!option.contains(CubeDropperConfiguration.SELECTION_SLOT_NBT) && legacy == null) legacy = option;
        }
        return legacy;
    }

    private static final class OptionState {
        final int selectionIndex;
        final int dropOrder;
        final String entityId;
        final CompoundNBT option;
        boolean permanent;
        @Nullable TextFieldWidget valueField;
        @Nullable FlatButton minusButton;
        @Nullable FlatButton plusButton;
        @Nullable FlatButton permanentButton;

        OptionState(int selectionIndex, int dropOrder, String entityId, CompoundNBT option) {
            this.selectionIndex = selectionIndex;
            this.dropOrder = dropOrder;
            this.entityId = entityId;
            this.option = option;
        }
    }
}
