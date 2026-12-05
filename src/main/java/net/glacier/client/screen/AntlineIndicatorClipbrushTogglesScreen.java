package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Selective live Clipbrush feature controls for one placed Antline Indicator. */
public final class AntlineIndicatorClipbrushTogglesScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 196;
    private static final int START_Y = 41;

    private final CompoundNBT data;
    private int mask;

    AntlineIndicatorClipbrushTogglesScreen(CompoundNBT source) {
        super("Hammer - Indicator - Clipbrush Toggles");
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.mask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(
                this.data.getInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT));
        preserve();
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);
        AntlineIndicatorOutputConfiguration.ClipbrushToggle[] toggles =
                AntlineIndicatorOutputConfiguration.ClipbrushToggle.values();
        for (int i = 0; i < toggles.length; i++) {
            AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle = toggles[i];
            int column = i % 2;
            int row = i / 2;
            int x = left + (column == 0 ? LEFT_COLUMN_X : RIGHT_COLUMN_X);
            int y = top + START_Y + row * ROW_SPACING;
            AntlineIndicatorClipbrushFilteredTogglesScreen.Group group = groupFor(toggle);
            if (group != null) {
                addNavigation(x, y, toggle.label + " >", () -> openGroup(group), tooltip(toggle));
            } else {
                addOption(x, y, toggle.label, enabled(toggle), () -> toggle(toggle), tooltip(toggle));
            }
        }
        addDoneBack(this::saveAndClose, this::back);
    }

    private String tooltip(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle) {
        switch (toggle) {
            case COLLISION: return "Choose which configured collision filters this Indicator controls. Entrance/Exit geometry is never toggled.";
            case FOG: return "Antline power independently enables the boundary's configured Smoke/Fog effect.";
            case AIR_DRAIN: return "Antline power independently enables Air Drain.";
            case FORCE: return "Choose which Force target filters this Indicator controls.";
            case DARKNESS: return "Antline power independently enables Darkness.";
            case LIGHTING: return "Antline power independently enables virtual Lighting.";
            case FIZZLE: return "Choose which fizzle behavior this Indicator controls.";
            case RESET_PORTALS: return "Choose Primary, Secondary, and/or Tertiary portal reset control.";
            case KILL: return "Choose which configured Kill filters this Indicator controls.";
            case PORTAL_BLOCKING: return "Choose portal-shot and placement ends independently.";
            default: return "Controls this Clipbrush feature independently.";
        }
    }

    private AntlineIndicatorClipbrushFilteredTogglesScreen.Group groupFor(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle) {
        switch (toggle) {
            case COLLISION: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.COLLISION;
            case FORCE: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.FORCE;
            case FIZZLE: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.FIZZLE;
            case RESET_PORTALS: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.RESET_PORTALS;
            case KILL: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.KILL;
            case PORTAL_BLOCKING: return AntlineIndicatorClipbrushFilteredTogglesScreen.Group.PORTAL_BLOCKING;
            default: return null;
        }
    }

    private void openGroup(AntlineIndicatorClipbrushFilteredTogglesScreen.Group group) {
        preserve();
        if (minecraft != null) minecraft.setScreen(new AntlineIndicatorClipbrushFilteredTogglesScreen(data, group));
    }

    private boolean enabled(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle) {
        return (mask & toggle.bit) != 0;
    }

    private void toggle(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle) {
        if (enabled(toggle)) mask &= ~toggle.bit;
        else mask |= toggle.bit;
        preserve();
        if (minecraft != null) minecraft.setScreen(new AntlineIndicatorClipbrushTogglesScreen(data));
    }

    private void preserve() {
        mask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(mask);
        data.putInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT, mask);
        long subMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(
                data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT));
        data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, subMask);
    }

    private void saveAndClose() {
        preserve();
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(new net.glacier.network.IcePickNetwork.SaveHammerPacket(0, data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() {
        preserve();
        AntlineIndicatorOutputScreen.openEditor(data);
    }

    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { saveAndClose(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, "Clipbrush Toggles");
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
