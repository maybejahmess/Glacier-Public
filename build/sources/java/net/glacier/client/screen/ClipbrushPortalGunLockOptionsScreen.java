package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Root navigation for the two mutually-exclusive Clipbrush Portal-Gun lock modes. */
public final class ClipbrushPortalGunLockOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushPortalGunLockOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Gun Shot Locking");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(176);
        int y = top + 41;
        addNavigation(left + LEFT_COLUMN_X, y, "Persistent >",
                () -> minecraft.setScreen(new ClipbrushPortalGunPersistentLockScreen(data)),
                "Lock/unlock selected shots on entry. Changes remain after leaving until another Persistent zone changes them.");
        addNavigation(left + RIGHT_COLUMN_X, y, "While Inside >",
                () -> minecraft.setScreen(new ClipbrushPortalGunInsideLockScreen(data)),
                "Lock selected shots only while the player overlaps this Clipbrush, then restore them on exit.");
        addBackDone(this::back, data);
    }

    private void back() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushPortalOptionsScreen(data));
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
        renderFrame(ms, "Portal Gun shot locking");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
