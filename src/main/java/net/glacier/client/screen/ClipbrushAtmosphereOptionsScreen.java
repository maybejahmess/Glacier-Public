package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

public final class ClipbrushAtmosphereOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushAtmosphereOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Atmosphere");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(132);
        int y = top + 43;
        addOption(left + LEFT_COLUMN_X, y, "Air Drain",
                data.getBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT),
                this::toggleAirDrain,
                "Slowly drains the player's air meter at underwater speed while they remain inside the Clipbrush.");
        addOption(left + RIGHT_COLUMN_X, y, "No Air Resistance",
                data.getBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT),
                this::toggleAirResistance,
                "Removes LivingEntity air drag while the entity is touching or inside this Clipbrush boundary.");
        y += ROW_SPACING;
        addNavigation(left + LEFT_COLUMN_X, y, "Fog >",
                () -> minecraft.setScreen(new ClipbrushFogOptionsScreen(data)),
                "Open Fog controls for appearance, Darkness-style Pulse, and boundary Fade.");
        addDoneBack(this::saveAndClose, this::back);
    }

    private void toggleAirDrain() {
        data.putBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT));
        if (minecraft != null) minecraft.setScreen(new ClipbrushAtmosphereOptionsScreen(data));
    }

    private void toggleAirResistance() {
        data.putBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT));
        if (minecraft != null) minecraft.setScreen(new ClipbrushAtmosphereOptionsScreen(data));
    }

    private void saveAndClose() {
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(
                new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() {
        // Back is submenu navigation, not Cancel: keep the edited atmosphere values in the selected boundary draft.
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        if (minecraft != null) minecraft.setScreen(new ClipbrushFunctionOptionsScreen(data));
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
        renderFrame(ms, "Atmosphere");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
