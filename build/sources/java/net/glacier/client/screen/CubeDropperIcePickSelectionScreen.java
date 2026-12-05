package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/** Ice Pick front page for a Cube Dropper with multiple selected cube types. */
public final class CubeDropperIcePickSelectionScreen extends ClipbrushGuiBase {
    public static final String MULTI_EDITOR_NBT = "GlacierMultiDropperIcePickEditor";
    public static final String MULTI_PARENT_NBT = "GlacierMultiDropperIcePickParent";
    public static final String MULTI_ACTIVE_TYPE_NBT = "GlacierMultiDropperIcePickType";
    public static final String MULTI_ACTIVE_INDEX_NBT = "GlacierMultiDropperIcePickIndex";

    private static final int SLOT_SIZE = 36;
    private static final int SLOT_GAP = 7;
    private static final int SLOTS_Y = 58;

    private final CompoundNBT originalData;
    private final CompoundNBT data;
    private final List<String> selected;

    public CubeDropperIcePickSelectionScreen(CompoundNBT source) {
        super("Ice Pick - Cube Dropper");
        this.originalData = source == null ? new CompoundNBT() : source.copy();
        this.data = this.originalData.copy();
        this.selected = CubeDropperConfiguration.readSelectionList(this.data);
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new CubeDropperIcePickSelectionScreen(data));
    }

    @Override
    protected void init() {
        begin(154);
        if (this.data.getBoolean(TestElementDisableConfiguration.TARGET_TEST_ELEMENT_NBT)) {
            addOption(this.left + LEFT_COLUMN_X, this.top + 36, "Function Disabled",
                    this.data.getBoolean(TestElementDisableConfiguration.DISABLED_NBT),
                    this::toggleDropperFunctionalDisabled,
                    "Stops the Cube Dropper from functioning without forcing its disabled texture.");
            addOption(this.left + RIGHT_COLUMN_X, this.top + 36, "Visual Disabled",
                    this.data.getBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT),
                    this::toggleDropperVisuallyDisabled,
                    "Uses the Cube Dropper's gray disabled texture without stopping its function.");
        }
        int y = this.top + this.panelHeight - 28;
        int gap = 8;
        int total = ACTION_WIDTH * 2 + gap;
        int x = this.left + (PANEL_WIDTH - total) / 2;
        this.addButton(new FlatButton(x, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Done"), 0xFFFFFFFF, b -> done()));
        this.addButton(new FlatButton(x + ACTION_WIDTH + gap, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Cancel"), 0xFFFFFFFF, b -> cancel()));
    }

    private int firstSlotX() {
        int count = Math.max(1, this.selected.size());
        int width = count * SLOT_SIZE + Math.max(0, count - 1) * SLOT_GAP;
        return this.left + (PANEL_WIDTH - width) / 2;
    }

    private int slotX(int index) {
        return firstSlotX() + index * (SLOT_SIZE + SLOT_GAP);
    }

    private int slotY() {
        return this.top + SLOTS_Y;
    }

    private int slotAt(double mouseX, double mouseY) {
        int y = slotY();
        for (int i = 0; i < this.selected.size(); i++) {
            int x = slotX(i);
            if (mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE) return i;
        }
        return -1;
    }

    private void openSlot(int index) {
        if (this.minecraft == null || index < 0 || index >= this.selected.size()) return;
        String entityId = this.selected.get(index);
        CompoundNBT profile = CubeDropperConfiguration.findIcePickOption(this.data, index, entityId);
        if (profile == null && this.minecraft.level != null) {
            profile = CubeDropperConfiguration.createIcePickSnapshot(this.minecraft.level, entityId, index);
        }
        if (profile == null) return;

        CompoundNBT editor = profile.copy();
        editor.putString(CubeDropperConfiguration.ICE_PICK_ENTITY_ID_NBT, entityId);
        editor.putInt(CubeDropperConfiguration.SELECTION_SLOT_NBT, index);
        editor.putBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT, true);
        editor.putLong(CubeDropperConfiguration.TARGET_POS_NBT,
                this.data.getLong(CubeDropperConfiguration.TARGET_POS_NBT));
        editor.putBoolean(MULTI_EDITOR_NBT, true);
        editor.putString(MULTI_ACTIVE_TYPE_NBT, entityId);
        editor.putInt(MULTI_ACTIVE_INDEX_NBT, index);
        editor.put(MULTI_PARENT_NBT, this.data.copy());
        IcePickScreen.open(editor);
    }

    /** Merges one edited normal Ice Pick screen back into the multi-cube client draft. */
    public static void returnFromEditor(CompoundNBT editorData) {
        if (editorData == null || !editorData.getBoolean(MULTI_EDITOR_NBT)
                || !editorData.contains(MULTI_PARENT_NBT, 10)) {
            return;
        }
        CompoundNBT parent = editorData.getCompound(MULTI_PARENT_NBT).copy();
        String entityId = editorData.getString(MULTI_ACTIVE_TYPE_NBT).trim();
        int selectionIndex = editorData.getInt(MULTI_ACTIVE_INDEX_NBT);
        if (!entityId.isEmpty()) {
            List<CompoundNBT> profiles = CubeDropperConfiguration.readIcePickOptions(parent);
            CompoundNBT edited = editorData.copy();
            edited.putString(CubeDropperConfiguration.ICE_PICK_ENTITY_ID_NBT, entityId);
            edited.putInt(CubeDropperConfiguration.SELECTION_SLOT_NBT, selectionIndex);
            edited.remove(MULTI_EDITOR_NBT);
            edited.remove(MULTI_PARENT_NBT);
            edited.remove(MULTI_ACTIVE_TYPE_NBT);
            edited.remove(MULTI_ACTIVE_INDEX_NBT);
            edited.remove(CubeDropperConfiguration.TARGET_DROPPER_NBT);
            edited.remove(CubeDropperConfiguration.TARGET_POS_NBT);

            boolean replaced = false;
            for (int i = 0; i < profiles.size(); i++) {
                CompoundNBT profile = profiles.get(i);
                if (entityId.equals(profile.getString(CubeDropperConfiguration.ICE_PICK_ENTITY_ID_NBT))
                        && profile.contains(CubeDropperConfiguration.SELECTION_SLOT_NBT)
                        && profile.getInt(CubeDropperConfiguration.SELECTION_SLOT_NBT) == selectionIndex) {
                    profiles.set(i, edited);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) profiles.add(edited);
            CubeDropperConfiguration.writeIcePickOptions(parent, profiles);
        }
        parent.putBoolean(CubeDropperConfiguration.MULTI_ICE_PICK_NBT, true);
        open(parent);
    }

    private void toggleDropperFunctionalDisabled() {
        this.data.putBoolean(TestElementDisableConfiguration.DISABLED_NBT,
                !this.data.getBoolean(TestElementDisableConfiguration.DISABLED_NBT));
        if (this.minecraft != null) this.minecraft.setScreen(new CubeDropperIcePickSelectionScreen(this.data));
    }

    private void toggleDropperVisuallyDisabled() {
        this.data.putBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT,
                !this.data.getBoolean(TestElementDisableConfiguration.VISUALLY_DISABLED_NBT));
        if (this.minecraft != null) this.minecraft.setScreen(new CubeDropperIcePickSelectionScreen(this.data));
    }

    private void done() {
        this.data.putBoolean(CubeDropperConfiguration.MULTI_ICE_PICK_NBT, true);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveIcePickPacket(
                this.data.getInt("EntityId"), this.data));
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
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            done();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            cancel();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int slot = slotAt(mouseX, mouseY);
            if (slot >= 0) {
                openSlot(slot);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, "Cube Selection");
        renderSlots(matrixStack, mouseX, mouseY);
        super.render(matrixStack, mouseX, mouseY, partialTicks);

        int hovered = slotAt(mouseX, mouseY);
        if (hovered >= 0 && hovered < this.selected.size()) {
            ItemStack icon = CubeDropperSelectionScreen.iconForEntityId(this.selected.get(hovered));
            List<net.minecraft.util.text.ITextComponent> tooltip = new ArrayList<>();
            tooltip.add(icon.isEmpty() ? new StringTextComponent(this.selected.get(hovered)) : icon.getHoverName());
            tooltip.add(new StringTextComponent("Drop order #" + (hovered + 1)));
            tooltip.add(new StringTextComponent("Click to edit this cube's Ice Pick options."));
            this.renderComponentTooltip(matrixStack, tooltip, mouseX, mouseY);
        }
    }

    private void renderSlots(MatrixStack matrixStack, int mouseX, int mouseY) {
        int y = slotY();
        for (int i = 0; i < this.selected.size(); i++) {
            int x = slotX(i);
            boolean hovered = mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE;
            fill(matrixStack, x, y, x + SLOT_SIZE, y + SLOT_SIZE, hovered ? 0xFFC9F7FF : COLOR_BUTTON_BORDER);
            fill(matrixStack, x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1,
                    hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);

            ItemStack icon = CubeDropperSelectionScreen.iconForEntityId(this.selected.get(i));
            if (!icon.isEmpty()) {
                this.minecraft.getItemRenderer().renderAndDecorateItem(icon, x + (SLOT_SIZE - 16) / 2, y + 10);
            }
            renderNumberOverlay(matrixStack, Integer.toString(i + 1), x + 3, y + 3);
        }
    }

    private void renderNumberOverlay(MatrixStack matrixStack, String number, int x, int y) {
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, 400.0D);
        fill(matrixStack, x - 1, y - 1, x + this.font.width(number) + 1, y + 9, 0xB0000000);
        this.font.draw(matrixStack, number, x, y, COLOR_ACCENT);
        matrixStack.popPose();
    }
}
