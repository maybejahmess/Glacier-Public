package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Hammer submenu for one Antline Indicator's allowed output categories. */
public final class AntlineIndicatorAllowedOutputsScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 184;
    private static final int OUTPUT_START_Y = 41;

    private final CompoundNBT data;
    private int mask;

    AntlineIndicatorAllowedOutputsScreen(CompoundNBT data) {
        super("Hammer - Indicator - Allowed Outputs");
        this.data = data == null ? new CompoundNBT() : data.copy();
        this.mask = this.data.contains(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, 99)
                ? AntlineIndicatorOutputConfiguration.sanitizeMask(
                        this.data.getInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT))
                : AntlineIndicatorOutputConfiguration.allMask();
        preserveMask();
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);

        AntlineIndicatorOutputConfiguration.Category[] categories =
                AntlineIndicatorOutputConfiguration.Category.values();
        for (int i = 0; i < categories.length; i++) {
            AntlineIndicatorOutputConfiguration.Category category = categories[i];
            int column = i % 2;
            int row = i / 2;
            int x = this.left + (column == 0 ? LEFT_COLUMN_X : RIGHT_COLUMN_X);
            int y = this.top + OUTPUT_START_Y + row * ROW_SPACING;
            addOption(x, y, category.label, enabled(category),
                    () -> toggle(category),
                    "Allows this Indicator to control " + category.label + ".");
        }

        addDoneBack(this::saveAndClose, this::back);
    }

    private boolean enabled(AntlineIndicatorOutputConfiguration.Category category) {
        return (this.mask & category.bit) != 0;
    }

    private void toggle(AntlineIndicatorOutputConfiguration.Category category) {
        if (enabled(category)) this.mask &= ~category.bit;
        else this.mask |= category.bit;
        preserveMask();
        reopen();
    }


    private void preserveMask() {
        this.mask = AntlineIndicatorOutputConfiguration.sanitizeMask(this.mask);
        this.data.putInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, this.mask);
    }

    private void reopen() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(new AntlineIndicatorAllowedOutputsScreen(this.data));
        }
    }

    private void saveAndClose() {
        preserveMask();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(0, this.data));
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    private void back() {
        preserveMask();
        AntlineIndicatorOutputScreen.openEditor(this.data);
    }

    @Override
    public void onClose() {
        back();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            back();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            saveAndClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, "Allowed Outputs");
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
