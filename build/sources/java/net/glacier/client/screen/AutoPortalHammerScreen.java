package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.AutoPortalHammerConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Glacier visual-language Hammer editor for Auto Portal channels and output end. */
public final class AutoPortalHammerScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private TextFieldWidget channelField;
    private String mode;

    private AutoPortalHammerScreen(CompoundNBT source) {
        super("Hammer - Auto Portal");
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.data.putBoolean(AutoPortalHammerConfiguration.TARGET_AUTOPORTAL_NBT, true);
        this.mode = AutoPortalHammerConfiguration.sanitizeMode(
                this.data.getString(AutoPortalHammerConfiguration.MODE_NBT));
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new AutoPortalHammerScreen(data));
    }

    @Override
    protected void init() {
        begin(214);
        // Keep the UUID/channel label on its own row. The old left+64 field origin
        // overlapped the wider "UUID / Channel" label at GUI scales/font widths.
        int y = this.top + 58;
        this.channelField = new TextFieldWidget(this.font, this.left + 12, y, PANEL_WIDTH - 24, FIELD_HEIGHT,
                StringTextComponent.EMPTY);
        // Physical Portal Gun channels are 32 hex chars; keep room for UUID form and named mapper channels.
        this.channelField.setMaxLength(64);
        this.channelField.setValue(this.data.getString(AutoPortalHammerConfiguration.CHANNEL_NBT));
        this.addButton(this.channelField);

        y += ROW_SPACING + 5;
        addMode(this.left + LEFT_COLUMN_X, y, "Primary", AutoPortalHammerConfiguration.MODE_PRIMARY,
                "Use the linked gun/channel's Primary portal end.");
        addMode(this.left + RIGHT_COLUMN_X, y, "Secondary", AutoPortalHammerConfiguration.MODE_SECONDARY,
                "Use the linked gun/channel's Secondary portal end.");
        y += ROW_SPACING;
        addMode(this.left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y, "Tertiary",
                AutoPortalHammerConfiguration.MODE_TERTIARY,
                "Use Glacier Tri-Shot Tertiary when available.");
        addDoneCancel(this::save, this::cancel);
    }

    private void addMode(int x, int y, String label, String value, String tooltip) {
        addOption(x, y, label, value.equals(this.mode), () -> {
            preserve();
            this.mode = value;
            this.data.putString(AutoPortalHammerConfiguration.MODE_NBT, value);
            if (this.minecraft != null) this.minecraft.setScreen(new AutoPortalHammerScreen(this.data));
        }, tooltip);
    }

    private void preserve() {
        if (this.channelField != null) {
            String raw = this.channelField.getValue() == null ? "" : this.channelField.getValue().trim();
            // Keep copied physical-gun UUID channels intact; named channels still use Glacier's normal sanitizer.
            if (raw.matches("(?i)[0-9a-f]{32}") || raw.matches("(?i)[0-9a-f-]{36}")) {
                this.data.putString(AutoPortalHammerConfiguration.CHANNEL_NBT, raw);
            } else {
                this.data.putString(AutoPortalHammerConfiguration.CHANNEL_NBT, AutoPortalHammerConfiguration.sanitizeChannel(raw));
            }
        }
        this.data.putString(AutoPortalHammerConfiguration.MODE_NBT,
                AutoPortalHammerConfiguration.sanitizeMode(this.mode));
    }

    private void save() {
        preserve();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(-1, this.data));
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    private void cancel() { if (this.minecraft != null) this.minecraft.setScreen(null); }

    @Override public void onClose() { cancel(); }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { cancel(); return true; }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { save(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        renderFrame(ms, "Portal Gun UUID / channel / end");
        this.font.draw(ms, "UUID / Channel", this.left + 12, this.top + 47, COLOR_LABEL);
        super.render(ms, mouseX, mouseY, partialTicks);
        renderTooltips(ms, mouseX, mouseY);
    }
}
