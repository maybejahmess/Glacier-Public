package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CubeTimerConfig;
import net.glacier.util.RedirectionCubeConfig;
import net.glacier.util.IcePickConfig;
import net.glacier.util.FizzlerPortalResetConfiguration;
import net.glacier.util.AutoPortalHammerConfiguration;
import net.glacier.util.FaithPlateHammerConfiguration;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonConfiguration;
import net.glacier.common.sorted.trigger.PortalTriggerConfiguration;
import net.glacier.network.ClipbrushNetwork;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Channel, timer, turret friend-list, and Cube Dropper output editor. */
public final class HammerScreen extends Screen {
    private static final int PANEL_WIDTH = 270;
    private static final int FIELD_HEIGHT = 18;
    private static final int ROW_SPACING = 28;
    private static final int COLOR_SHADOW = 0x60000000;
    private static final int COLOR_BORDER = 0xFF8FEAFF;
    private static final int COLOR_BACKGROUND = 0xF20C1A20;
    private static final int COLOR_TITLE_BAR = 0xFF16333D;
    private static final int COLOR_ACCENT = 0xFF8FEAFF;
    private static final int COLOR_DIVIDER = 0x708FEAFF;
    private static final int COLOR_LABEL = 0xFFD8F7FF;
    private static final int COLOR_MUTED = 0xFF9EC6D0;
    private static final int COLOR_BUTTON_BORDER = 0xFF6FCFE6;
    private static final int COLOR_BUTTON = 0xFF071216;
    private static final int COLOR_BUTTON_HOVER = 0xFF183842;
    private static final int COLOR_BUTTON_DISABLED = 0xFF10191C;

    private final CompoundNBT data;
    private final List<String> friends = new ArrayList<>();
    private final List<String> selectedCubeIds = new ArrayList<>();
    private final List<Integer> selectedCubeCounts = new ArrayList<>();
    @Nullable private TextFieldWidget channelField;
    @Nullable private TextFieldWidget timeField;
    @Nullable private TextFieldWidget redirectionDistanceField;
    @Nullable private TextFieldWidget hyperfluidBendField;
    @Nullable private TextFieldWidget friendField;
    @Nullable private TextFieldWidget dropCountField; // Editable Total when exactly one Cube is selected.
    @Nullable private FlatButton dropCountDisplayButton;
    @Nullable private FlatButton permanentButton;
    @Nullable private FlatButton respawnModeButton;
    @Nullable private FlatButton clipPlayersButton;
    @Nullable private FlatButton clipCubesButton;
    @Nullable private FlatButton clipMobsButton;
    @Nullable private FlatButton clipOtherButton;
    @Nullable private FlatButton triggerTypeButton;
    private boolean permanent;
    private int dropCount;
    private final String initialDropCountText;
    private boolean respawnIndividually;
    private int cubeSelectionSlots;
    private boolean clipPlayers;
    private boolean clipCubes;
    private boolean clipMobs;
    private boolean clipOtherEntities;
    private int triggerDetectionMode; // 0 players, 1 mobs, 2 portals.
    private int left;
    private int top;
    private int panelHeight;
    private int friendListTop;
    private int scroll;

