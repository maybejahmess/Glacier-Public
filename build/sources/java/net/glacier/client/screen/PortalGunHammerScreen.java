package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Hammer UI for a physical Portal Gun's channel and independently enabled portal shots. */
public final class PortalGunHammerScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private final boolean triShot;
    private int fireMask;
    private TextFieldWidget uuidField;
    private String lastLiveUuid = "";

    private PortalGunHammerScreen(CompoundNBT source) {
        super("Hammer - Portal Gun");
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.data.putBoolean(PortalGunHammerConfiguration.TARGET_PORTAL_GUN_NBT, true);
        this.triShot = this.data.getBoolean(PortalGunHammerConfiguration.TRI_SHOT_NBT);
        this.fireMask = PortalGunHammerConfiguration.sanitizeMask(
                this.data.getInt(PortalGunHammerConfiguration.FIRE_MASK_NBT), this.triShot);
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new PortalGunHammerScreen(data));
    }

    @Override
    protected void init() {
        begin(this.triShot ? 202 : 180);

        this.uuidField = new TextFieldWidget(this.font, this.left + 12, this.top + 51,
                PANEL_WIDTH - 24, FIELD_HEIGHT, StringTextComponent.EMPTY);
        this.uuidField.setMaxLength(36);
        this.uuidField.setValue(this.data.getString(PortalGunHammerConfiguration.CHANNEL_NBT));
        this.addButton(this.uuidField);
        this.lastLiveUuid = normalizeUuidForCompare(this.uuidField.getValue());

        int y = this.top + 78;

        addShotOption(this.left + LEFT_COLUMN_X, y, "Primary", PortalGunHammerConfiguration.PRIMARY,
                "Allow the Primary portal shot.");
        addShotOption(this.left + RIGHT_COLUMN_X, y, "Secondary", PortalGunHammerConfiguration.SECONDARY,
                "Allow the Secondary portal shot.");

        if (this.triShot) {
            y += ROW_SPACING;
            addShotOption(this.left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                    "Tertiary", PortalGunHammerConfiguration.TERTIARY,
                    "Allow the Tri-Shot Tertiary portal shot.");
        }

        y += ROW_SPACING;
        int allMask = PortalGunHammerConfiguration.allMask(this.triShot);
        addOption(this.left + LEFT_COLUMN_X, y, this.triShot ? "All" : "Both", this.fireMask == allMask,
                () -> setMask(allMask), "Unlock every portal shot on this gun.");
        addOption(this.left + RIGHT_COLUMN_X, y, "None", this.fireMask == 0,
                () -> setMask(0), this.triShot
                        ? "Lock Primary, Secondary, and Tertiary."
                        : "Lock both Primary and Secondary.");

        addDoneCancel(this::save, this::cancel);
    }

    private void addShotOption(int x, int y, String label, int bit, String tooltip) {
        addOption(x, y, label, (this.fireMask & bit) != 0, () -> toggle(bit), tooltip);
    }

    private void toggle(int bit) {
        this.fireMask ^= bit;
        reopen();
    }

    private void setMask(int mask) {
        this.fireMask = PortalGunHammerConfiguration.sanitizeMask(mask, this.triShot);
        reopen();
    }

    private void preserve() {
        this.fireMask = PortalGunHammerConfiguration.sanitizeMask(this.fireMask, this.triShot);
        this.data.putInt(PortalGunHammerConfiguration.FIRE_MASK_NBT, this.fireMask);
        this.data.putBoolean(PortalGunHammerConfiguration.TRI_SHOT_NBT, this.triShot);
        if (this.uuidField != null) {
            this.data.putString(PortalGunHammerConfiguration.CHANNEL_NBT, this.uuidField.getValue().trim());
        }
    }

    private void reopen() {
        preserve();
        if (this.minecraft != null) this.minecraft.setScreen(new PortalGunHammerScreen(this.data));
    }

    private void liveSyncUuidIfValid() {
        if (this.uuidField == null) return;
        String raw = this.uuidField.getValue() == null ? "" : this.uuidField.getValue().trim();
        if (!PortalGunHammerConfiguration.parsePhysicalUuid(raw).isPresent()) return;
        String normalized = normalizeUuidForCompare(raw);
        if (normalized.equals(this.lastLiveUuid)) return;
        this.lastLiveUuid = normalized;
        preserve();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(-1, this.data.copy()));
    }

    private static String normalizeUuidForCompare(String value) {
        return PortalGunHammerConfiguration.parsePhysicalUuid(value)
                .map(uuid -> uuid.toString().toLowerCase(java.util.Locale.ROOT))
                .orElse("");
    }

    private void save() {
        preserve();
        this.data.remove(PortalGunHammerConfiguration.COPY_CHANNEL_NBT);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(-1, this.data));
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    private void cancel() {
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        cancel();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            cancel();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
        liveSyncUuidIfValid();
        return handled;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean handled = super.charTyped(codePoint, modifiers);
        liveSyncUuidIfValid();
        return handled;
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, this.triShot ? "Portal Gun UUID / three-shot lock" : "Portal Gun UUID / shot lock");
        this.font.draw(matrixStack, "Portal Gun UUID", this.left + 12, this.top + 40, COLOR_LABEL);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
