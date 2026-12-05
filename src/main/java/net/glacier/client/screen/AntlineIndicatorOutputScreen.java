package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Main Hammer screen for one placed Antline Indicator. */
public final class AntlineIndicatorOutputScreen extends ClipbrushGuiBase {
    private static final int PANEL_HEIGHT = 150;

    private final CompoundNBT data;

    private AntlineIndicatorOutputScreen(CompoundNBT data) {
        super("Hammer - Antline Indicator");
        this.data = data == null ? new CompoundNBT() : data.copy();

        // Old/pre-filter saves should always start with every output allowed.
        if (!this.data.contains(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, 99)) {
            this.data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, 0L);
        } else {
            this.data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(
                            this.data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT)));
        }
        if (!this.data.contains(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, 99)) {
            this.data.putInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.allMask());
        }
    }

    public static void open(CompoundNBT data) {
        Minecraft mc = Minecraft.getInstance();
        if (data != null && mc.level != null
                && data.getBoolean(AntlineIndicatorOutputConfiguration.TARGET_INDICATOR_NBT)) {
            BlockPos pos = BlockPos.of(data.getLong(AntlineIndicatorOutputConfiguration.TARGET_POS_NBT));
            int mask = data.contains(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, 99)
                    ? data.getInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT)
                    : AntlineIndicatorOutputConfiguration.allMask();
            int toggleMask = data.contains(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT, 99)
                    ? data.getInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT) : 0;
            long subToggleMask = data.contains(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, 99)
                    ? data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT) : 0L;
            AntlineIndicatorOutputConfiguration.applyClientSync(mc.level,
                    AntlineIndicatorOutputConfiguration.singleSync(pos, mask, toggleMask, subToggleMask));
        }
        openEditor(data);
    }

    static void openEditor(CompoundNBT data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) mc.setScreen(new AntlineIndicatorOutputScreen(data));
    }

    @Override
    protected void init() {
        begin(PANEL_HEIGHT);
        int y = this.top + 41;

        addOptionWithRightClick(this.left + LEFT_COLUMN_X, y, "Allowed Outputs >", allOutputsAllowed(),
                this::toggleAllOutputs, this::openAllowedOutputs,
                "Left-click toggles all outputs. Right-click chooses specific output categories.");
        addNavigation(this.left + RIGHT_COLUMN_X, y, "Clipbrush Toggles >", this::openClipbrushToggles,
                "Choose individual Clipbrush features this Indicator controls live. Entrance and Exit geometry are never toggled.");

        addDoneCancel(this::saveAndClose, this::onClose);
    }

    private boolean allOutputsAllowed() {
        return AntlineIndicatorOutputConfiguration.sanitizeMask(
                this.data.getInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT))
                == AntlineIndicatorOutputConfiguration.allMask();
    }

    private void toggleAllOutputs() {
        int nextMask = allOutputsAllowed() ? 0 : AntlineIndicatorOutputConfiguration.allMask();
        this.data.putInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, nextMask);
        openEditor(this.data);
    }

    private void openAllowedOutputs() {
        preserveMainState();
        if (this.minecraft != null) this.minecraft.setScreen(new AntlineIndicatorAllowedOutputsScreen(this.data));
    }

    private void openClipbrushToggles() {
        preserveMainState();
        if (this.minecraft != null) this.minecraft.setScreen(new AntlineIndicatorClipbrushTogglesScreen(this.data));
    }

    private void preserveMainState() {
        if (!this.data.contains(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT, 99)) {
            this.data.putInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT, 0);
        } else {
            this.data.putInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(
                            this.data.getInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT)));
        }
        if (!this.data.contains(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, 99)) {
            this.data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, 0L);
        } else {
            this.data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(
                            this.data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT)));
        }
        if (!this.data.contains(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT, 99)) {
            this.data.putInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.allMask());
        } else {
            this.data.putInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT,
                    AntlineIndicatorOutputConfiguration.sanitizeMask(
                            this.data.getInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT)));
        }
    }

    private void saveAndClose() {
        preserveMainState();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(0, this.data));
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
        renderFrame(matrixStack, "Power");
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
