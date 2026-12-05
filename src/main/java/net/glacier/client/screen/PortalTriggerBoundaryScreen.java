package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.trigger.PortalTriggerConfiguration;
import net.glacier.common.sorted.trigger.TriggerQuarterSelectionClient;
import net.glacier.network.IcePickNetwork;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Normal boundary page for the currently-selected virtual Trigger. */
public final class PortalTriggerBoundaryScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    PortalTriggerBoundaryScreen(CompoundNBT source) {
        super("Hammer - Trigger - Boundary");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override protected void init() {
        begin(132);
        int selected = PortalTriggerConfiguration.boundaryEditIndex(data);
        int y = top + 42;
        boolean has = PortalTriggerConfiguration.boundaryHasField(data, selected);
        addNavigation(left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y, has ? "Edit Boundary >" : "Set Boundary >",
                this::beginSelection,
                "Set this Trigger boundary. Hold Shift for quarter-block placement.");
        addDoneBack(this::saveAndClose, this::back);
    }


    private void saveAndClose() {
        int selected = PortalTriggerConfiguration.boundaryEditIndex(data);
        PortalTriggerConfiguration.storeRootModeIntoBoundary(data, selected);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void beginSelection() {
        int selected = PortalTriggerConfiguration.boundaryEditIndex(data);
        PortalTriggerConfiguration.storeRootModeIntoBoundary(data, selected);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        TriggerQuarterSelectionClient.setPendingBoundaryIndex(selected);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.StartPortalTriggerSelectionPacket(
                BlockPos.of(data.getLong(PortalTriggerConfiguration.TARGET_POS_NBT)), selected));
        if (minecraft != null) minecraft.setScreen(null);
    }
    private void back() { PortalTriggerScreen.openEditor(data); }

    @Override public void onClose() { back(); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { back(); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public void render(@Nonnull MatrixStack ms, int mx, int my, float partialTicks) {
        renderFrame(ms, "Boundary"); super.render(ms, mx, my, partialTicks); renderTooltips(ms, mx, my);
    }
}
