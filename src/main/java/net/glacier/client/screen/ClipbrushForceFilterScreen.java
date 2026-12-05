package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Per-boundary entity filters for Clipbrush Force. */
public final class ClipbrushForceFilterScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushForceFilterScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Force - Push");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(198);
        int r0 = top + 41;
        int r1 = r0 + ROW_SPACING;
        int r2 = r1 + ROW_SPACING;
        int r3 = r2 + ROW_SPACING;

        addOption(left + LEFT_COLUMN_X, r0, "Players", value(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT), "Force pushes players inside this boundary.");
        addOption(left + RIGHT_COLUMN_X, r0, "Cubes", value(ClipbrushZoneConfiguration.FORCE_CUBES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_CUBES_NBT), "Force pushes PortalMod/Glacier cubes.");

        addOption(left + LEFT_COLUMN_X, r1, "Mobs", value(ClipbrushZoneConfiguration.FORCE_MOBS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_MOBS_NBT), "Force pushes animals and hostile mobs.");
        addOption(left + RIGHT_COLUMN_X, r1, "Test Elements", value(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT), "Force pushes PortalMod test-element entities not covered by Cubes.");

        addOption(left + LEFT_COLUMN_X, r2, "Items", value(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT), "Force pushes dropped item entities.");
        addOption(left + RIGHT_COLUMN_X, r2, "Projectiles", value(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT), "Force pushes projectile entities such as arrows and snowballs.");

        addOption(left + LEFT_COLUMN_X, r3, "Vehicles", value(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT), "Force pushes boats and minecarts.");
        addOption(left + RIGHT_COLUMN_X, r3, "Other", value(ClipbrushZoneConfiguration.FORCE_MISC_NBT),
                () -> toggle(ClipbrushZoneConfiguration.FORCE_MISC_NBT), "Force pushes entities not covered by another Force filter.");

        addBackDone(this::back, data);
    }

    private boolean value(String key) {
        if (data.contains(key, 1)) return data.getBoolean(key);
        return ClipbrushZoneConfiguration.defaultBrushProfile().getBoolean(key);
    }

    private void toggle(String key) {
        data.putBoolean(key, !value(key));
        minecraft.setScreen(new ClipbrushForceFilterScreen(data));
    }

    private void back() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushForceOptionsScreen(data));
    }

    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            back();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float pt) {
        renderFrame(ms, "Force push filters");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
