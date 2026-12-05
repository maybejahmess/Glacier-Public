package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Temporary Clipbrush Portal-Gun shot locks active only while the player overlaps the zone. */
public final class ClipbrushPortalGunInsideLockScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private int mode;
    private int lockMask;

    public ClipbrushPortalGunInsideLockScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - While Inside Shot Locks");
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.mode = ClipbrushZoneConfiguration.sanitizePortalGunLockMode(
                data.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT));
        this.lockMask = ClipbrushZoneConfiguration.sanitizeMask(
                data.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT));
        preserve();
    }

    @Override
    protected void init() {
        begin(220);
        int y = top + 41;
        addOption(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y, "Enabled",
                mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_INSIDE,
                this::toggleEnabled,
                "Persistent and While Inside are mutually exclusive. Enabling this mode disables Persistent.");

        y += ROW_SPACING + 4;
        addInsideShot(left + LEFT_COLUMN_X, y, "Primary", ClipbrushZoneConfiguration.PRIMARY_MASK);
        addInsideShot(left + RIGHT_COLUMN_X, y, "Secondary", ClipbrushZoneConfiguration.SECONDARY_MASK);
        y += ROW_SPACING;
        addInsideShot(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                "Tertiary", ClipbrushZoneConfiguration.TERTIARY_MASK);

        addBackDone(this::back, data);
    }

    private void toggleEnabled() {
        mode = mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_INSIDE
                ? ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NONE
                : ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_INSIDE;
        preserve();
        reopen();
    }

    private void addInsideShot(int x, int y, String name, int bit) {
        addOption(x, y, name, (lockMask & bit) != 0, () -> toggleInside(bit),
                "Lock this shot only while the player is inside the Clipbrush.");
    }

    private void toggleInside(int bit) {
        lockMask ^= bit;
        preserve();
        reopen();
    }

    private void preserve() {
        mode = ClipbrushZoneConfiguration.sanitizePortalGunLockMode(mode);
        lockMask = ClipbrushZoneConfiguration.sanitizeMask(lockMask);
        data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT, mode);
        data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT, lockMask);
        if (mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_INSIDE) {
            data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT, 0);
        }
    }

    private void reopen() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushPortalGunInsideLockScreen(data));
    }

    private void back() {
        preserve();
        if (minecraft != null) minecraft.setScreen(new ClipbrushPortalGunLockOptionsScreen(data));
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
        renderFrame(ms, "While Inside shot locks");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
