package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Contact-kill filters, independent from the Clipbrush collision filters. */
public final class ClipbrushKillOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushKillOptionsScreen(CompoundNBT d) {
        super("Hammer - Clipbrush - Kill Options");
        this.data = d == null ? new CompoundNBT() : d.copy();
    }

    @Override
    protected void init() {
        begin(198);
        int r0 = top + 41;
        int r1 = r0 + ROW_SPACING;
        int r2 = r1 + ROW_SPACING;
        int r3 = r2 + ROW_SPACING;

        addOption(left + LEFT_COLUMN_X, r0, "Kill Players", data.getBoolean(ClipbrushZoneConfiguration.KILL_PLAYERS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_PLAYERS_NBT),
                "Kills players on contact. Creative players are ignored.");
        addOption(left + RIGHT_COLUMN_X, r0, "Kill Cubes", data.getBoolean(ClipbrushZoneConfiguration.KILL_CUBES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_CUBES_NBT),
                "Destroys cubes on contact.");

        addOption(left + LEFT_COLUMN_X, r1, "Kill Mobs", data.getBoolean(ClipbrushZoneConfiguration.KILL_MOBS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_MOBS_NBT),
                "Kills animals and monsters on contact.");
        addOption(left + RIGHT_COLUMN_X, r1, "Kill Test Elements", data.getBoolean(ClipbrushZoneConfiguration.KILL_TEST_ELEMENTS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_TEST_ELEMENTS_NBT),
                "Kills PortalMod test elements on contact.");

        addOption(left + LEFT_COLUMN_X, r2, "Kill Items", data.getBoolean(ClipbrushZoneConfiguration.KILL_ITEMS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_ITEMS_NBT),
                "Deletes dropped items on contact.");
        addOption(left + RIGHT_COLUMN_X, r2, "Kill Projectiles", data.getBoolean(ClipbrushZoneConfiguration.KILL_PROJECTILES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_PROJECTILES_NBT),
                "Deletes projectiles on contact.");

        addOption(left + LEFT_COLUMN_X, r3, "Kill Vehicles", data.getBoolean(ClipbrushZoneConfiguration.KILL_VEHICLES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_VEHICLES_NBT),
                "Deletes boats and minecarts on contact.");
        addOption(left + RIGHT_COLUMN_X, r3, "Kill Other", data.getBoolean(ClipbrushZoneConfiguration.KILL_MISC_NBT),
                () -> toggle(ClipbrushZoneConfiguration.KILL_MISC_NBT),
                "Deletes anything not covered by the other options.");

        addBackDone(this::back, data);
    }

    private void toggle(String key) {
        data.putBoolean(key, !data.getBoolean(key));
        minecraft.setScreen(new ClipbrushKillOptionsScreen(data));
    }

    private void back() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushFunctionOptionsScreen(data));
    }

    @Override public void onClose() { back(); }
    @Override public boolean keyPressed(int k, int s, int m) {
        if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) {
            back();
            return true;
        }
        return super.keyPressed(k, s, m);
    }
    @Override public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Kill options");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
