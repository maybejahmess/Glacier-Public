package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.network.IcePickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Numbered selector for up to six complete virtual Clipbrushes owned by one controller block. */
public final class ClipbrushBrushSelectionScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    private ClipbrushBrushSelectionScreen(CompoundNBT source) {
        super("Hammer - Clipbrushes");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new ClipbrushBrushSelectionScreen(data));
    }

    @Override
    protected void init() {
        begin(132);
        int count = ClipbrushZoneConfiguration.boundaryCount(data);
        int y = top + 43;
        int buttonW = 24, gap = 4;
        int total = (count + 2) * buttonW + (count + 1) * gap;
        int x = left + (PANEL_WIDTH - total) / 2;

        FlatButton minus = new FlatButton(x, y, buttonW, FIELD_HEIGHT, new StringTextComponent("-"), 0xFFFFFFFF,
                b -> changeCount(-1));
        minus.active = count > 1;
        addButton(minus);
        x += buttonW + gap;

        for (int i = 0; i < count; i++) {
            final int index = i;
            addButton(new FlatButton(x, y, buttonW, FIELD_HEIGHT,
                    new StringTextComponent(Integer.toString(i + 1)), COLOR_LABEL,
                    b -> edit(index)));
            x += buttonW + gap;
        }

        FlatButton plus = new FlatButton(x, y, buttonW, FIELD_HEIGHT, new StringTextComponent("+"), 0xFFFFFFFF,
                b -> changeCount(1));
        plus.active = count < ClipbrushZoneConfiguration.MAX_BOUNDARIES;
        addButton(plus);

        addDoneCancel(this::save, this::cancel);
    }

    private void edit(int index) {
        ClipbrushZoneConfiguration.loadBoundaryProfileIntoRoot(data, index);
        ClipbrushZoneScreen.openEditor(data);
    }

    private void changeCount(int delta) {
        int old = ClipbrushZoneConfiguration.boundaryCount(data);
        int next = Math.max(1, Math.min(ClipbrushZoneConfiguration.MAX_BOUNDARIES, old + delta));
        if (next == old) return;
        ClipbrushZoneConfiguration.setBoundaryCount(data, next);
        if (next == 1) {
            ClipbrushZoneConfiguration.loadBoundaryProfileIntoRoot(data, 0);
            ClipbrushZoneScreen.openEditor(data);
            return;
        }
        minecraft.setScreen(new ClipbrushBrushSelectionScreen(data));
    }

    private void save() {
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }
    private void cancel() { if (minecraft != null) minecraft.setScreen(null); }

    @Override public void onClose() { cancel(); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) { cancel(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { save(); return true; }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float partialTicks) {
        renderFrame(ms, "Clipbrush Selection");
        super.render(ms, mx, my, partialTicks);
        renderTooltips(ms, mx, my);
    }
}
