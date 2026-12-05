package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Fine-grained live filters for the Clipbrush categories that contain multiple independent functions. */
public final class AntlineIndicatorClipbrushFilteredTogglesScreen extends ClipbrushGuiBase {
    enum Group {
        COLLISION("Collision Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION, new Option[]{
                new Option("Players", AntlineIndicatorOutputConfiguration.COLLISION_PLAYERS, "Antline power controls player collision only."),
                new Option("Mobs", AntlineIndicatorOutputConfiguration.COLLISION_MOBS, "Antline power controls mob collision only."),
                new Option("Items", AntlineIndicatorOutputConfiguration.COLLISION_ITEMS, "Antline power controls dropped-item collision only."),
                new Option("Lasers", AntlineIndicatorOutputConfiguration.COLLISION_LASERS, "Antline power controls laser blocking only."),
                new Option("Cubes", AntlineIndicatorOutputConfiguration.COLLISION_CUBES, "Antline power controls cube collision only."),
                new Option("Turrets", AntlineIndicatorOutputConfiguration.COLLISION_TURRETS, "Antline power controls turret collision only."),
                new Option("Bullets", AntlineIndicatorOutputConfiguration.COLLISION_BULLETS, "Antline power controls turret-bullet blocking only."),
                new Option("Projectiles", AntlineIndicatorOutputConfiguration.COLLISION_PROJECTILES, "Antline power controls projectile collision only."),
                new Option("Boats", AntlineIndicatorOutputConfiguration.COLLISION_BOATS, "Antline power controls boat collision only."),
                new Option("Minecarts", AntlineIndicatorOutputConfiguration.COLLISION_MINECARTS, "Antline power controls minecart collision only."),
                new Option("Armor Stands", AntlineIndicatorOutputConfiguration.COLLISION_ARMOR_STANDS, "Antline power controls armor-stand collision only."),
                new Option("TNT", AntlineIndicatorOutputConfiguration.COLLISION_TNT, "Antline power controls primed-TNT collision only."),
                new Option("XP Orbs", AntlineIndicatorOutputConfiguration.COLLISION_XP, "Antline power controls experience-orb collision only."),
                new Option("Item Frames", AntlineIndicatorOutputConfiguration.COLLISION_ITEM_FRAMES, "Antline power controls item-frame collision only."),
                new Option("Falling Blocks", AntlineIndicatorOutputConfiguration.COLLISION_FALLING_BLOCKS, "Antline power controls falling-block collision only."),
                new Option("Other", AntlineIndicatorOutputConfiguration.COLLISION_OTHER, "Antline power controls the boundary's miscellaneous collision filter only.")
        }),
        FORCE("Force Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE, new Option[]{
                new Option("Players", AntlineIndicatorOutputConfiguration.FORCE_PLAYERS, "Controls Force on players."),
                new Option("Cubes", AntlineIndicatorOutputConfiguration.FORCE_CUBES, "Controls Force on cubes."),
                new Option("Mobs", AntlineIndicatorOutputConfiguration.FORCE_MOBS, "Controls Force on mobs."),
                new Option("Test Elements", AntlineIndicatorOutputConfiguration.FORCE_TEST_ELEMENTS, "Controls Force on test-element entities."),
                new Option("Items", AntlineIndicatorOutputConfiguration.FORCE_ITEMS, "Controls Force on dropped items."),
                new Option("Projectiles", AntlineIndicatorOutputConfiguration.FORCE_PROJECTILES, "Controls Force on projectiles."),
                new Option("Vehicles", AntlineIndicatorOutputConfiguration.FORCE_VEHICLES, "Controls Force on boats and minecarts."),
                new Option("Other", AntlineIndicatorOutputConfiguration.FORCE_OTHER, "Controls Force on uncategorized entities.")
        }),
        FIZZLE("Fizzle Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.FIZZLE, new Option[]{
                new Option("Cubes", AntlineIndicatorOutputConfiguration.FIZZLE_CUBES, "Controls Fizzle on Contact for cubes. Portal resets are controlled separately.")
        }),
        RESET_PORTALS("Reset Portal Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.RESET_PORTALS, new Option[]{
                new Option("Primary", AntlineIndicatorOutputConfiguration.RESET_PRIMARY, "Controls resetting the Primary portal."),
                new Option("Secondary", AntlineIndicatorOutputConfiguration.RESET_SECONDARY, "Controls resetting the Secondary portal."),
                new Option("Tertiary", AntlineIndicatorOutputConfiguration.RESET_TERTIARY, "Controls resetting the Tertiary portal.")
        }),
        KILL("Kill Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL, new Option[]{
                new Option("Players", AntlineIndicatorOutputConfiguration.KILL_PLAYERS, "Controls Kill Players."),
                new Option("Cubes", AntlineIndicatorOutputConfiguration.KILL_CUBES, "Controls Kill Cubes."),
                new Option("Mobs", AntlineIndicatorOutputConfiguration.KILL_MOBS, "Controls Kill Mobs."),
                new Option("Test Elements", AntlineIndicatorOutputConfiguration.KILL_TEST_ELEMENTS, "Controls Kill Test Elements."),
                new Option("Items", AntlineIndicatorOutputConfiguration.KILL_ITEMS, "Controls Kill Items."),
                new Option("Projectiles", AntlineIndicatorOutputConfiguration.KILL_PROJECTILES, "Controls Kill Projectiles."),
                new Option("Vehicles", AntlineIndicatorOutputConfiguration.KILL_VEHICLES, "Controls Kill Vehicles."),
                new Option("Other", AntlineIndicatorOutputConfiguration.KILL_OTHER, "Controls Kill Other.")
        }),
        PORTAL_BLOCKING("Portal Blocking Toggles", AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING, new Option[]{
                new Option("Shot: Primary", AntlineIndicatorOutputConfiguration.PORTAL_SHOT_PRIMARY, "Controls blocking Primary portal shots."),
                new Option("Shot: Secondary", AntlineIndicatorOutputConfiguration.PORTAL_SHOT_SECONDARY, "Controls blocking Secondary portal shots."),
                new Option("Shot: Tertiary", AntlineIndicatorOutputConfiguration.PORTAL_SHOT_TERTIARY, "Controls blocking Tertiary portal shots."),
                new Option("Place: Primary", AntlineIndicatorOutputConfiguration.PORTAL_PLACE_PRIMARY, "Controls blocking Primary portal placement."),
                new Option("Place: Secondary", AntlineIndicatorOutputConfiguration.PORTAL_PLACE_SECONDARY, "Controls blocking Secondary portal placement."),
                new Option("Place: Tertiary", AntlineIndicatorOutputConfiguration.PORTAL_PLACE_TERTIARY, "Controls blocking Tertiary portal placement.")
        });

        final String title;
        final AntlineIndicatorOutputConfiguration.ClipbrushToggle parent;
        final Option[] options;
        Group(String title, AntlineIndicatorOutputConfiguration.ClipbrushToggle parent, Option[] options) {
            this.title = title;
            this.parent = parent;
            this.options = options;
        }
    }

    private static final class Option {
        final String label;
        final long bit;
        final String tooltip;
        Option(String label, long bit, String tooltip) { this.label = label; this.bit = bit; this.tooltip = tooltip; }
    }

    private final CompoundNBT data;
    private final Group group;
    private int parentMask;
    private long subMask;

    AntlineIndicatorClipbrushFilteredTogglesScreen(CompoundNBT source, Group group) {
        super("Hammer - Indicator - " + group.title);
        this.data = source == null ? new CompoundNBT() : source.copy();
        this.group = group;
        this.parentMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(
                this.data.getInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT));
        this.subMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(
                this.data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT));
        // Parent-only v261-v267 data represented the whole category. Snapshot normally expands this already,
        // but keep the screen safe for copied/older GUI payloads too.
        long groupMask = AntlineIndicatorOutputConfiguration.groupMask(group.parent);
        if ((parentMask & group.parent.bit) != 0 && (subMask & groupMask) == 0L) subMask |= groupMask;
        preserve();
    }

    @Override
    protected void init() {
        int rows = (group.options.length + 1) / 2;
        begin(Math.max(154, 91 + rows * ROW_SPACING));
        for (int i = 0; i < group.options.length; i++) {
            Option option = group.options[i];
            int column = i % 2;
            int row = i / 2;
            int x = left + (column == 0 ? LEFT_COLUMN_X : RIGHT_COLUMN_X);
            int y = top + 41 + row * ROW_SPACING;
            addOption(x, y, option.label, (subMask & option.bit) != 0L,
                    () -> toggle(option.bit), option.tooltip);
        }
        addDoneBack(this::saveAndClose, this::back);
    }

    private void toggle(long bit) {
        subMask ^= bit;
        preserve();
        if (minecraft != null) minecraft.setScreen(new AntlineIndicatorClipbrushFilteredTogglesScreen(data, group));
    }

    private void preserve() {
        subMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushSubToggleMask(subMask);
        long groupMask = AntlineIndicatorOutputConfiguration.groupMask(group.parent);
        if ((subMask & groupMask) != 0L) parentMask |= group.parent.bit;
        else parentMask &= ~group.parent.bit;
        parentMask = AntlineIndicatorOutputConfiguration.sanitizeClipbrushToggleMask(parentMask);
        data.putInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT, parentMask);
        data.putLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT, subMask);
    }

    private void saveAndClose() {
        preserve();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(0, data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() {
        preserve();
        if (minecraft != null) minecraft.setScreen(new AntlineIndicatorClipbrushTogglesScreen(data));
    }

    @Override public void onClose() { back(); }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { back(); return true; }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { saveAndClose(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        renderFrame(matrixStack, group.title);
        super.render(matrixStack, mouseX, mouseY, partialTicks);
        renderTooltips(matrixStack, mouseX, mouseY);
    }
}
