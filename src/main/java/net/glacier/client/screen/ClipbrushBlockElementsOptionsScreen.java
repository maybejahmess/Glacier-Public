package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Clipbrush element blocking options. */
public final class ClipbrushBlockElementsOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushBlockElementsOptionsScreen(CompoundNBT d) {
        super("Hammer - Clipbrush - Block Elements");
        this.data = d == null ? new CompoundNBT() : d.copy();
    }

    @Override
    protected void init() {
        begin(154);
        int r0 = top + 41;
        int r1 = r0 + ROW_SPACING;
        addOption(left + LEFT_COLUMN_X, r0, "Block Lasers",
                data.getBoolean(ClipbrushZoneConfiguration.BLOCK_LASERS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.BLOCK_LASERS_NBT),
                "Stops lasers at the boundary.");
        addOption(left + RIGHT_COLUMN_X, r0, "Block Cubes", data.getBoolean("BlockCubes"),
                () -> toggle("BlockCubes"),
                "Stops cubes at the boundary.");
        addOption(left + LEFT_COLUMN_X, r1, "Block Turrets",
                data.getBoolean(ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT),
                "Stops turrets at the boundary.");
        addOption(left + RIGHT_COLUMN_X, r1, "Block Bullets",
                data.getBoolean(ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT),
                () -> toggle(ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT),
                "Stops turret bullets at the boundary.");
        addBackDone(this::back, data);
    }

    private void toggle(String key) {
        data.putBoolean(key, !data.getBoolean(key));
        minecraft.setScreen(new ClipbrushBlockElementsOptionsScreen(data));
    }

    private void back() {
        if (minecraft != null) minecraft.setScreen(new ClipbrushBlockingOptionsScreen(data));
    }

    @Override public void onClose() { back(); }
    @Override public boolean keyPressed(int k,int s,int m) {
        if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) {
            back(); return true;
        }
        return super.keyPressed(k,s,m);
    }
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt) {
        renderFrame(ms,"Block elements"); super.render(ms,mx,my,pt); renderTooltips(ms,mx,my);
    }
}
