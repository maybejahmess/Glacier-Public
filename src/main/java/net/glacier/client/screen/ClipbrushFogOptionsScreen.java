package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Hub for the three independent Clipbrush fog editors. */
public final class ClipbrushFogOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushFogOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Fog");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(184);
        int y = top + 46;
        addNavigation(left + LEFT_COLUMN_X, y, "Fog >",
                () -> minecraft.setScreen(new ClipbrushFogCoreOptionsScreen(data)),
                "Fog color, distance, strength, and the main Fog on/off toggle.");
        addNavigation(left + RIGHT_COLUMN_X, y, "Pulse >",
                () -> minecraft.setScreen(new ClipbrushFogFadeOptionsScreen(data)),
                "Configure the optional Darkness-style fog pulse.");

        y += ROW_SPACING;
        addNavigation(left + LEFT_COLUMN_X, y, "Fade >",
                () -> minecraft.setScreen(new ClipbrushFogTransitionOptionsScreen(data)),
                "Smoothly fade fog in when entering the boundary and out after leaving it.");

        y += ROW_SPACING;
        int mode = ClipbrushZoneConfiguration.clampBoundaryMode(
                data.getInt(ClipbrushZoneConfiguration.FOG_BOUNDARY_MODE_NBT));
        addNavigation(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                "Zone: " + (mode == 0 ? "Inside" : mode == 1 ? "Keep" : "Clear"),
                () -> { data.putInt(ClipbrushZoneConfiguration.FOG_BOUNDARY_MODE_NBT, (mode + 1) % 3);
                    minecraft.setScreen(new ClipbrushFogOptionsScreen(data)); },
                "Inside Only: fade out on exit. Keep Fog: retain this fog after leaving. "
                        + "Clear Fog: remove retained fog when entering this Clipbrush.");

        addDoneBack(this::saveAndClose, this::back);
    }

    private void saveAndClose() {
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,
                ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(
                new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushAtmosphereOptionsScreen(data));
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
        renderFrame(ms, "Fog");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
