package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Ice Pick functional/visual disable editor for placed Portal test elements. */
public final class TestElementDisableScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private boolean functionallyDisabled;
    private boolean visuallyDisabled;

    private TestElementDisableScreen(CompoundNBT data) {
        super("Ice Pick - " + displayName(data));
        this.data = data == null ? new CompoundNBT() : data.copy();
        this.functionallyDisabled = this.data.getBoolean(TestElementDisableConfiguration.DISABLED_NBT);
        this.visuallyDisabled = this.data.getBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT);
    }

    private static String displayName(CompoundNBT data) {
        if (data == null) return "Test Element";
        String name = data.getString(TestElementDisableConfiguration.DISPLAY_NAME_NBT);
        return name == null || name.trim().isEmpty() ? "Test Element" : name;
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new TestElementDisableScreen(data));
    }

    @Override
    protected void init() {
        begin(128);
        int y = this.top + 41;
        addOption(this.left + LEFT_COLUMN_X, y, "Function Disabled", this.functionallyDisabled,
                this::toggleFunctional,
                "Stops this test element's gameplay function without forcing the disabled texture.");
        addOption(this.left + RIGHT_COLUMN_X, y, "Visual Disabled", this.visuallyDisabled,
                this::toggleVisual,
                "Uses this test element's gray/off disabled visuals without stopping its gameplay function.");
        addDoneCancel(this::saveAndClose, this::onClose);
    }

    private void toggleFunctional() {
        this.functionallyDisabled = !this.functionallyDisabled;
        preserve();
        if (this.minecraft != null) this.minecraft.setScreen(new TestElementDisableScreen(this.data));
    }

    private void toggleVisual() {
        this.visuallyDisabled = !this.visuallyDisabled;
        preserve();
        if (this.minecraft != null) this.minecraft.setScreen(new TestElementDisableScreen(this.data));
    }

    private void preserve() {
        this.data.putBoolean(TestElementDisableConfiguration.DISABLED_NBT, this.functionallyDisabled);
        this.data.putBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT, this.visuallyDisabled);
    }

    private void saveAndClose() {
        preserve();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveIcePickPacket(0, this.data));
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            saveAndClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, "Disable");
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