    private HammerScreen(CompoundNBT data) {
        super(new StringTextComponent("Hammer"));
        this.data = data == null ? new CompoundNBT() : data.copy();
        this.permanent = this.data.getBoolean("Permanent");
        this.dropCount = CubeDropperConfiguration.sanitizeRuntimeOutputCount(
                this.data.contains("DropCount") ? this.data.getInt("DropCount") : 1);
        this.respawnIndividually = this.data.getBoolean("RespawnIndividually");
        List<String> compactCubeIds = CubeDropperConfiguration.readSelectionList(this.data);
        int requestedSlots = this.data.contains(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT)
                ? this.data.getInt(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT)
                : compactCubeIds.size();
        this.cubeSelectionSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES,
                Math.max(requestedSlots, compactCubeIds.size())));
        this.selectedCubeIds.addAll(CubeDropperSelectionScreen.readDraftSelection(
                this.data, this.cubeSelectionSlots, compactCubeIds));
        List<Integer> compactCounts = CubeDropperConfiguration.readSelectionCounts(this.data, compactCubeIds.size());
        this.selectedCubeCounts.addAll(CubeDropperSelectionScreen.readDraftCounts(
                this.data, this.cubeSelectionSlots, this.selectedCubeIds, compactCounts));
        int quantityTotal = selectedQuantityTotal();
        if (quantityTotal > 0) this.dropCount = quantityTotal;
        // Cube Dropper option migration must never run on normal entity Hammer snapshots.
        if (this.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)
                && Minecraft.getInstance().level != null) {
            CubeDropperConfiguration.ensureCubeOptionsForSelection(Minecraft.getInstance().level, this.data);
            this.permanent = this.data.getBoolean("Permanent");
        }
        int selectedCount = CubeDropperSelectionScreen.compactSelection(this.selectedCubeIds).size();
        if (selectedCount > this.dropCount) this.dropCount = selectedCount;
        this.data.putInt(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT, this.cubeSelectionSlots);
        CubeDropperSelectionScreen.writeDraftSelection(this.data, this.selectedCubeIds, this.cubeSelectionSlots);
        CubeDropperSelectionScreen.writeDraftCounts(this.data, this.selectedCubeCounts, this.cubeSelectionSlots);
        this.initialDropCountText = Integer.toString(this.dropCount);
        this.clipPlayers = this.data.getBoolean("BlockPlayers");
        this.clipCubes = this.data.getBoolean("BlockCubes");
        this.clipMobs = this.data.getBoolean("BlockMobs");
        this.clipOtherEntities = this.data.getBoolean("BlockOtherEntities");
        String triggerMode = this.data.getString(PortalTriggerConfiguration.TYPE_NBT);
        this.triggerDetectionMode = "portal".equalsIgnoreCase(triggerMode) ? 2
                : "mob".equalsIgnoreCase(triggerMode) ? 1 : 0;
        ListNBT list = this.data.getList("Friends", 8);
        for (int i = 0; i < list.size(); i++) {
            String name = list.getString(i).trim();
            if (!name.isEmpty()) this.friends.add(name);
        }
    }

    public static void open(CompoundNBT data) {
        if (data != null && data.getBoolean(ClipbrushZoneConfiguration.TARGET_CLIPBRUSH_NBT)) {
            ClipbrushZoneScreen.open(data);
            return;
        }
        if (data != null && data.getBoolean(PortalTriggerConfiguration.TARGET_TRIGGER_NBT)) {
            PortalTriggerScreen.open(data);
            return;
        }
        if (data != null && data.getBoolean(FizzlerPortalResetConfiguration.TARGET_FIZZLER_NBT)) {
            FizzlerPortalResetScreen.open(data);
            return;
        }
        if (data != null && data.getBoolean(AutoPortalHammerConfiguration.TARGET_AUTOPORTAL_NBT)) {
            AutoPortalHammerScreen.open(data);
            return;
        }
        if (data != null && data.getBoolean(FaithPlateHammerConfiguration.TARGET_FAITH_PLATE_NBT)) {
            FaithPlateHammerScreen.open(data);
            return;
        }
        Minecraft.getInstance().setScreen(new HammerScreen(data));
    }

    private boolean channelMode() { return this.data.getBoolean("ChannelCapable"); }
    private boolean timedMode() { return this.data.getBoolean("Timed"); }
    private boolean redirectionRangeMode() { return this.data.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT); }
    private boolean hyperfluidBendMode() { return this.data.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT); }
    private boolean dropperMode() { return this.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT); }
    private boolean cubeSpecificButtonMode() {
        return this.data.getBoolean(CubeSpecificSuperButtonConfiguration.TARGET_BUTTON_NBT);
    }
    private boolean cubeSelectionMode() { return dropperMode() || cubeSpecificButtonMode(); }
    private boolean multiCubeOptionsMode() {
        return dropperMode() && CubeDropperConfiguration.countConfigurableCubeOptions(this.data) > 1;
    }
    private boolean clipbrushMode() { return this.data.getBoolean(ClipbrushZoneConfiguration.TARGET_CLIPBRUSH_NBT); }
    private boolean triggerMode() { return this.data.getBoolean(PortalTriggerConfiguration.TARGET_TRIGGER_NBT); }
    private boolean friendlyMode() {
        return this.data.getBoolean("Turret")
                && (this.data.getInt("Flags") & IcePickConfig.FRIENDLY) != 0;
    }

    @Override
    protected void init() {
        int rows = (channelMode() ? 1 : 0) + (timedMode() ? 1 : 0)
                + (redirectionRangeMode() ? 1 : 0) + (hyperfluidBendMode() ? 1 : 0)
                + (dropperMode() ? 3 + (multiCubeOptionsMode() ? 1 : 0) : 0)
                + (cubeSpecificButtonMode() ? 1 : 0)
                + (clipbrushMode() ? 6 : 0) + (triggerMode() ? 2 : 0);
        if (this.data.getBoolean("Turret")) rows++;
        this.panelHeight = 78 + rows * ROW_SPACING + (friendlyMode() ? 92 : 0);
        this.panelHeight = Math.max(128, this.panelHeight);
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = (this.height - this.panelHeight) / 2;
        int rowY = this.top + 34;

        if (channelMode()) {
            this.channelField = new TextFieldWidget(this.font, this.left + 92, rowY,
                    160, FIELD_HEIGHT, StringTextComponent.EMPTY);
            this.channelField.setMaxLength(16);
            this.channelField.setValue(this.data.getString("Channel"));
            this.addButton(this.channelField);
            rowY += ROW_SPACING;
        }

        if (timedMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), button -> changeTime(-1)));
            this.timeField = new TextFieldWidget(this.font, this.left + 118, rowY,
                    48, FIELD_HEIGHT, StringTextComponent.EMPTY);
            this.timeField.setMaxLength(3);
            this.timeField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,3}"));
            this.timeField.setValue(Integer.toString(Math.max(1,
                    Math.min(CubeTimerConfig.MAX_SECONDS, this.data.getInt("TimeSeconds")))));
            this.addButton(this.timeField);
            this.addButton(new FlatButton(this.left + 170, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), button -> changeTime(1)));
            this.permanentButton = new FlatButton(this.left + 198, rowY, 54, FIELD_HEIGHT,
                    permanentText(), button -> togglePermanent());
            this.addButton(this.permanentButton);
            updateTimerControls();
            rowY += ROW_SPACING;
        }

        if (redirectionRangeMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), button -> changeRedirectionDistance(-1)));
            this.redirectionDistanceField = new TextFieldWidget(this.font, this.left + 118, rowY,
                    108, FIELD_HEIGHT, StringTextComponent.EMPTY);
            this.redirectionDistanceField.setMaxLength(2);
            this.redirectionDistanceField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,2}"));
            this.redirectionDistanceField.setValue(Integer.toString(RedirectionCubeConfig.clampLaserDistance(
                    this.data.contains(RedirectionCubeConfig.RANGE_VALUE_NBT, 99)
                            ? this.data.getInt(RedirectionCubeConfig.RANGE_VALUE_NBT)
                            : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE)));
            this.addButton(this.redirectionDistanceField);
            this.addButton(new FlatButton(this.left + 230, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), button -> changeRedirectionDistance(1)));
            rowY += ROW_SPACING;
        }

        if (hyperfluidBendMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("-"), button -> changeHyperfluidBendDistance(-1)));
            this.hyperfluidBendField = new TextFieldWidget(this.font, this.left + 118, rowY,
                    108, FIELD_HEIGHT, StringTextComponent.EMPTY);
            this.hyperfluidBendField.setMaxLength(5);
            this.hyperfluidBendField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,2}(\\.[0-9]{0,2})?"));
            this.hyperfluidBendField.setValue(formatDistance(this.data.contains(RedirectionCubeConfig.BEND_VALUE_NBT, 99)
                    ? this.data.getDouble(RedirectionCubeConfig.BEND_VALUE_NBT)
                    : RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE));
            this.addButton(this.hyperfluidBendField);
            this.addButton(new FlatButton(this.left + 230, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), button -> changeHyperfluidBendDistance(1)));
            rowY += ROW_SPACING;
        }

        if (dropperMode()) {
            if (singleSelectedCubeQuantityMode()) {
                this.addButton(new FlatButton(this.left + 92, rowY, 22, FIELD_HEIGHT,
                        new StringTextComponent("-"), button -> changeSingleSelectedCubeQuantity(-1)));
                this.dropCountField = new TextFieldWidget(this.font, this.left + 118, rowY,
                        108, FIELD_HEIGHT, StringTextComponent.EMPTY);
                // Runtime NBT quantities are uncapped.
                this.dropCountField.setMaxLength(10);
                this.dropCountField.setFilter(value -> value.isEmpty() || value.matches("[0-9]{0,10}"));
                this.dropCountField.setValue(Integer.toString(Math.max(1, selectedQuantityTotal())));
                this.addButton(this.dropCountField);
                this.addButton(new FlatButton(this.left + 230, rowY, 22, FIELD_HEIGHT,
                        new StringTextComponent("+"), button -> changeSingleSelectedCubeQuantity(1)));
            } else {
                this.dropCountDisplayButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                        totalCountText(), button -> { });
                this.dropCountDisplayButton.active = false;
                this.addButton(this.dropCountDisplayButton);
            }
            rowY += ROW_SPACING;

            this.respawnModeButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    respawnModeText(), button -> toggleRespawnMode());
            this.addButton(this.respawnModeButton);
            rowY += ROW_SPACING;

            this.addButton(new FlatButton(this.left + 92, rowY, 18, FIELD_HEIGHT,
                    new StringTextComponent("-"), button -> changeCubeSelectionSlots(-1)));
            this.addButton(new FlatButton(this.left + 230, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), button -> changeCubeSelectionSlots(1)));
            rowY += ROW_SPACING;

            if (multiCubeOptionsMode()) {
                this.addButton(new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                        new StringTextComponent("Cube Options >"), button -> openCubeOptions()));
                rowY += ROW_SPACING;
            }
        }

        if (cubeSpecificButtonMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 18, FIELD_HEIGHT,
                    new StringTextComponent("-"), button -> changeCubeSelectionSlots(-1)));
            this.addButton(new FlatButton(this.left + 230, rowY, 22, FIELD_HEIGHT,
                    new StringTextComponent("+"), button -> changeCubeSelectionSlots(1)));
            rowY += ROW_SPACING;
        }

        if (clipbrushMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    new StringTextComponent(this.data.getBoolean("HasBoundary") ? "Edit Boundary" : "Set Boundary"),
                    button -> beginBoundarySelection()));
            rowY += ROW_SPACING;

            this.clipPlayersButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    clipStateText(this.clipPlayers), button -> {
                        this.clipPlayers = !this.clipPlayers;
                        this.clipPlayersButton.setMessage(clipStateText(this.clipPlayers));
                    });
            this.addButton(this.clipPlayersButton);
            rowY += ROW_SPACING;

            this.clipCubesButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    clipStateText(this.clipCubes), button -> {
                        this.clipCubes = !this.clipCubes;
                        this.clipCubesButton.setMessage(clipStateText(this.clipCubes));
                    });
            this.addButton(this.clipCubesButton);
            rowY += ROW_SPACING;

            this.clipMobsButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    clipStateText(this.clipMobs), button -> {
                        this.clipMobs = !this.clipMobs;
                        this.clipMobsButton.setMessage(clipStateText(this.clipMobs));
                    });
            this.addButton(this.clipMobsButton);
            rowY += ROW_SPACING;

            this.clipOtherButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    clipStateText(this.clipOtherEntities), button -> {
                        this.clipOtherEntities = !this.clipOtherEntities;
                        this.clipOtherButton.setMessage(clipStateText(this.clipOtherEntities));
                    });
            this.addButton(this.clipOtherButton);
            rowY += ROW_SPACING;

            this.addButton(new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    new StringTextComponent("Portal Block Options"),
                    button -> openClipbrushPortalBlockOptions()));
            rowY += ROW_SPACING;
        }

        if (triggerMode()) {
            this.addButton(new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    new StringTextComponent(this.data.getBoolean("HasBoundary") ? "Edit Boundary" : "Set Boundary"),
                    button -> beginPortalTriggerBoundarySelection()));
            rowY += ROW_SPACING;

            this.triggerTypeButton = new FlatButton(this.left + 92, rowY, 160, FIELD_HEIGHT,
                    triggerTypeText(), button -> {
                        this.triggerDetectionMode = (this.triggerDetectionMode + 1) % 3;
                        this.triggerTypeButton.setMessage(triggerTypeText());
                    });
            this.addButton(this.triggerTypeButton);
            rowY += ROW_SPACING;
        }

        if (friendlyMode()) {
            this.friendField = new TextFieldWidget(this.font, this.left + 92, rowY,
                    104, FIELD_HEIGHT, StringTextComponent.EMPTY);
            this.friendField.setMaxLength(16);
            this.addButton(this.friendField);
            this.addButton(new FlatButton(this.left + 202, rowY, 50, FIELD_HEIGHT,
                    new StringTextComponent("Add"), button -> addPlayer()));
            this.friendListTop = rowY + 24;
            rowY += 116;
        } else if (this.data.getBoolean("Turret")) {
            rowY += ROW_SPACING;
        }

        int actionY = this.top + this.panelHeight - 27;
        this.addButton(new FlatButton(this.left + 36, actionY, 88, FIELD_HEIGHT,
                new StringTextComponent("Done"), button -> saveAndClose()));
        this.addButton(new FlatButton(this.left + PANEL_WIDTH - 124, actionY, 88, FIELD_HEIGHT,
                new StringTextComponent("Cancel"), button -> onClose()));
    }

    private int parsedRedirectionDistance() {
        if (this.redirectionDistanceField == null) return RedirectionCubeConfig.DEFAULT_LASER_DISTANCE;
        try {
            return RedirectionCubeConfig.clampLaserDistance(Integer.parseInt(this.redirectionDistanceField.getValue()));
        } catch (NumberFormatException ignored) {
            return RedirectionCubeConfig.DEFAULT_LASER_DISTANCE;
        }
    }

    private void changeRedirectionDistance(int delta) {
        if (this.redirectionDistanceField == null) return;
        this.redirectionDistanceField.setValue(Integer.toString(RedirectionCubeConfig.clampLaserDistance(
                parsedRedirectionDistance() + Integer.signum(delta))));
    }

    private double parsedHyperfluidBendDistance() {
        if (this.hyperfluidBendField == null) return RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
        try {
            return RedirectionCubeConfig.clampBendDistance(Double.parseDouble(this.hyperfluidBendField.getValue()));
        } catch (NumberFormatException ignored) {
            return RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
        }
    }

    private void changeHyperfluidBendDistance(int delta) {
        if (this.hyperfluidBendField == null) return;
        this.hyperfluidBendField.setValue(formatDistance(RedirectionCubeConfig.clampBendDistance(
                parsedHyperfluidBendDistance() + Integer.signum(delta))));
    }

    private static String formatDistance(double value) {
        double clean = RedirectionCubeConfig.clampBendDistance(value);
        return Math.abs(clean - Math.rint(clean)) < 0.0001D
                ? Integer.toString((int)Math.rint(clean)) : String.format(java.util.Locale.ROOT, "%.2f", clean);
    }

    private ITextComponent permanentText() {
        return new StringTextComponent(this.permanent ? "Permanent" : "Timed");
    }

    private void togglePermanent() {
        this.permanent = !this.permanent;
        if (this.permanentButton != null) this.permanentButton.setMessage(permanentText());
        updateTimerControls();
    }

    private void updateTimerControls() {
        if (this.timeField != null) this.timeField.setEditable(!this.permanent);
    }

    private int parsedTime() {
        if (this.timeField == null) return 1;
        try {
            return Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                    Integer.parseInt(this.timeField.getValue())));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private void changeTime(int delta) {
        if (this.permanent || this.timeField == null) return;
        this.timeField.setValue(Integer.toString(Math.max(1,
                Math.min(CubeTimerConfig.MAX_SECONDS, parsedTime() + delta))));
    }

    private int selectedQuantityTotal() {
        int total = 0;
        for (int i = 0; i < this.selectedCubeIds.size(); i++) {
            String id = this.selectedCubeIds.get(i);
            if (id == null || id.trim().isEmpty()) continue;
            total += i < this.selectedCubeCounts.size() ? Math.max(1, this.selectedCubeCounts.get(i)) : 1;
        }
        return total;
    }

    private int occupiedSelectionCount() {
        int count = 0;
        for (String id : this.selectedCubeIds) {
            if (id != null && !id.trim().isEmpty()) count++;
        }
        return count;
    }

    private boolean singleSelectedCubeQuantityMode() {
        return dropperMode() && occupiedSelectionCount() == 1;
    }

    private ITextComponent totalCountText() {
        return new StringTextComponent(Math.max(0, selectedQuantityTotal()) + " / "
                + CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT);
    }

    private ITextComponent singleTotalCountText() {
        return new StringTextComponent(Integer.toString(Math.max(1, selectedQuantityTotal())));
    }

    private void refreshTotalCountDisplay() {
        this.dropCount = Math.max(1, selectedQuantityTotal());
        this.data.putInt("DropCount", this.dropCount);
        if (singleSelectedCubeQuantityMode() && this.dropCountField != null) {
            // Do not overwrite characters while the player is actively typing.
            if (!this.dropCountField.isFocused()) {
                this.dropCountField.setValue(Integer.toString(this.dropCount));
            }
        } else if (this.dropCountDisplayButton != null) {
            this.dropCountDisplayButton.setMessage(totalCountText());
        }
    }

    private int singleOccupiedSelectionIndex() {
        if (!singleSelectedCubeQuantityMode()) return -1;
        for (int i = 0; i < this.selectedCubeIds.size(); i++) {
            String id = this.selectedCubeIds.get(i);
            if (id != null && !id.trim().isEmpty()) return i;
        }
        return -1;
    }

    private int parsedSingleSelectedCubeQuantity() {
        int occupied = singleOccupiedSelectionIndex();
        int fallback = occupied >= 0 && occupied < this.selectedCubeCounts.size()
                ? Math.max(1, this.selectedCubeCounts.get(occupied)) : 1;
        if (this.dropCountField == null) return fallback;
        String raw = this.dropCountField.getValue().trim();
        if (raw.isEmpty()) return fallback;
        try {
            int parsed = Integer.parseInt(raw);
            // Preserve an externally authored runtime quantity above the GUI ceiling when untouched.
            if (fallback > CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT
                    && raw.equals(this.initialDropCountText)) return fallback;
            return Math.max(1, Math.min(CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT, parsed));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private void applySingleSelectedCubeQuantityField() {
        if (!singleSelectedCubeQuantityMode() || this.dropCountField == null) return;
        int occupied = singleOccupiedSelectionIndex();
        if (occupied < 0) return;
        while (this.selectedCubeCounts.size() <= occupied) this.selectedCubeCounts.add(1);
        int value = parsedSingleSelectedCubeQuantity();
        this.selectedCubeCounts.set(occupied, value);
        this.dropCount = value;
        this.dropCountField.setValue(Integer.toString(value));
        syncCubeSelectionDraft();
    }

    private void changeSingleSelectedCubeQuantity(int delta) {
        if (!singleSelectedCubeQuantityMode()) return;
        int occupied = singleOccupiedSelectionIndex();
        if (occupied < 0) return;
        while (this.selectedCubeCounts.size() <= occupied) this.selectedCubeCounts.add(1);

        // If the player typed a number and immediately clicks +/- use the typed number as the starting point rather than the previously saved count.
        int current = this.dropCountField != null
                ? parsedSingleSelectedCubeQuantity()
                : Math.max(1, this.selectedCubeCounts.get(occupied));
        int next = Math.max(1, Math.min(CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT,
                current + Integer.signum(delta)));
        this.selectedCubeCounts.set(occupied, next);
        this.dropCount = next;
        if (this.dropCountField != null) this.dropCountField.setValue(Integer.toString(next));
        syncCubeSelectionDraft();
    }

    private void changeDropCount(int delta) {
        int previous = parsedGuiDropCount();
        int current = Math.max(1, Math.min(CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT,
                previous + Integer.signum(delta)));
        this.dropCount = current;
        if (this.dropCountField != null) {
            this.dropCountField.setValue(Integer.toString(current));
        }
        trimCubeSelectionToCount(current);
        if (current < previous) {
            this.cubeSelectionSlots = Math.max(1, Math.min(this.cubeSelectionSlots, current));
            while (this.selectedCubeIds.size() > this.cubeSelectionSlots) {
                this.selectedCubeIds.remove(this.selectedCubeIds.size() - 1);
            }
            syncCubeSelectionDraft();
        }
    }

    private void changeCubeSelectionSlots(int delta) {
        applySingleSelectedCubeQuantityField();
        int next = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES,
                this.cubeSelectionSlots + Integer.signum(delta)));
        if (next == this.cubeSelectionSlots) return;
        this.cubeSelectionSlots = next;
        while (this.selectedCubeIds.size() > this.cubeSelectionSlots) {
            this.selectedCubeIds.remove(this.selectedCubeIds.size() - 1);
            if (!this.selectedCubeCounts.isEmpty()) this.selectedCubeCounts.remove(this.selectedCubeCounts.size() - 1);
        }
        while (this.selectedCubeIds.size() < this.cubeSelectionSlots) {
            this.selectedCubeIds.add("");
            this.selectedCubeCounts.add(1);
        }
        while (this.selectedCubeCounts.size() < this.cubeSelectionSlots) this.selectedCubeCounts.add(1);
        syncCubeSelectionDraft();
    }

    private void trimCubeSelectionToCount(int count) {
        int keep = Math.max(1, count);
        while (CubeDropperSelectionScreen.compactSelection(this.selectedCubeIds).size() > keep) {
            for (int i = this.selectedCubeIds.size() - 1; i >= 0; i--) {
                String id = this.selectedCubeIds.get(i);
                if (id != null && !id.trim().isEmpty()) {
                    this.selectedCubeIds.set(i, "");
                    break;
                }
            }
        }
        syncCubeSelectionDraft();
    }

    private void syncCubeSelectionDraft() {
        List<String> compact = CubeDropperSelectionScreen.compactSelection(this.selectedCubeIds);
        CubeDropperConfiguration.writeSelectionList(this.data, compact);
        CubeDropperSelectionScreen.writeDraftSelection(this.data, this.selectedCubeIds, this.cubeSelectionSlots);
        this.data.putInt(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT, this.cubeSelectionSlots);
        if (cubeSpecificButtonMode()) {
            this.data.remove(CubeDropperConfiguration.CUBE_QUANTITIES_NBT);
            this.data.remove(CubeDropperSelectionScreen.DRAFT_COUNTS_NBT);
            this.data.remove("DropCount");
            return;
        }

        List<Integer> compactCounts = CubeDropperSelectionScreen.compactCounts(
                this.selectedCubeIds, this.selectedCubeCounts);
        CubeDropperConfiguration.writeSelectionCounts(this.data, compactCounts, compact.size());
        CubeDropperSelectionScreen.writeDraftCounts(this.data, this.selectedCubeCounts, this.cubeSelectionSlots);
        refreshTotalCountDisplay();
        if (this.minecraft != null && this.minecraft.level != null) {
            CubeDropperConfiguration.ensureCubeOptionsForSelection(this.minecraft.level, this.data);
        }
    }

    private void syncSingleDropperOptionControls() {
        if (!dropperMode() || multiCubeOptionsMode()) return;
        List<CompoundNBT> options = CubeDropperConfiguration.readCubeOptions(this.data);
        CompoundNBT target = null;
        for (CompoundNBT option : options) {
            if (option.getBoolean("Timed") || option.getBoolean("ChannelCapable")) {
                target = option;
                break;
            }
        }
        if (target == null) return;
        if (target.getBoolean("ChannelCapable") && this.channelField != null) {
            target.putString("Channel", IcePickConfig.sanitizeChannel(this.channelField.getValue()));
        }
        if (target.getBoolean("Timed") && this.timeField != null) {
            target.putBoolean("Permanent", this.permanent);
            target.putInt("TimeSeconds", parsedTime());
        }
        if (target.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT) && this.redirectionDistanceField != null) {
            target.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, parsedRedirectionDistance());
        }
        if (target.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT) && this.hyperfluidBendField != null) {
            target.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, parsedHyperfluidBendDistance());
        }
        CubeDropperConfiguration.writeCubeOptions(this.data, options);
        CubeDropperConfiguration.projectSingleConfigurableOptionToLegacyFields(this.data);
    }

    private void openCubeOptions() {
        if (!multiCubeOptionsMode() || this.minecraft == null) return;
        syncDropperDataForSubmenu();
        this.minecraft.setScreen(new CubeDropperOptionsScreen(this.data));
    }

    private void syncDropperDataForSubmenu() {
        applySingleSelectedCubeQuantityField();
        syncSingleDropperOptionControls();
        syncCubeSelectionDraft();
        this.data.putInt("DropCount", Math.max(1, selectedQuantityTotal()));
        this.data.putBoolean("RespawnIndividually", this.respawnIndividually);
        if (this.channelField != null) this.data.putString("Channel", this.channelField.getValue());
        if (timedMode()) {
            this.data.putBoolean("Permanent", this.permanent);
            this.data.putInt("TimeSeconds", parsedTime());
        }
        if (redirectionRangeMode()) {
            this.data.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, parsedRedirectionDistance());
        }
        if (hyperfluidBendMode()) {
            this.data.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, parsedHyperfluidBendDistance());
        }
    }

    private void openCubeSelection(int slotIndex) {
        if (!cubeSelectionMode() || this.minecraft == null) return;
        if (dropperMode()) syncDropperDataForSubmenu();
        else syncCubeSelectionDraft();
        int safeSlot = Math.max(0, Math.min(this.cubeSelectionSlots - 1, slotIndex));
        this.minecraft.setScreen(new CubeDropperSelectionScreen(this.data, safeSlot));
    }

    private int parsedGuiDropCount() {
        if (this.dropCountField == null) {
            return Math.max(1, Math.min(CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT, this.dropCount));
        }
        try {
            return Math.max(1, Math.min(CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT,
                    Integer.parseInt(this.dropCountField.getValue())));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    /** Preserve an externally-authored count above the GUI ceiling when the field was left untouched. */
    private int parsedDropCountForSave() {
        if (this.dropCountField == null) return this.dropCount;
        String raw = this.dropCountField.getValue().trim();
        if (this.dropCount > CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT
                && raw.equals(this.initialDropCountText)) {
            return this.dropCount;
        }
        return parsedGuiDropCount();
    }

    private ITextComponent respawnModeText() {
        return new StringTextComponent(this.respawnIndividually
                ? "Replace each broken cube"
                : "Wait until all are broken");
    }

    private void toggleRespawnMode() {
        this.respawnIndividually = !this.respawnIndividually;
        if (this.respawnModeButton != null) {
            this.respawnModeButton.setMessage(respawnModeText());
        }
    }

    private ITextComponent clipStateText(boolean blocked) {
        return new StringTextComponent(blocked ? "BLOCKED" : "PASS");
    }

    private ITextComponent triggerTypeText() {
        return new StringTextComponent(this.triggerDetectionMode == 2 ? "PORTALS"
                : this.triggerDetectionMode == 1 ? "MOBS" : "PLAYERS");
    }

    private void writeClipbrushData() {
        if (!clipbrushMode()) return;
        this.data.putBoolean("BlockPlayers", this.clipPlayers);
        this.data.putBoolean("BlockCubes", this.clipCubes);
        this.data.putBoolean("BlockMobs", this.clipMobs);
        this.data.putBoolean("BlockOtherEntities", this.clipOtherEntities);
    }

    private void openClipbrushPortalBlockOptions() {
        if (!clipbrushMode() || this.minecraft == null) return;
        writeClipbrushData();
        this.minecraft.setScreen(new ClipbrushPortalOptionsScreen(this.data));
    }

    private void beginBoundarySelection() {
        if (!clipbrushMode()) return;
        writeClipbrushData();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(
                this.data.getInt("EntityId"), this.data));
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.StartSelectionRequestPacket(
                BlockPos.of(this.data.getLong(ClipbrushZoneConfiguration.TARGET_POS_NBT))));
        this.onClose();
    }

    private void writePortalTriggerData() {
        if (!triggerMode()) return;
        this.data.putString(PortalTriggerConfiguration.TYPE_NBT,
                this.triggerDetectionMode == 2 ? "portal"
                        : this.triggerDetectionMode == 1 ? "mob" : "player");
    }

    private void beginPortalTriggerBoundarySelection() {
        if (!triggerMode()) return;
        writePortalTriggerData();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(
                this.data.getInt("EntityId"), this.data));
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.StartPortalTriggerSelectionPacket(
                BlockPos.of(this.data.getLong(PortalTriggerConfiguration.TARGET_POS_NBT))));
        this.onClose();
    }

    private void addPlayer() {
        if (!friendlyMode() || this.friendField == null) return;
        String value = this.friendField.getValue().trim();
        if (value.isEmpty()) return;
        if (value.length() > 16) value = value.substring(0, 16);
        for (String name : this.friends) {
            if (name.equalsIgnoreCase(value)) {
                this.friendField.setValue("");
                return;
            }
        }
        this.friends.add(value);
        this.friendField.setValue("");
        this.scroll = Math.max(0, this.friends.size() - visibleFriendRows());
    }

    private int visibleFriendRows() { return 4; }

    private void saveAndClose() {
        applySingleSelectedCubeQuantityField();
        syncSingleDropperOptionControls();
        if (this.channelField != null) this.data.putString("Channel", this.channelField.getValue());
        if (timedMode()) {
            this.data.putBoolean("Permanent", this.permanent);
            this.data.putInt("TimeSeconds", parsedTime());
        }
        if (redirectionRangeMode()) this.data.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, parsedRedirectionDistance());
        if (hyperfluidBendMode()) this.data.putDouble(RedirectionCubeConfig.BEND_VALUE_NBT, parsedHyperfluidBendDistance());
        if (dropperMode()) {
            // Only the main Cube Dropper Done button commits the edit layout.
            List<String> compact = CubeDropperSelectionScreen.compactSelection(this.selectedCubeIds);
            List<Integer> compactCounts = CubeDropperSelectionScreen.compactCounts(
                    this.selectedCubeIds, this.selectedCubeCounts);
            this.selectedCubeIds.clear();
            this.selectedCubeIds.addAll(compact);
            this.selectedCubeCounts.clear();
            this.selectedCubeCounts.addAll(compactCounts);
            this.cubeSelectionSlots = Math.max(1, Math.min(
                    CubeDropperConfiguration.MAX_SELECTED_CUBES, compact.size()));
            while (this.selectedCubeIds.size() < this.cubeSelectionSlots) this.selectedCubeIds.add("");
            while (this.selectedCubeCounts.size() < this.cubeSelectionSlots) this.selectedCubeCounts.add(1);

            this.dropCount = Math.max(1, CubeDropperConfiguration.selectionCountTotal(compactCounts));
            this.data.putInt("DropCount", this.dropCount);
            this.data.putBoolean("RespawnIndividually", this.respawnIndividually);
            CubeDropperConfiguration.writeSelectionList(this.data, compact);
            CubeDropperConfiguration.writeSelectionCounts(this.data, compactCounts, compact.size());
            this.data.putInt(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT, this.cubeSelectionSlots);
            this.data.remove(CubeDropperSelectionScreen.DRAFT_SELECTION_NBT);
            this.data.remove(CubeDropperSelectionScreen.DRAFT_COUNTS_NBT);
        }
        if (cubeSpecificButtonMode()) {
            List<String> compact = CubeDropperSelectionScreen.compactSelection(this.selectedCubeIds);
            CubeDropperConfiguration.writeSelectionList(this.data, compact);
            this.data.putInt(CubeDropperSelectionScreen.SELECTION_SLOTS_NBT,
                    Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, this.cubeSelectionSlots)));
            this.data.remove(CubeDropperConfiguration.CUBE_QUANTITIES_NBT);
            this.data.remove(CubeDropperSelectionScreen.DRAFT_SELECTION_NBT);
            this.data.remove(CubeDropperSelectionScreen.DRAFT_COUNTS_NBT);
            this.data.remove("DropCount");
        }
        writeClipbrushData();
        writePortalTriggerData();
        ListNBT list = new ListNBT();
        for (String name : this.friends) list.add(StringNBT.valueOf(name));
        this.data.put("Friends", list);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(
                this.data.getInt("EntityId"), this.data));
        this.onClose();
    }

    private int cubeSelectionRowY() {
        int y = this.top + 34;
        if (channelMode()) y += ROW_SPACING;
        if (timedMode()) y += ROW_SPACING;
        if (redirectionRangeMode()) y += ROW_SPACING;
        if (hyperfluidBendMode()) y += ROW_SPACING;
        if (dropperMode()) y += ROW_SPACING * 2; // Total + Respawn before Selection.
        return y;
    }

    private boolean clickCubeSelectionSlot(double mouseX, double mouseY) {
        if (!cubeSelectionMode()) return false;
        int y = cubeSelectionRowY();
        int startX = this.left + 114;
        int slot = 20;
        int gap = 3;
        for (int i = 0; i < this.cubeSelectionSlots; i++) {
            int x = startX + i * (slot + gap);
            if (mouseX >= x && mouseX < x + slot && mouseY >= y && mouseY < y + slot) {
                openCubeSelection(i);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && clickCubeSelectionSlot(mouseX, mouseY)) return true;
        boolean dropCountWasFocused = this.dropCountField != null && this.dropCountField.isFocused();
        if (button == 0 && friendlyMode() && this.friendListTop > 0
                && mouseX >= this.left + 18 && mouseX < this.left + PANEL_WIDTH - 18
                && mouseY >= this.friendListTop && mouseY < this.friendListTop + visibleFriendRows() * 16) {
            int row = (int)((mouseY - this.friendListTop) / 16.0D);
            int index = this.scroll + row;
            if (index >= 0 && index < this.friends.size()) {
                this.friends.remove(index);
                this.scroll = Math.min(this.scroll, Math.max(0, this.friends.size() - visibleFriendRows()));
                return true;
            }
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (dropCountWasFocused && this.dropCountField != null && !this.dropCountField.isFocused()) {
            if (singleSelectedCubeQuantityMode()) {
                applySingleSelectedCubeQuantityField();
            } else {
                String raw = this.dropCountField.getValue().trim();
                if (this.dropCount <= CubeDropperConfiguration.GUI_MAX_OUTPUT_COUNT
                        || !raw.equals(this.initialDropCountText)) {
                    int previous = this.dropCount;
                    this.dropCount = parsedGuiDropCount();
                    this.dropCountField.setValue(Integer.toString(this.dropCount));
                    trimCubeSelectionToCount(this.dropCount);
                    if (this.dropCount < previous) {
                        this.cubeSelectionSlots = Math.max(1, Math.min(this.cubeSelectionSlots, this.dropCount));
                        while (this.selectedCubeIds.size() > this.cubeSelectionSlots) {
                            this.selectedCubeIds.remove(this.selectedCubeIds.size() - 1);
                        }
                        syncCubeSelectionDraft();
                    }
                }
            }
        }
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (friendlyMode() && this.friends.size() > visibleFriendRows()) {
            int max = this.friends.size() - visibleFriendRows();
            this.scroll = Math.max(0, Math.min(max, this.scroll + (delta > 0.0D ? -1 : 1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.friendField != null && this.friendField.isFocused()
                    && !this.friendField.getValue().trim().isEmpty()) addPlayer();
            else saveAndClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(matrixStack);
        int right = this.left + PANEL_WIDTH;
        int bottom = this.top + this.panelHeight;
        fill(matrixStack, this.left + 3, this.top + 3, right + 3, bottom + 3, COLOR_SHADOW);
        fill(matrixStack, this.left, this.top, right, bottom, COLOR_BORDER);
        fill(matrixStack, this.left + 1, this.top + 1, right - 1, bottom - 1, COLOR_BACKGROUND);
        fill(matrixStack, this.left + 1, this.top + 1, right - 1, this.top + 20, COLOR_TITLE_BAR);
        fill(matrixStack, this.left + 1, this.top + 20, right - 1, this.top + 21, COLOR_DIVIDER);
        String title = clipbrushMode() ? "Hammer - Clipbrush Zone"
                : triggerMode() ? "Hammer - Trigger"
                : cubeSpecificButtonMode() ? "Hammer - Cube-Specific Super Button"
                : dropperMode() ? "Hammer - Cube Dropper" : "Hammer";
        drawCenteredString(matrixStack, this.font, title,
                this.left + PANEL_WIDTH / 2, this.top + 7, 0xFFFFFFFF);

        int rowY = this.top + 34;
        if (channelMode()) {
            drawLabel(matrixStack, "Channel", rowY);
            rowY += ROW_SPACING;
        }
        if (timedMode()) {
            drawLabel(matrixStack, "Timer", rowY);
            rowY += ROW_SPACING;
        }
        if (redirectionRangeMode()) {
            drawLabel(matrixStack, "Laser Distance", rowY);
            rowY += ROW_SPACING;
        }
        if (hyperfluidBendMode()) {
            drawLabel(matrixStack, "Bend Distance", rowY);
            rowY += ROW_SPACING;
        }
        if (dropperMode()) {
            drawLabel(matrixStack, "Total", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Respawn", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Selection", rowY);
            renderSelectedCubeIcons(matrixStack, mouseX, mouseY, rowY);
            rowY += ROW_SPACING;
            if (multiCubeOptionsMode()) {
                drawLabel(matrixStack, "Options", rowY);
                rowY += ROW_SPACING;
            }
        }
        if (cubeSpecificButtonMode()) {
            drawLabel(matrixStack, "Selection", rowY);
            renderSelectedCubeIcons(matrixStack, mouseX, mouseY, rowY);
            rowY += ROW_SPACING;
        }
        if (clipbrushMode()) {
            drawLabel(matrixStack, "Boundary", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Players", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Cubes", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Mobs", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Other", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Portals", rowY);
            rowY += ROW_SPACING;
        }
        if (triggerMode()) {
            drawLabel(matrixStack, "Boundary", rowY);
            rowY += ROW_SPACING;
            drawLabel(matrixStack, "Detect", rowY);
            rowY += ROW_SPACING;
        }
        if (friendlyMode()) {
            drawLabel(matrixStack, "Player", rowY);
            this.font.draw(matrixStack, "Click a saved name to remove it.",
                    this.left + 18, this.friendListTop - 10, COLOR_MUTED);
            renderFriendList(matrixStack, mouseX, mouseY);
        } else if (this.data.getBoolean("Turret")) {
            drawLabel(matrixStack, "Friends", rowY);
            int messageCenter = this.left + 172;
            drawCenteredString(matrixStack, this.font, "Enable Friendly with the",
                    messageCenter, rowY + 1, 0xFFFF7777);
            drawCenteredString(matrixStack, this.font, "Ice Pick first.",
                    messageCenter, rowY + 10, 0xFFFF7777);
        }
        if (!channelMode() && !timedMode() && !redirectionRangeMode() && !hyperfluidBendMode()
                && !dropperMode() && !cubeSpecificButtonMode() && !clipbrushMode() && !triggerMode()
                && !this.data.getBoolean("Turret")) {
            drawCenteredString(matrixStack, this.font, "This cube has no Hammer options.",
                    this.left + PANEL_WIDTH / 2, this.top + 58, COLOR_LABEL);
        }
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderConfigurationHelp(matrixStack, mouseX, mouseY);
    }

    private void renderSelectedCubeIcons(MatrixStack matrixStack, int mouseX, int mouseY, int y) {
        int startX = this.left + 114;
        int slot = 20;
        int gap = 3;
        for (int i = 0; i < this.cubeSelectionSlots; i++) {
            int x = startX + i * (slot + gap);
            boolean hovered = mouseX >= x && mouseX < x + slot && mouseY >= y && mouseY < y + slot;
            int border = hovered ? 0xFFC9F7FF : COLOR_BUTTON_BORDER;
            fill(matrixStack, x, y, x + slot, y + slot, border);
            fill(matrixStack, x + 1, y + 1, x + slot - 1, y + slot - 1, COLOR_BUTTON);
            if (i < this.selectedCubeIds.size()) {
                ItemStack icon = CubeDropperSelectionScreen.iconForEntityId(this.selectedCubeIds.get(i));
                if (!icon.isEmpty() && this.minecraft != null) {
                    this.minecraft.getItemRenderer().renderAndDecorateItem(icon, x + 2, y + 2);
                }
            }
            renderCubeSlotNumber(matrixStack, Integer.toString(i + 1), x + 2, y + 2);
            if (!cubeSpecificButtonMode() && i < this.selectedCubeIds.size() && this.selectedCubeIds.get(i) != null
                    && !this.selectedCubeIds.get(i).trim().isEmpty()) {
                int amount = i < this.selectedCubeCounts.size() ? Math.max(1, this.selectedCubeCounts.get(i)) : 1;
                renderCubeAmount(matrixStack, "x" + amount, x + slot - 2, y + slot - 9);
            }
        }
    }

    private void renderCubeAmount(MatrixStack matrixStack, String text, int rightX, int y) {
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, 400.0D);
        int width = this.font.width(text);
        fill(matrixStack, rightX - width - 2, y - 1, rightX + 1, y + 8, 0xB0000000);
        this.font.draw(matrixStack, text, rightX - width, y, 0xFFFFFFFF);
        matrixStack.popPose();
    }

    /** Draws the slot number above the item renderer so cube icons cannot cover it. */
    private void renderCubeSlotNumber(MatrixStack matrixStack, String number, int x, int y) {
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, 400.0D);
        fill(matrixStack, x - 1, y - 1, x + this.font.width(number) + 1, y + 9, 0xB0000000);
        this.font.draw(matrixStack, number, x, y, COLOR_ACCENT);
        matrixStack.popPose();
    }

    private void renderConfigurationHelp(MatrixStack matrixStack, int mouseX, int mouseY) {
        if (clipbrushMode()) {
            int y = this.top + 34;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Sets the Clipbrush boundary.",
                        "Right-clicking with the Wrench also starts editing.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Players only.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "PortalMod and Glacier cubes.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Animals and monsters.",
                        "Turrets are handled separately.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Dropped items, projectiles, vehicles, armor stands,",
                        "TNT, XP orbs, and anything else not listed above.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Choose which portal shots and placements are blocked.");
            }
            return;
        }

        if (triggerMode()) {
            int y = this.top + 34;
            if (hoverLabel(mouseX, mouseY, y)) {
                renderHelpBox(matrixStack, mouseX, mouseY,
                        "Selects the Trigger's two corners.",
                        "The normal Wrench workflow still works too.");
                return;
            }
            y += ROW_SPACING;
            if (hoverLabel(mouseX, mouseY, y)) {
                if (this.triggerDetectionMode == 2) {
                    renderHelpBox(matrixStack, mouseX, mouseY,
                            "PORTALS: detects open portal endpoints only.",
                            "Uses the Mob detector texture and ignores players/mobs.");
                } else if (this.triggerDetectionMode == 1) {
                    renderHelpBox(matrixStack, mouseX, mouseY,
                            "MOBS: detects non-player LivingEntity types, including cubes and turrets.");
                } else {
                    renderHelpBox(matrixStack, mouseX, mouseY,
                            "PLAYERS: detects player entities only.");
                }
            }
        }
    }

    private boolean hoverLabel(int mouseX, int mouseY, int rowY) {
        return mouseX >= this.left + 14 && mouseX < this.left + 88
                && mouseY >= rowY && mouseY < rowY + FIELD_HEIGHT;
    }

    private void renderHelpBox(MatrixStack matrixStack, int mouseX, int mouseY, String... lines) {
        int widest = 0;
        for (String line : lines) widest = Math.max(widest, this.font.width(line));
        int x = Math.min(mouseX + 10, this.width - widest - 12);
        int y = Math.min(mouseY + 10, this.height - (lines.length * 10 + 8));
        int boxWidth = widest + 8;
        int boxHeight = lines.length * 10 + 6;
        fill(matrixStack, x - 1, y - 1, x + boxWidth + 1, y + boxHeight + 1, COLOR_BORDER);
        fill(matrixStack, x, y, x + boxWidth, y + boxHeight, 0xF20A151A);
        for (int i = 0; i < lines.length; i++) {
            this.font.draw(matrixStack, lines[i], x + 4, y + 4 + i * 10, COLOR_LABEL);
        }
    }

    private void drawLabel(MatrixStack matrixStack, String text, int y) {
        this.font.draw(matrixStack, text, this.left + 18, y + 5, COLOR_ACCENT);
    }

    private void renderFriendList(MatrixStack matrixStack, int mouseX, int mouseY) {
        for (int row = 0; row < visibleFriendRows(); row++) {
            int index = this.scroll + row;
            if (index >= this.friends.size()) break;
            int y = this.friendListTop + row * 16;
            if (mouseX >= this.left + 18 && mouseX < this.left + PANEL_WIDTH - 18
                    && mouseY >= y && mouseY < y + 15) {
                fill(matrixStack, this.left + 16, y - 1, this.left + PANEL_WIDTH - 16, y + 14, 0x404F9CAF);
            }
            this.font.draw(matrixStack, "\u2718 " + this.friends.get(index), this.left + 20, y + 2, 0xFFFF7777);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static final class FlatButton extends Button {
        private FlatButton(int x, int y, int width, int height, ITextComponent text, IPressable pressable) {
            super(x, y, width, height, text, pressable);
        }

        @Override
        public void renderButton(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
            int border = this.isHovered() ? 0xFFC9F7FF : COLOR_BUTTON_BORDER;
            int background = !this.active ? COLOR_BUTTON_DISABLED
                    : this.isHovered() ? COLOR_BUTTON_HOVER : COLOR_BUTTON;
            fill(matrixStack, this.x, this.y, this.x + this.width, this.y + this.height, border);
            fill(matrixStack, this.x + 1, this.y + 1,
                    this.x + this.width - 1, this.y + this.height - 1, background);
            Minecraft minecraft = Minecraft.getInstance();
            int color = this.active ? 0xFFFFFFFF : 0xFF777777;
            drawCenteredString(matrixStack, minecraft.font, this.getMessage(),
                    this.x + this.width / 2, this.y + (this.height - 8) / 2, color);
        }
    }
}
