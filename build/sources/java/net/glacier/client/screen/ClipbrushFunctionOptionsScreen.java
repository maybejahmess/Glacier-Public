package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Parent Function page for all Clipbrush contact actions. */
public final class ClipbrushFunctionOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushFunctionOptionsScreen(CompoundNBT d) {
        super("Hammer - Clipbrush - Function");
        this.data = d == null ? new CompoundNBT() : d.copy();
    }

    @Override
    protected void init() {
        begin(154);
        int y = top + 41;
        addNavigation(left + LEFT_COLUMN_X, y, "Fizzle Options >",
                () -> minecraft.setScreen(new ClipbrushEffectsOptionsScreen(data)),
                "Cube fizzling and portal reset settings.");
        addNavigation(left + RIGHT_COLUMN_X, y, "Kill Options >",
                () -> minecraft.setScreen(new ClipbrushKillOptionsScreen(data)),
                "Choose what dies on contact.");
        y += ROW_SPACING;
        addNavigation(left + LEFT_COLUMN_X, y, "Atmosphere >",
                () -> minecraft.setScreen(new ClipbrushAtmosphereOptionsScreen(data)),
                "Configure underwater-style air loss and camera Fog inside this Clipbrush.");
        addBackDone(this::back, data);
    }

    private void back() {
        ClipbrushZoneScreen.openEditor(data);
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
        renderFrame(ms, "Function");
        super.render(ms, mx, my, pt);
        renderTooltips(ms, mx, my);
    }
}
