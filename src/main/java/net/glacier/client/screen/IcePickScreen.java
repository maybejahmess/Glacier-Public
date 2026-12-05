package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.CubePhysicalProperties;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CohesionGelConfig;
import net.glacier.util.IcePickConfig;
import net.glacier.util.RedirectionCubeConfig;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compact Gravity-Field-style entity configuration screen opened by the Ice Pick. */
public final class IcePickScreen extends Screen {
    private static final int PANEL_WIDTH = 240;
    private static final int MAIN_HEIGHT = 174;
    private static final int SUBMENU_HEIGHT = 176;
    private static final int CUBE_OPTIONS_HEIGHT = 198;
    private static final int CUBE_WEIGHT_HEIGHT = 222;
    private static final int TURRET_HEIGHT = 154;
    private static final int IGNORE_HEIGHT = 220;
    private static final int FIELD_HEIGHT = 18;
    private static final int COLUMN_WIDTH = 104;
    private static final int LEFT_COLUMN_X = 12;
    private static final int RIGHT_COLUMN_X = 124;
    private static final int TITLE_Y = 7;
    private static final int NAME_HEADER_Y = 27;
    private static final int NAME_ROW_Y = 41;
    private static final int OPTIONS_HEADER_Y = 68;
    private static final int FIRST_ROW_Y = 82;
    private static final int ROW_SPACING = 22;
    private static final int ACTION_BUTTON_WIDTH = 88;

    private static final int COLOR_SHADOW = 0x60000000;
    private static final int COLOR_BORDER = 0xFF8FEAFF;
    private static final int COLOR_BACKGROUND = 0xF20C1A20;
    private static final int COLOR_TITLE_BAR = 0xFF16333D;
    private static final int COLOR_ACCENT = 0xFF8FEAFF;
    private static final int COLOR_DIVIDER = 0x708FEAFF;
    private static final int COLOR_LABEL = 0xFFD8F7FF;
    private static final int COLOR_BUTTON_BORDER = 0xFF6FCFE6;
    private static final int COLOR_BUTTON = 0xFF071216;
    private static final int COLOR_BUTTON_HOVER = 0xFF183842;
    private static final int COLOR_BUTTON_DISABLED = 0xFF10191C;
    private static final int COLOR_ON = 0xFF55FF55;
    private static final int COLOR_OFF = 0xFFFF5555;

    private enum Page {
        MAIN,
        DISABLE,
        CUBE_OPTIONS,
        TURRET_OPTIONS,
        IGNORE,
        BUOYANCY,
        CUBE_WEIGHT
    }

    private final CompoundNBT data;
    private final Page page;
    private final List<TooltipArea> tooltips = new ArrayList<>();
    private final List<RightClickArea> rightClickAreas = new ArrayList<>();
    private TextFieldWidget nameField;
    private TextFieldWidget weightField;
    private TextFieldWidget stickMinField;
    private TextFieldWidget stickMaxField;
    private FlatButton stickMinMinusButton;
    private FlatButton stickMinPlusButton;
    private FlatButton stickMaxMinusButton;
    private FlatButton stickMaxPlusButton;
    private FlatButton stickPermanentButton;
    private boolean stickPermanent;
    private boolean stickOverridden;
    private String stickMinInitialText = "";
    private String stickMaxInitialText = "";
    private TextFieldWidget redirectionDistanceField;
    private String redirectionDistanceInitialText = "";
    private int left;
    private int top;
    private int panelHeight;

    private IcePickScreen(CompoundNBT data) {
        this(data, Page.MAIN);
    }

