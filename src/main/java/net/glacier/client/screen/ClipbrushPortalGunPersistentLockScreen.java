package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Persistent Clipbrush Portal-Gun shot locks: No Change / Lock / Unlock per shot. */
public final class ClipbrushPortalGunPersistentLockScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private int mode;
    private int lockMask;
    private int unlockMask;

    public ClipbrushPortalGunPersistentLockScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Persistent Shot Locks");
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.mode = ClipbrushZoneConfiguration.sanitizePortalGunLockMode(
                data.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT));
        this.lockMask = ClipbrushZoneConfiguration.sanitizeMask(
                data.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT));
        this.unlockMask = ClipbrushZoneConfiguration.sanitizeMask(
                data.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT)) & ~lockMask;
        preserve();
    }

    @Override
    protected void init() {
        begin(220);
        int y = top + 41;
        addOption(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y, "Enabled",
                mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_PERSISTENT,
                this::toggleEnabled,
                "Persistent and While Inside are mutually exclusive. Enabling this mode disables While Inside.");

        y += ROW_SPACING + 4;
        addPersistentShot(left + LEFT_COLUMN_X, y, "Primary", ClipbrushZoneConfiguration.PRIMARY_MASK);
        addPersistentShot(left + RIGHT_COLUMN_X, y, "Secondary", ClipbrushZoneConfiguration.SECONDARY_MASK);
        y += ROW_SPACING;
        addPersistentShot(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                "Tertiary", ClipbrushZoneConfiguration.TERTIARY_MASK);

        addBackDone(this::back, data);
    }

    private void toggleEnabled() {
        mode = mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_PERSISTENT
                ? ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NONE
                : ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_PERSISTENT;
        preserve();
        reopen();
    }

    private void addPersistentShot(int x, int y, String name, int bit) {
        addNavigation(x, y, name + ": " + persistentAction(bit), () -> cyclePersistent(bit),
                "No Change leaves this shot alone. Lock persists after exit. Unlock clears a previous Persistent-zone lock.");
    }

    private String persistentAction(int bit) {
        if ((lockMask & bit) != 0) return "Lock";
        if ((unlockMask & bit) != 0) return "Unlock";
        return "No Change";
    }

    private void cyclePersistent(int bit) {
        if ((lockMask & bit) != 0) {
            lockMask &= ~bit;
            unlockMask |= bit;
        } else if ((unlockMask & bit) != 0) {
            unlockMask &= ~bit;
        } else {
            lockMask |= bit;
            unlockMask &= ~bit;
        }
        preserve();
        reopen();
    }

    private void preserve() {
        mode = ClipbrushZoneConfiguration.sanitizePortalGunLockMode(mode);
        lockMask = ClipbrushZoneConfiguration.sanitizeMask(lockMask);
        unlockMask = ClipbrushZoneConfiguration.sanitizeMask(unlockMask) & ~lockMask;
        data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT, mode);
        data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT, lockMask);
        data.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT, unlockMask);
    }

    private void reopen() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushPortalGunPersistentLockScreen(data));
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
        renderFrame(ms, "Persistent shot locks");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
