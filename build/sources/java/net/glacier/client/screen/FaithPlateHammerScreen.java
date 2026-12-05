package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.FaithPlateHammerConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Glacier-style multi-target Faith Plate editor. */
public final class FaithPlateHammerScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private boolean closing;

    private FaithPlateHammerScreen(CompoundNBT source) {
        super("Hammer - Faith Plate - Targets");
        this.data = source == null ? new CompoundNBT() : source;
        this.data.putBoolean(FaithPlateHammerConfiguration.TARGET_FAITH_PLATE_NBT, true);
        FaithPlateHammerConfiguration.ensureSlots(this.data,
                Math.max(1, FaithPlateHammerConfiguration.targets(this.data).size()));
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new FaithPlateHammerScreen(data == null ? new CompoundNBT() : data.copy()));
    }

    @Override
    protected void init() {
        begin(132);
        ListNBT targets = FaithPlateHammerConfiguration.targets(this.data);
        int count = targets.size();
        int y = this.top + 43;
        int buttonW = 20;
        int gap = 2;
        int total = (count + 2) * buttonW + (count + 1) * gap;
        int x = this.left + (PANEL_WIDTH - total) / 2;

        FlatButton minus = new FlatButton(x, y, buttonW, FIELD_HEIGHT,
                new StringTextComponent("-"), 0xFFFFFFFF, b -> changeCount(-1));
        minus.active = count > 1;
        this.addButton(minus);
        x += buttonW + gap;

        for (int i = 0; i < count; i++) {
            final int slot = i;
            boolean configured = targets.getCompound(i).getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT);
            FlatButton target = new FlatButton(x, y, buttonW, FIELD_HEIGHT,
                    new StringTextComponent(Integer.toString(i + 1)),
                    configured ? COLOR_LABEL : COLOR_ACCENT,
                    b -> openTarget(slot));
            this.addButton(target);
            x += buttonW + gap;
        }

        FlatButton plus = new FlatButton(x, y, buttonW, FIELD_HEIGHT,
                new StringTextComponent("+"), 0xFFFFFFFF, b -> changeCount(1));
        plus.active = count < FaithPlateHammerConfiguration.MAX_TARGETS;
        this.addButton(plus);

        this.tooltips.add(new TooltipArea(this.left + 12, this.top + 41, PANEL_WIDTH - 24, FIELD_HEIGHT,
                "Faith Plate targets are numbered left-to-right. Cyan numbers are reserved but not placed yet. Click a number to choose who uses it and set/replace its target position. New targets default to all entity filters enabled."));
        addBack(this::saveAndClose);
    }

    private void changeCount(int delta) {
        int current = FaithPlateHammerConfiguration.targets(this.data).size();
        int next = Math.max(1, Math.min(FaithPlateHammerConfiguration.MAX_TARGETS, current + delta));
        if (next == current) return;
        FaithPlateHammerConfiguration.ensureSlots(this.data, next);
        preserve();
        if (this.minecraft != null) this.minecraft.setScreen(new FaithPlateHammerScreen(this.data));
    }

    private void openTarget(int slot) {
        if (this.minecraft != null) this.minecraft.setScreen(new FaithPlateTargetOptionsScreen(this.data, slot));
    }

    private void preserve() {
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(-1, this.data));
    }

    private void saveAndClose() {
        preserve();
        this.closing = true;
        if (this.minecraft != null) this.minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        if (!this.closing) preserve();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            saveAndClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            saveAndClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        renderFrame(ms, "Target Positions");
        super.render(ms, mouseX, mouseY, partialTicks);
        renderTooltips(ms, mouseX, mouseY);
    }

    /** Per-target filter editor using the same Glacier GUI language as the rest of Hammer. */
    static final class FaithPlateTargetOptionsScreen extends ClipbrushGuiBase {
        private final CompoundNBT root;
        private final int slot;
        private boolean launchingNativeEditor;

        FaithPlateTargetOptionsScreen(CompoundNBT root, int slot) {
            super("Hammer - Faith Plate Target " + (slot + 1));
            this.root = root;
            this.slot = FaithPlateHammerConfiguration.clampSlot(slot);
            FaithPlateHammerConfiguration.ensureSlots(this.root,
                    Math.max(this.slot + 1, FaithPlateHammerConfiguration.targets(this.root).size()));
        }

        private CompoundNBT entry() {
            return FaithPlateHammerConfiguration.targets(this.root).getCompound(this.slot);
        }

        @Override
        protected void init() {
            begin(186);
            int y = this.top + 42;
            int mask = FaithPlateHammerConfiguration.mask(entry());
            addFilter(this.left + LEFT_COLUMN_X, y, "Players", FaithPlateHammerConfiguration.PLAYERS, mask,
                    "Players use this destination.");
            addFilter(this.left + RIGHT_COLUMN_X, y, "Cubes", FaithPlateHammerConfiguration.CUBES, mask,
                    "PortalMod/Glacier cubes use this destination.");
            y += ROW_SPACING;
            addFilter(this.left + LEFT_COLUMN_X, y, "Mobs", FaithPlateHammerConfiguration.MOBS, mask,
                    "Minecraft mobs use this destination.");
            addFilter(this.left + RIGHT_COLUMN_X, y, "Other Living", FaithPlateHammerConfiguration.OTHER_LIVING, mask,
                    "Other living entities use this destination.");
            y += ROW_SPACING + 8;
            addNavigation(this.left + (PANEL_WIDTH - COLUMN_WIDTH) / 2, y,
                    entry().getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT) ? "Replace Target" : "Set Target",
                    this::startTargetSelection,
                    "Opens PortalMod's normal Faith Plate target selector. After Select Target, right-click the destination with either the Hammer or the default Wrench.");
            addBack(this::back);
        }

        private void addFilter(int x, int y, String label, int bit, int mask, String tooltip) {
            addOption(x, y, label, (mask & bit) != 0, () -> toggle(bit), tooltip);
        }

        private void toggle(int bit) {
            CompoundNBT entry = entry();
            int mask = FaithPlateHammerConfiguration.mask(entry);
            mask ^= bit;
            // Never leave a configured slot matching nothing; cycling the final bit restores All.
            if ((mask & FaithPlateHammerConfiguration.ALL) == 0) mask = FaithPlateHammerConfiguration.ALL;
            entry.putInt(FaithPlateHammerConfiguration.MASK_NBT, mask);
            replaceEntry(entry);
            preserve();
            if (this.minecraft != null) this.minecraft.setScreen(new FaithPlateTargetOptionsScreen(this.root, this.slot));
        }

        private void replaceEntry(CompoundNBT entry) {
            ListNBT list = FaithPlateHammerConfiguration.targets(this.root);
            list.set(this.slot, entry);
            this.root.put(FaithPlateHammerConfiguration.TARGETS_NBT, list);
        }

        private void preserve() {
            IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(-1, this.root));
        }

        private void startTargetSelection() {
            // Persist the complete slot/filter list first; SimpleChannel preserves packet order.
            preserve();
            BlockPos pos = BlockPos.of(this.root.getLong(FaithPlateHammerConfiguration.TARGET_POS_NBT));
            IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.StartFaithPlateTargetSelectionPacket(pos, this.slot));
            this.launchingNativeEditor = true;
            if (this.minecraft != null) this.minecraft.setScreen(null);
        }

        private void back() {
            preserve();
            if (this.minecraft != null) this.minecraft.setScreen(new FaithPlateHammerScreen(this.root));
        }

        @Override
        public void onClose() {
            if (!this.launchingNativeEditor) back();
        }

        @Override
        public void render(@Nonnull MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
            renderFrame(ms, "Who uses target " + (this.slot + 1));
            super.render(ms, mouseX, mouseY, partialTicks);
            renderTooltips(ms, mouseX, mouseY);
        }
    }
}