    private IcePickScreen(CompoundNBT data, Page page) {
        super(new StringTextComponent("Ice Pick"));
        this.data = data == null ? new CompoundNBT() : data.copy();
        this.page = page == null ? Page.MAIN : page;
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new IcePickScreen(data));
    }

    @Override
    protected void init() {
        this.panelHeight = this.page == Page.MAIN ? MAIN_HEIGHT
                : this.page == Page.CUBE_OPTIONS ? CUBE_OPTIONS_HEIGHT
                : this.page == Page.CUBE_WEIGHT ? CUBE_WEIGHT_HEIGHT
                : this.page == Page.TURRET_OPTIONS ? TURRET_HEIGHT
                : this.page == Page.IGNORE ? IGNORE_HEIGHT : SUBMENU_HEIGHT;
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = (this.height - this.panelHeight) / 2;
        this.tooltips.clear();
        this.rightClickAreas.clear();
        this.nameField = null;
        this.weightField = null;
        this.stickMinField = null;
        this.stickMaxField = null;
        this.stickMinMinusButton = null;
        this.stickMinPlusButton = null;
        this.stickMaxMinusButton = null;
        this.stickMaxPlusButton = null;
        this.stickPermanentButton = null;
        this.stickPermanent = false;
        this.stickOverridden = false;
        this.stickMinInitialText = "";
        this.stickMaxInitialText = "";
        this.redirectionDistanceField = null;
        this.redirectionDistanceInitialText = "";

        switch (this.page) {
            case MAIN:
                this.buildMainPage();
                break;
            case DISABLE:
                this.buildDisablePage();
                break;
            case CUBE_OPTIONS:
                this.buildCubeOptionsPage();
                break;
            case TURRET_OPTIONS:
                this.buildTurretOptionsPage();
                break;
            case IGNORE:
                this.buildIgnorePage();
                break;
            case BUOYANCY:
                this.buildBuoyancyPage();
                break;
            case CUBE_WEIGHT:
                this.buildCubeWeightPage();
                break;
        }

        int actionY = this.top + this.panelHeight - 27;
        if (this.page == Page.MAIN) {
            boolean multiDropperEditor = this.data.getBoolean(CubeDropperIcePickSelectionScreen.MULTI_EDITOR_NBT);
            this.addButton(new FlatButton(this.left + 24, actionY,
                    ACTION_BUTTON_WIDTH, FIELD_HEIGHT, new StringTextComponent("Done"), 0xFFFFFFFF,
                    button -> this.saveAndClose()));
            this.addButton(new FlatButton(this.left + PANEL_WIDTH - 24 - ACTION_BUTTON_WIDTH,
                    actionY, ACTION_BUTTON_WIDTH, FIELD_HEIGHT,
                    new StringTextComponent(multiDropperEditor ? "Back" : "Cancel"), 0xFFFFFFFF,
                    button -> {
                        if (multiDropperEditor) this.returnToMultiDropperSelection();
                        else this.onClose();
                    }));
        } else {
            int gap = 8;
            int totalWidth = ACTION_BUTTON_WIDTH * 2 + gap;
            int actionX = this.left + (PANEL_WIDTH - totalWidth) / 2;
            this.addButton(new FlatButton(actionX, actionY,
                    ACTION_BUTTON_WIDTH, FIELD_HEIGHT,
                    new StringTextComponent("Done"), 0xFFFFFFFF,
                    button -> this.saveAndClose()));
            this.addButton(new FlatButton(actionX + ACTION_BUTTON_WIDTH + gap, actionY,
                    ACTION_BUTTON_WIDTH, FIELD_HEIGHT,
                    new StringTextComponent("Back"), 0xFFFFFFFF,
                    button -> this.openParentPage()));
        }
    }

    private void buildMainPage() {
        this.nameField = new TextFieldWidget(this.font, this.left + 64, this.top + NAME_ROW_Y,
                164, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.nameField.setMaxLength(64);
        this.nameField.setValue(this.data.getString("Name"));
        this.addButton(this.nameField);
        this.setFocused(this.nameField);
        this.nameField.setFocus(true);
        this.tooltips.add(new TooltipArea(this.left + 64, this.top + NAME_ROW_Y,
                164, FIELD_HEIGHT, "Sets the visible name. Leave blank to clear it."));

        int row = this.top + FIRST_ROW_Y;
        this.addOption(this.left + LEFT_COLUMN_X, row, "Disabled >",
                this.data.getBoolean("Disabled"), this::toggleMasterDisabled,
                "Disables normal function. Right-click for pickup and collision options.",
                () -> this.openPage(Page.DISABLE));

        if (this.data.getBoolean("Cube")) {
            this.addNavigationOption(this.left + RIGHT_COLUMN_X, row, "Cube Options >",
                    "Opens Living and Zero Gravity options.", Page.CUBE_OPTIONS);
        } else if (this.data.getBoolean("Turret")) {
            this.addNavigationOption(this.left + RIGHT_COLUMN_X, row, "Turret Options >",
                    "Opens Stealth, Friendly, Peaceful, and Deactivated.", Page.TURRET_OPTIONS);
        }

        // Cube Dropper is a placed block as well as a holder for a Cube template.
        if (this.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)
                && this.data.getBoolean(TestElementDisableConfiguration.TARGET_TEST_ELEMENT_NBT)
                && !this.data.getBoolean(CubeDropperIcePickSelectionScreen.MULTI_EDITOR_NBT)) {
            int dropperRow = row + ROW_SPACING;
            this.addOption(this.left + LEFT_COLUMN_X, dropperRow, "Dropper Function",
                    this.data.getBoolean(TestElementDisableConfiguration.DISABLED_NBT),
                    this::toggleDropperFunctionalDisabled,
                    "Stops the Cube Dropper from functioning without forcing its disabled texture.",
                    null);
            this.addOption(this.left + RIGHT_COLUMN_X, dropperRow, "Dropper Visual",
                    this.data.getBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT),
                    this::toggleDropperVisuallyDisabled,
                    "Uses the Cube Dropper's gray disabled texture without stopping its function.",
                    null);
        }
    }

    private void toggleDropperFunctionalDisabled() {
        boolean disabled = !this.data.getBoolean(TestElementDisableConfiguration.DISABLED_NBT);
        this.data.putBoolean(TestElementDisableConfiguration.DISABLED_NBT, disabled);
        this.refreshCurrentPage();
    }

    private void toggleDropperVisuallyDisabled() {
        boolean disabled = !this.data.getBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT);
        this.data.putBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT, disabled);
        this.refreshCurrentPage();
    }

    /** Disabled remains on the main page; its configurable shutdown parts live here. */
    private void buildDisablePage() {
        int row0 = this.top + 41;
        this.addUniversalOption(this.left + LEFT_COLUMN_X, row0, "Ungrabbable", "Ungrabbable",
                "Prevents portal-gun pickup. The Ice Pick, Hammer, and Wrench still work.");
        this.addUniversalOption(this.left + RIGHT_COLUMN_X, row0, "No Collision", "NoCollide",
                "Removes player collision and prevents standing on the entity.");

        if (this.data.getBoolean("Cube")) {
            int row1 = row0 + ROW_SPACING;
            boolean dropperTemplate = this.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT);
            if (!dropperTemplate) {
                this.addFlagOption(this.left + LEFT_COLUMN_X, row1, "Freeze", IcePickConfig.FREEZE,
                        "Locks the Cube's position, momentum, and rotation in place.");
                this.addFlagOption(this.left + RIGHT_COLUMN_X, row1, "Functionality",
                        IcePickConfig.FUNCTIONALITY_DISABLED,
                        "Disables the Cube's special ability while leaving it as an ordinary movable Cube.");
                int row2 = row1 + ROW_SPACING;
                this.addNavigationOption(this.left + LEFT_COLUMN_X, row2, "Ignore >",
                        "Opens the test-element interaction blacklist.", Page.IGNORE);
                if (this.data.getBoolean("DisabledTextureCapable")) {
                    this.addFlagOption(this.left + RIGHT_COLUMN_X, row2, "Disabled Texture",
                            IcePickConfig.DISABLED_TEXTURE,
                            "Uses the supplied gray disabled skin on this Storage/Companion Cube.");
                }
            } else {
                // Freeze is an instance-only transform lock.
                this.addFlagOption(this.left + LEFT_COLUMN_X, row1, "Functionality",
                        IcePickConfig.FUNCTIONALITY_DISABLED,
                        "Disables the Cube's special ability while leaving it as an ordinary movable Cube.");
                this.addNavigationOption(this.left + RIGHT_COLUMN_X, row1, "Ignore >",
                        "Opens the test-element interaction blacklist.", Page.IGNORE);
                if (this.data.getBoolean("DisabledTextureCapable")) {
                    int row2 = row1 + ROW_SPACING;
                    this.addFlagOption(this.left + RIGHT_COLUMN_X, row2, "Disabled Texture",
                            IcePickConfig.DISABLED_TEXTURE,
                            "Uses the supplied gray disabled skin on this Storage/Companion Cube.");
                }
            }
        }
    }

    private void buildCubeOptionsPage() {
        int row0 = this.top + 41;
        int row1 = row0 + ROW_SPACING;
        int row2 = row1 + ROW_SPACING;
        int row3 = row2 + ROW_SPACING;
        int row4 = row3 + ROW_SPACING;
        this.addFlagOption(this.left + LEFT_COLUMN_X, row0, "Living", IcePickConfig.LIVING,
                "Hops and wanders, does not flee, and will not jump while watched.");
        this.addFlagOption(this.left + RIGHT_COLUMN_X, row0, "Zero Gravity", IcePickConfig.ZERO_GRAVITY,
                "Removes gravity and air drag so the Cube moves like a Space Cube.");

        boolean allBuoyant = (this.data.getInt("Flags") & IcePickConfig.BUOYANT_MASK)
                == IcePickConfig.BUOYANT_MASK;
        this.addOption(this.left + LEFT_COLUMN_X, row1, "Buoyant >", allBuoyant,
                () -> {
                    int flags = this.data.getInt("Flags");
                    if ((flags & IcePickConfig.BUOYANT_MASK) == IcePickConfig.BUOYANT_MASK) {
                        flags &= ~IcePickConfig.BUOYANT_MASK;
                    } else {
                        flags |= IcePickConfig.BUOYANT_MASK;
                    }
                    this.data.putInt("Flags", flags);
                    this.refreshCurrentPage();
                },
                "Left-click toggles floating on every fluid. Right-click selects Water, Goo, and Lava.",
                () -> this.openPage(Page.BUOYANCY));

        this.addNavigationOption(this.left + RIGHT_COLUMN_X, row1, "Cube Weight >",
                "Opens the Cube Weight editor.", Page.CUBE_WEIGHT);

        if (this.data.getBoolean("GlassCube")) {
            this.addFlagOption(this.left + LEFT_COLUMN_X, row2, "Shatter-Proof",
                    IcePickConfig.SHATTER_PROOF,
                    "Prevents Glass and Reflective Glass Cubes from shattering on hard impact.");
        } else {
            this.addFlagOption(this.left + LEFT_COLUMN_X, row2, "Shatterable",
                    IcePickConfig.SHATTERABLE,
                    "Makes this Cube shatter on hard impacts using the same rules and effects as a Glass Cube.");
        }

        // Cube-family-specific controls always live beneath Cube Weight in the right column.
        if (this.data.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)
                || this.data.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
            this.buildRedirectionDistanceControl(row2);
        }

        this.addFlagOption(this.left + LEFT_COLUMN_X, row3, "Repulsion", IcePickConfig.REPULSION,
                "Repels nearby Cubes away from this Cube.");
        this.addFlagOption(this.left + RIGHT_COLUMN_X, row3, "Frictionless", IcePickConfig.FRICTIONLESS,
                "Removes ground friction so this Cube keeps sliding while gravity still applies.");
        this.addFlagOption(this.left + LEFT_COLUMN_X, row4, "Orbitable", IcePickConfig.ORBITABLE,
                "Allows nearby Cubes to orbit around this Cube.");
    }

    private void buildRedirectionDistanceControl(int controlY) {
        boolean bend = this.data.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT);
        String valueKey = bend ? RedirectionCubeConfig.BEND_VALUE_NBT : RedirectionCubeConfig.RANGE_VALUE_NBT;
        int defaultValue = bend ? (int)RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE
                : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE;
        int rawValue = this.data.contains(valueKey, 99) ? this.data.getInt(valueKey) : defaultValue;
        rawValue = Math.max(1, rawValue);

        int columnX = this.left + RIGHT_COLUMN_X;
        int minusWidth = 24;
        int fieldWidth = 52;
        int plusWidth = 24;
        int gap = 2;
        int totalWidth = minusWidth + fieldWidth + plusWidth + gap * 2;
        int x = columnX + (COLUMN_WIDTH - totalWidth) / 2;

        this.addButton(new FlatButton(x, controlY, minusWidth, FIELD_HEIGHT,
                new StringTextComponent("-"), COLOR_LABEL, button -> this.changeRedirectionDistance(-1)));
        this.redirectionDistanceField = new TextFieldWidget(this.font, x + minusWidth + gap, controlY,
                fieldWidth, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.redirectionDistanceField.setMaxLength(10);
        this.redirectionDistanceField.setFilter(value -> value == null || value.isEmpty() || value.matches("[0-9]{0,10}"));
        this.redirectionDistanceField.setValue(Integer.toString(rawValue));
        this.redirectionDistanceInitialText = this.redirectionDistanceField.getValue();
        this.addButton(this.redirectionDistanceField);
        this.addButton(new FlatButton(x + minusWidth + gap + fieldWidth + gap, controlY, plusWidth, FIELD_HEIGHT,
                new StringTextComponent("+"), COLOR_LABEL, button -> this.changeRedirectionDistance(1)));

        int fieldX = x + minusWidth + gap;
        this.tooltips.add(new TooltipArea(fieldX, controlY, fieldWidth, FIELD_HEIGHT,
                bend
                        ? "Bend Distance: How far Hyperfluid travels straight after this cube before it starts falling."
                        : "Laser Distance: Maximum outgoing laser distance from this Redirection Cube"));
    }

    private void changeRedirectionDistance(int delta) {
        if (this.redirectionDistanceField == null) return;
        int current = parseRedirectionDistance(this.redirectionDistanceField.getValue(), 1);
        int next = Math.max(1, Math.min(128, current + Integer.signum(delta)));
        this.redirectionDistanceField.setValue(Integer.toString(next));
        this.preserveRedirectionDistance();
    }

    private int parseRedirectionDistance(String value, int fallback) {
        try {
            if (value != null && !value.trim().isEmpty()) return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
        }
        return fallback;
    }

    private void preserveRedirectionDistance() {
        if (this.redirectionDistanceField == null) return;
        String currentText = this.redirectionDistanceField.getValue();
        // A command/NBT-authored value above 128 is preserved if the player merely opens the screen and leaves it untouched.
        if (currentText.equals(this.redirectionDistanceInitialText)) return;
        int fallback = this.data.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)
                ? (int)RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE
                : RedirectionCubeConfig.DEFAULT_LASER_DISTANCE;
        int value = Math.max(1, Math.min(128, parseRedirectionDistance(currentText, fallback)));
        if (this.data.getBoolean(RedirectionCubeConfig.BEND_CAPABLE_NBT)) {
            this.data.putInt(RedirectionCubeConfig.BEND_VALUE_NBT, value);
        } else if (this.data.getBoolean(RedirectionCubeConfig.RANGE_CAPABLE_NBT)) {
            this.data.putInt(RedirectionCubeConfig.RANGE_VALUE_NBT, value);
        }
        this.redirectionDistanceField.setValue(Integer.toString(value));
        this.redirectionDistanceInitialText = this.redirectionDistanceField.getValue();
    }

    private void buildCubeWeightPage() {
        double weight = this.data.contains("Weight", 99)
                ? this.data.getDouble("Weight")
                : this.data.getDouble("DefaultWeight");
        int fieldX = this.left + 64;
        int fieldY = this.top + 45;
        this.weightField = new TextFieldWidget(this.font, fieldX, fieldY,
                164, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.weightField.setMaxLength(6);
        this.weightField.setFilter(IcePickScreen::isValidWeightText);
        this.weightField.setValue(formatWeight(weight));
        this.addButton(this.weightField);
        this.setFocused(this.weightField);
        this.weightField.setFocus(true);
        this.tooltips.add(new TooltipArea(fieldX, fieldY, 164, FIELD_HEIGHT,
                "Sets Cube weight from 0.25x to 10.00x. Out-of-range values clamp to the nearest limit."));

        int resetY = this.top + 69;
        this.addButton(new FlatButton(this.left + (PANEL_WIDTH - ACTION_BUTTON_WIDTH) / 2, resetY,
                ACTION_BUTTON_WIDTH, FIELD_HEIGHT, new StringTextComponent("Reset Weight"), 0xFFFFFFFF,
                button -> this.resetWeightToDefault()));
        this.tooltips.add(new TooltipArea(this.left + (PANEL_WIDTH - ACTION_BUTTON_WIDTH) / 2, resetY,
                ACTION_BUTTON_WIDTH, FIELD_HEIGHT,
                "Clears the custom weight and restores this Cube's native default weight."));

        int defaultMin = CohesionGelConfig.defaultMinSeconds(weight);
        int defaultMax = CohesionGelConfig.defaultMaxSeconds(weight);
        int minSeconds = this.data.contains(CohesionGelConfig.SNAPSHOT_MIN_NBT, 99)
                ? CohesionGelConfig.clampSeconds(this.data.getInt(CohesionGelConfig.SNAPSHOT_MIN_NBT)) : defaultMin;
        int maxSeconds = this.data.contains(CohesionGelConfig.SNAPSHOT_MAX_NBT, 99)
                ? CohesionGelConfig.clampSeconds(this.data.getInt(CohesionGelConfig.SNAPSHOT_MAX_NBT)) : defaultMax;
        if (minSeconds > maxSeconds) {
            int swap = minSeconds;
            minSeconds = maxSeconds;
            maxSeconds = swap;
        }
        this.stickPermanent = this.data.getBoolean(CohesionGelConfig.SNAPSHOT_PERMANENT_NBT);
        this.stickOverridden = this.data.getBoolean(CohesionGelConfig.SNAPSHOT_OVERRIDDEN_NBT);

        int stickY = this.top + 115;
        int leftGroupX = this.left + LEFT_COLUMN_X;
        int rightGroupX = this.left + RIGHT_COLUMN_X;
        int smallButtonWidth = 22;
        int controlGap = 4;
        int stickFieldWidth = COLUMN_WIDTH - smallButtonWidth * 2 - controlGap * 2;

        this.stickMinMinusButton = new FlatButton(leftGroupX, stickY, smallButtonWidth, FIELD_HEIGHT,
                new StringTextComponent("-"), COLOR_LABEL, button -> this.changeStickTime(true, -1));
        this.addButton(this.stickMinMinusButton);
        int minX = leftGroupX + smallButtonWidth + controlGap;
        this.stickMinField = new TextFieldWidget(this.font, minX, stickY,
                stickFieldWidth, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.stickMinField.setMaxLength(3);
        this.stickMinField.setFilter(IcePickScreen::isValidStickTimeText);
        this.stickMinField.setValue(Integer.toString(minSeconds));
        this.stickMinInitialText = this.stickMinField.getValue();
        this.addButton(this.stickMinField);
        this.stickMinPlusButton = new FlatButton(minX + stickFieldWidth + controlGap, stickY, smallButtonWidth, FIELD_HEIGHT,
                new StringTextComponent("+"), COLOR_LABEL, button -> this.changeStickTime(true, 1));
        this.addButton(this.stickMinPlusButton);

        this.stickMaxMinusButton = new FlatButton(rightGroupX, stickY, smallButtonWidth, FIELD_HEIGHT,
                new StringTextComponent("-"), COLOR_LABEL, button -> this.changeStickTime(false, -1));
        this.addButton(this.stickMaxMinusButton);
        int maxX = rightGroupX + smallButtonWidth + controlGap;
        this.stickMaxField = new TextFieldWidget(this.font, maxX, stickY,
                stickFieldWidth, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.stickMaxField.setMaxLength(3);
        this.stickMaxField.setFilter(IcePickScreen::isValidStickTimeText);
        this.stickMaxField.setValue(Integer.toString(maxSeconds));
        this.stickMaxInitialText = this.stickMaxField.getValue();
        this.addButton(this.stickMaxField);
        this.stickMaxPlusButton = new FlatButton(maxX + stickFieldWidth + controlGap, stickY, smallButtonWidth, FIELD_HEIGHT,
                new StringTextComponent("+"), COLOR_LABEL, button -> this.changeStickTime(false, 1));
        this.addButton(this.stickMaxPlusButton);

        this.tooltips.add(new TooltipArea(leftGroupX, stickY, COLUMN_WIDTH, FIELD_HEIGHT,
                "Minimum Cohesion Gel roof-stick time in seconds. Use - / + or type 0-999; 0/0 disables roof sticking."));
        this.tooltips.add(new TooltipArea(rightGroupX, stickY, COLUMN_WIDTH, FIELD_HEIGHT,
                "Maximum Cohesion Gel roof-stick time in seconds. A random value between Min and Max is chosen per contact."));

        int modeY = this.top + 139;
        this.stickPermanentButton = new FlatButton(this.left + LEFT_COLUMN_X, modeY, COLUMN_WIDTH, FIELD_HEIGHT,
                stickPermanentText(), COLOR_LABEL, button -> this.toggleStickPermanent());
        this.addButton(this.stickPermanentButton);
        this.tooltips.add(new TooltipArea(this.left + LEFT_COLUMN_X, modeY, COLUMN_WIDTH, FIELD_HEIGHT,
                "Timed uses the Min/Max range. Permanent keeps the Cube attached until ceiling contact is broken."));

        this.addButton(new FlatButton(this.left + RIGHT_COLUMN_X, modeY, COLUMN_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Automatic"), COLOR_LABEL, button -> this.resetStickTimeToAutomatic()));
        this.tooltips.add(new TooltipArea(this.left + RIGHT_COLUMN_X, modeY, COLUMN_WIDTH, FIELD_HEIGHT,
                "Restore the automatic Cohesion Stick Time range calculated from this Cube's weight."));
        this.updateStickTimeControls();
    }

    private void buildBuoyancyPage() {
        int row0 = this.top + 41;
        int row1 = row0 + ROW_SPACING;
        this.addFlagOption(this.left + LEFT_COLUMN_X, row0, "Water",
                IcePickConfig.BUOYANT_WATER, "Makes the Cube rise and float in water.");
        this.addFlagOption(this.left + RIGHT_COLUMN_X, row0, "Goo",
                IcePickConfig.BUOYANT_GOO, "Makes the Cube float on PortalMod goo instead of sinking.");
        this.addFlagOption(this.left + LEFT_COLUMN_X, row1, "Lava",
                IcePickConfig.BUOYANT_LAVA, "Makes the Cube rise and float in lava.");
    }

    private void buildTurretOptionsPage() {
        int row0 = this.top + 41;
        int row1 = row0 + ROW_SPACING;
        this.addFlagOption(this.left + LEFT_COLUMN_X, row0, "Stealth", IcePickConfig.STEALTH,
                "Hides the laser while targeting and firing stay active.");
        this.addFlagOption(this.left + RIGHT_COLUMN_X, row0, "Friendly", IcePickConfig.FRIENDLY,
                "Does not shoot players protected through the Hammer.");
        this.addFlagOption(this.left + LEFT_COLUMN_X, row1, "Peaceful", IcePickConfig.PEACEFUL,
                "Attacks hostile mobs, but not players, passive mobs, or small slimes.");
        this.addFlagOption(this.left + RIGHT_COLUMN_X, row1, "Deactivated", IcePickConfig.DEACTIVATED,
                "Completely stops targeting and firing until removed.");
    }

    /** Nested under Disable. */
    private void buildIgnorePage() {
        int row0 = this.top + 41;
        int row1 = row0 + ROW_SPACING;
        int row2 = row1 + ROW_SPACING;
        int row3 = row2 + ROW_SPACING;
        this.addIgnoreOption(this.left + LEFT_COLUMN_X, row0, "Buttons",
                IcePickConfig.IGNORE_BUTTONS,
                "The Cube will not press or activate Super Buttons.");
        this.addIgnoreOption(this.left + RIGHT_COLUMN_X, row0, "Lasers",
                IcePickConfig.IGNORE_LASERS,
                "The Cube will not block, redirect, or react to laser beams.");
        this.addIgnoreOption(this.left + LEFT_COLUMN_X, row1, "Fizzlers",
                IcePickConfig.IGNORE_FIZZLERS,
                "Fizzler fields will not fizzle the Cube.");
        this.addIgnoreOption(this.left + RIGHT_COLUMN_X, row1, "Faith Plates",
                IcePickConfig.IGNORE_FAITH_PLATES,
                "Faith Plates will not launch the Cube.");
        this.addIgnoreOption(this.left + LEFT_COLUMN_X, row2, "Gels",
                IcePickConfig.IGNORE_GELS,
                "Gels will not bounce, accelerate, or attach the Cube.");
        this.addIgnoreOption(this.left + RIGHT_COLUMN_X, row2, "Sensor",
                IcePickConfig.IGNORE_SENSOR,
                "Entity-mode Morality Sensors will not detect the Cube.");
        this.addIgnoreOption(this.left + LEFT_COLUMN_X, row3, "Goo",
                IcePickConfig.IGNORE_GOO,
                "The Cube will not take destructive goo damage.");
        if (this.data.getBoolean("CopyCube")) {
            this.addIgnoreOption(this.left + RIGHT_COLUMN_X, row3, "Reset Emitter",
                    IcePickConfig.IGNORE_COPY_RESET,
                    "Prevents this Copy Cube from resetting on Copy Cube Reset emitters and fields.");
        }
    }

    /** Disabled shuts down the entity's normal behavior, but pickup and entity collision remain independently controlled by their explicit submenu options. */
    private void toggleMasterDisabled() {
        boolean enabled = !this.data.getBoolean("Disabled");
        this.data.putBoolean("Disabled", enabled);

        if (this.data.getBoolean("Cube")) {
            int flags = this.data.getInt("Flags");
            if (enabled) {
                flags |= IcePickConfig.FREEZE | IcePickConfig.FUNCTIONALITY_DISABLED
                        | IcePickConfig.IGNORE_MASK;
                flags &= ~(IcePickConfig.LIVING | IcePickConfig.ZERO_GRAVITY);
            } else {
                flags &= ~(IcePickConfig.FREEZE | IcePickConfig.FUNCTIONALITY_DISABLED
                        | IcePickConfig.IGNORE_MASK);
            }
            this.data.putInt("Flags", flags);
        }

        if (enabled) {
            if (this.data.getBoolean("Turret")) {
                this.data.putInt("Flags", this.data.getInt("Flags")
                        & ~(IcePickConfig.STEALTH | IcePickConfig.FRIENDLY
                        | IcePickConfig.PEACEFUL | IcePickConfig.DEACTIVATED));
            }
        }
        this.refreshCurrentPage();
    }

    private void addUniversalOption(int x, int y, String label, String key, String tooltip) {
        this.addOption(x, y, label, this.data.getBoolean(key), () -> {
            boolean enabled = !this.data.getBoolean(key);
            this.data.putBoolean(key, enabled);
            if (enabled && "NoCollide".equals(key) && this.data.getBoolean("Cube")) {
                this.setFlagRaw(IcePickConfig.LIVING, false);
            }
            this.refreshCurrentPage();
        }, tooltip, null);
    }

    private void addFlagOption(int x, int y, String label, int flag, String tooltip) {
        this.addOption(x, y, label, this.hasFlag(flag), () -> {
            boolean enabled = !this.hasFlag(flag);
            int flags = this.data.getInt("Flags");
            flags = enabled ? flags | flag : flags & ~flag;
            flags = IcePickConfig.resolveConflicts(flags, flag, enabled);

            if (enabled) {
                if (flag == IcePickConfig.LIVING) {
                    // Newest selection wins: Living replaces Disabled and No Collision, while Ungrabbable is preserved.
                    this.data.putBoolean("Disabled", false);
                    this.data.putBoolean("NoCollide", false);
                } else if (this.data.getBoolean("Turret")) {
                    // Turret modes and the universal Disabled function cannot coexist.
                    this.data.putBoolean("Disabled", false);
                }
            }
            this.data.putInt("Flags", flags);
            this.refreshCurrentPage();
        }, tooltip, null);
    }

    private void addIgnoreOption(int x, int y, String label, int flag, String tooltip) {
        this.addOption(x, y, label, this.hasFlag(flag), () -> {
            this.setFlagRaw(flag, !this.hasFlag(flag));
            this.refreshCurrentPage();
        }, tooltip, null);
    }

    private void addNavigationOption(int x, int y, String label, String tooltip, Page destination) {
        this.addButton(new FlatButton(x, y, COLUMN_WIDTH, FIELD_HEIGHT,
                new StringTextComponent(label), COLOR_LABEL,
                button -> this.openPage(destination)));
        this.tooltips.add(new TooltipArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, tooltip));
        this.rightClickAreas.add(new RightClickArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT,
                () -> this.openPage(destination)));
    }

    private void addOption(int x, int y, String label, boolean on, Runnable leftAction,
                           String tooltip, Runnable rightAction) {
        String symbol = on ? "[\u2714] " : "[\u2718] ";
        this.addButton(new FlatButton(x, y, COLUMN_WIDTH, FIELD_HEIGHT,
                new StringTextComponent(symbol + label), on ? COLOR_ON : COLOR_OFF,
                button -> leftAction.run()));
        this.tooltips.add(new TooltipArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, tooltip));
        if (rightAction != null) {
            this.rightClickAreas.add(new RightClickArea(x, y, COLUMN_WIDTH, FIELD_HEIGHT, rightAction));
        }
    }

    private boolean hasFlag(int flag) {
        return (this.data.getInt("Flags") & flag) != 0;
    }

    private void setFlagRaw(int flag, boolean enabled) {
        int flags = this.data.getInt("Flags");
        this.data.putInt("Flags", enabled ? flags | flag : flags & ~flag);
    }

    private void preserveName() {
        if (this.nameField != null) this.data.putString("Name", this.nameField.getValue());
    }

    private void preserveWeight() {
        if (this.weightField == null) return;
        double fallback = this.data.contains("Weight", 99)
                ? this.data.getDouble("Weight")
                : this.data.getDouble("DefaultWeight");
        double weight = parseWeight(this.weightField.getValue(), fallback);
        double defaultWeight = this.data.getDouble("DefaultWeight");
        this.data.putDouble("Weight", weight);
        this.data.putBoolean("WeightOverridden", Math.abs(weight - defaultWeight) > 0.0001D);
        this.weightField.setValue(formatWeight(weight));
    }

    private void preserveStickTime() {
        if (this.stickMinField == null || this.stickMaxField == null) return;
        int fallbackMin = this.data.contains(CohesionGelConfig.SNAPSHOT_MIN_NBT, 99)
                ? this.data.getInt(CohesionGelConfig.SNAPSHOT_MIN_NBT)
                : CohesionGelConfig.defaultMinSeconds(currentWeightForStickDefaults());
        int fallbackMax = this.data.contains(CohesionGelConfig.SNAPSHOT_MAX_NBT, 99)
                ? this.data.getInt(CohesionGelConfig.SNAPSHOT_MAX_NBT)
                : CohesionGelConfig.defaultMaxSeconds(currentWeightForStickDefaults());
        boolean fieldsChanged = !this.stickMinField.getValue().equals(this.stickMinInitialText)
                || !this.stickMaxField.getValue().equals(this.stickMaxInitialText);
        if (fieldsChanged) this.stickOverridden = true;
        int min = parseStickTime(this.stickMinField.getValue(), fallbackMin);
        int max = parseStickTime(this.stickMaxField.getValue(), fallbackMax);
        if (min > max) {
            int swap = min;
            min = max;
            max = swap;
        }
        this.data.putInt(CohesionGelConfig.SNAPSHOT_MIN_NBT, min);
        this.data.putInt(CohesionGelConfig.SNAPSHOT_MAX_NBT, max);
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_PERMANENT_NBT, this.stickPermanent);
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_OVERRIDDEN_NBT, this.stickOverridden);
        this.stickMinField.setValue(Integer.toString(min));
        this.stickMaxField.setValue(Integer.toString(max));
        this.stickMinInitialText = this.stickMinField.getValue();
        this.stickMaxInitialText = this.stickMaxField.getValue();
    }

    private double currentWeightForStickDefaults() {
        double fallback = this.data.contains("Weight", 99)
                ? this.data.getDouble("Weight") : this.data.getDouble("DefaultWeight");
        return this.weightField == null ? fallback : parseWeight(this.weightField.getValue(), fallback);
    }

    private void changeStickTime(boolean minimum, int delta) {
        if (this.stickPermanent || delta == 0) return;
        TextFieldWidget field = minimum ? this.stickMinField : this.stickMaxField;
        if (field == null) return;
        int fallback = minimum
                ? CohesionGelConfig.defaultMinSeconds(currentWeightForStickDefaults())
                : CohesionGelConfig.defaultMaxSeconds(currentWeightForStickDefaults());
        int value = parseStickTime(field.getValue(), fallback);
        value = CohesionGelConfig.clampSeconds(value + Integer.signum(delta));
        field.setValue(Integer.toString(value));
        if (minimum && this.stickMaxField != null) {
            int max = parseStickTime(this.stickMaxField.getValue(), value);
            if (value > max) this.stickMaxField.setValue(Integer.toString(value));
        } else if (!minimum && this.stickMinField != null) {
            int min = parseStickTime(this.stickMinField.getValue(), value);
            if (value < min) this.stickMinField.setValue(Integer.toString(value));
        }
        this.stickOverridden = true;
        this.preserveStickTime();
    }

    private void resetStickTimeToAutomatic() {
        double weight = currentWeightForStickDefaults();
        int min = CohesionGelConfig.defaultMinSeconds(weight);
        int max = CohesionGelConfig.defaultMaxSeconds(weight);
        this.stickPermanent = false;
        this.stickOverridden = false;
        this.data.putInt(CohesionGelConfig.SNAPSHOT_MIN_NBT, min);
        this.data.putInt(CohesionGelConfig.SNAPSHOT_MAX_NBT, max);
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_PERMANENT_NBT, false);
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_OVERRIDDEN_NBT, false);
        if (this.stickMinField != null) {
            this.stickMinField.setValue(Integer.toString(min));
            this.stickMinInitialText = this.stickMinField.getValue();
        }
        if (this.stickMaxField != null) {
            this.stickMaxField.setValue(Integer.toString(max));
            this.stickMaxInitialText = this.stickMaxField.getValue();
        }
        if (this.stickPermanentButton != null) this.stickPermanentButton.setMessage(stickPermanentText());
        this.updateStickTimeControls();
    }

    private ITextComponent stickPermanentText() {
        return new StringTextComponent(this.stickPermanent ? "Permanent" : "Timed");
    }

    private void toggleStickPermanent() {
        // Capture any Min/Max edits before disabling the fields, then flip only the mode.
        if (!this.stickPermanent) this.preserveStickTime();
        this.stickPermanent = !this.stickPermanent;
        this.stickOverridden = true;
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_PERMANENT_NBT, this.stickPermanent);
        this.data.putBoolean(CohesionGelConfig.SNAPSHOT_OVERRIDDEN_NBT, true);
        if (this.stickPermanentButton != null) this.stickPermanentButton.setMessage(stickPermanentText());
        this.updateStickTimeControls();
    }

    private void updateStickTimeControls() {
        boolean timed = !this.stickPermanent;
        if (this.stickMinField != null) this.stickMinField.setEditable(timed);
        if (this.stickMaxField != null) this.stickMaxField.setEditable(timed);
        if (this.stickMinMinusButton != null) this.stickMinMinusButton.active = timed;
        if (this.stickMinPlusButton != null) this.stickMinPlusButton.active = timed;
        if (this.stickMaxMinusButton != null) this.stickMaxMinusButton.active = timed;
        if (this.stickMaxPlusButton != null) this.stickMaxPlusButton.active = timed;
    }

    private void resetWeightToDefault() {
        double defaultWeight = Math.max(CubePhysicalProperties.MIN_WEIGHT,
                Math.min(CubePhysicalProperties.MAX_WEIGHT, this.data.getDouble("DefaultWeight")));
        this.data.putDouble("Weight", defaultWeight);
        this.data.putBoolean("WeightOverridden", false);
        if (this.weightField != null) {
            this.weightField.setValue(formatWeight(defaultWeight));
            this.weightField.setFocus(true);
            this.setFocused(this.weightField);
        }
    }

    private void refreshCurrentPage() {
        this.openPage(this.page);
    }

    private void openParentPage() {
        if (this.page == Page.IGNORE) this.openPage(Page.DISABLE);
        else if (this.page == Page.BUOYANCY || this.page == Page.CUBE_WEIGHT) this.openPage(Page.CUBE_OPTIONS);
        else this.openPage(Page.MAIN);
    }

    private void openPage(Page nextPage) {
        this.preserveName();
        this.preserveWeight();
        this.preserveStickTime();
        this.preserveRedirectionDistance();
        if (this.minecraft != null) this.minecraft.setScreen(new IcePickScreen(this.data, nextPage));
    }

    private void saveAndClose() {
        this.preserveName();
        this.preserveWeight();
        this.preserveStickTime();
        this.preserveRedirectionDistance();
        if (this.data.getBoolean(CubeDropperIcePickSelectionScreen.MULTI_EDITOR_NBT)) {
            this.returnToMultiDropperSelection();
            return;
        }
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveIcePickPacket(
                this.data.getInt("EntityId"), this.data));
        this.onClose();
    }

    /** Multi-cube dropper edits stay client-side until the numbered selector's final Done is pressed. */
    private void returnToMultiDropperSelection() {
        this.preserveName();
        this.preserveWeight();
        this.preserveStickTime();
        this.preserveRedirectionDistance();
        CubeDropperIcePickSelectionScreen.returnFromEditor(this.data);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean weightWasFocused = this.weightField != null && this.weightField.isFocused();
        boolean stickMinWasFocused = this.stickMinField != null && this.stickMinField.isFocused();
        boolean stickMaxWasFocused = this.stickMaxField != null && this.stickMaxField.isFocused();
        boolean redirectionWasFocused = this.redirectionDistanceField != null && this.redirectionDistanceField.isFocused();
        if (button == 1) {
            for (RightClickArea area : this.rightClickAreas) {
                if (area.contains(mouseX, mouseY)) {
                    area.action.run();
                    return true;
                }
            }
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (weightWasFocused && this.weightField != null && !this.weightField.isFocused()) {
            this.preserveWeight();
        }
        if ((stickMinWasFocused && this.stickMinField != null && !this.stickMinField.isFocused())
                || (stickMaxWasFocused && this.stickMaxField != null && !this.stickMaxField.isFocused())) {
            this.preserveStickTime();
        }
        if (redirectionWasFocused && this.redirectionDistanceField != null && !this.redirectionDistanceField.isFocused()) {
            this.preserveRedirectionDistance();
        }
        return handled;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.page == Page.MAIN) this.saveAndClose();
            else this.openParentPage();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (this.page == Page.MAIN) {
                if (this.data.getBoolean(CubeDropperIcePickSelectionScreen.MULTI_EDITOR_NBT)) {
                    this.returnToMultiDropperSelection();
                } else {
                    this.onClose();
                }
            } else this.openParentPage();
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

        String entityType = this.data.getBoolean("Turret") ? "Turret" : "Cube";
        String suffix;
        switch (this.page) {
            case DISABLE: suffix = " - Disable"; break;
            case CUBE_OPTIONS: suffix = " - Cube Options"; break;
            case TURRET_OPTIONS: suffix = " - Turret Options"; break;
            case IGNORE: suffix = " - Ignore"; break;
            case BUOYANCY: suffix = " - Buoyancy"; break;
            case CUBE_WEIGHT: suffix = " - Cube Weight"; break;
            default: suffix = "";
        }
        drawCenteredString(matrixStack, this.font, "Ice Pick - " + entityType + suffix,
                this.left + PANEL_WIDTH / 2, this.top + TITLE_Y, COLOR_LABEL);

        if (this.page == Page.MAIN) {
            this.drawSectionHeader(matrixStack, "Identity", NAME_HEADER_Y);
            this.drawFieldLabel(matrixStack, "Name", 60, NAME_ROW_Y);
            this.drawSectionHeader(matrixStack, "Entity options", OPTIONS_HEADER_Y);
        } else if (this.page == Page.DISABLE) {
            this.drawSectionHeader(matrixStack, "Disable options", 27);
        } else if (this.page == Page.CUBE_OPTIONS) {
            this.drawSectionHeader(matrixStack, "Cube options", 27);
        } else if (this.page == Page.CUBE_WEIGHT) {
            this.drawSectionHeader(matrixStack, "Cube Weight", 27);
            this.drawFieldLabel(matrixStack, "Weight", 60, 45);
            this.drawSectionHeader(matrixStack, "Cohesion Stick Time", 96);
            drawCenteredString(matrixStack, this.font, "Min", this.left + LEFT_COLUMN_X + COLUMN_WIDTH / 2, this.top + 104, COLOR_LABEL);
            drawCenteredString(matrixStack, this.font, "Max", this.left + RIGHT_COLUMN_X + COLUMN_WIDTH / 2, this.top + 104, COLOR_LABEL);
        } else if (this.page == Page.TURRET_OPTIONS) {
            this.drawSectionHeader(matrixStack, "Turret options", 27);
        } else if (this.page == Page.IGNORE) {
            this.drawSectionHeader(matrixStack, "Ignored test elements", 27);
        } else {
            this.drawSectionHeader(matrixStack, "Buoyant fluids", 27);
        }

        super.render(matrixStack, mouseX, mouseY, partialTicks);
        for (TooltipArea area : this.tooltips) {
            if (area.contains(mouseX, mouseY)) {
                this.renderTooltip(matrixStack, new StringTextComponent(area.text), mouseX, mouseY);
                break;
            }
        }
    }

    private void drawSectionHeader(MatrixStack matrixStack, String text, int y) {
        this.font.draw(matrixStack, text, this.left + 12, this.top + y, COLOR_ACCENT);
        int ruleLeft = this.left + 12 + this.font.width(text) + 5;
        int ruleRight = this.left + PANEL_WIDTH - 12;
        if (ruleRight > ruleLeft) {
            fill(matrixStack, ruleLeft, this.top + y + 3, ruleRight, this.top + y + 4, COLOR_DIVIDER);
        }
    }


    private void drawFlatTextFieldFrame(MatrixStack matrixStack, int x, int y, int width, int height) {
        fill(matrixStack, x, y, x + width, y + height, COLOR_BUTTON_BORDER);
        fill(matrixStack, x + 1, y + 1, x + width - 1, y + height - 1, COLOR_BUTTON);
    }

    private void drawFieldLabel(MatrixStack matrixStack, String text, int labelRight, int rowY) {
        this.font.draw(matrixStack, text, this.left + labelRight - this.font.width(text),
                this.top + rowY + (FIELD_HEIGHT - 8) / 2.0F, COLOR_LABEL);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static boolean isValidWeightText(String value) {
        return value == null || value.isEmpty()
                || value.matches("[0-9]{0,2}(\\.[0-9]{0,2})?[xX]?");
    }

    private static boolean isValidStickTimeText(String value) {
        return value == null || value.isEmpty() || value.matches("[0-9]{0,3}");
    }

    private static int parseStickTime(String value, int fallback) {
        int parsed = fallback;
        try {
            if (value != null && !value.trim().isEmpty()) parsed = Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            parsed = fallback;
        }
        return CohesionGelConfig.clampSeconds(parsed);
    }

    private static double parseWeight(String value, double fallback) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.endsWith("x") || normalized.endsWith("X")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        double parsed = fallback;
        try {
            if (!normalized.isEmpty()) parsed = Double.parseDouble(normalized);
        } catch (NumberFormatException ignored) {
            parsed = fallback;
        }
        if (!Double.isFinite(parsed)) parsed = fallback;
        return Math.max(CubePhysicalProperties.MIN_WEIGHT,
                Math.min(CubePhysicalProperties.MAX_WEIGHT, parsed));
    }

    private static String formatWeight(double weight) {
        double clamped = Math.max(CubePhysicalProperties.MIN_WEIGHT,
                Math.min(CubePhysicalProperties.MAX_WEIGHT, weight));
        return String.format(Locale.ROOT, "%.2fx", clamped);
    }

    private static final class FlatButton extends Button {
        private final int textColor;

        private FlatButton(int x, int y, int width, int height, ITextComponent text, int textColor,
                           IPressable pressable) {
            super(x, y, width, height, text, pressable);
            this.textColor = textColor;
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
            int color = this.active ? this.textColor : 0xFF777777;
            drawCenteredString(matrixStack, minecraft.font, this.getMessage(),
                    this.x + this.width / 2, this.y + (this.height - 8) / 2, color);
        }
    }

    private static class TooltipArea {
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final String text;

        private TooltipArea(int x, int y, int width, int height, String text) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.text = text;
        }

        protected boolean contains(double mouseX, double mouseY) {
            return mouseX >= this.x && mouseX < this.x + this.width
                    && mouseY >= this.y && mouseY < this.y + this.height;
        }
    }

    private static final class RightClickArea extends TooltipArea {
        private final Runnable action;

        private RightClickArea(int x, int y, int width, int height, Runnable action) {
            super(x, y, width, height, "");
            this.action = action;
        }
    }
}
