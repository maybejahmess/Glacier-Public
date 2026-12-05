package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.glacier.network.ClipbrushNetwork;
import net.glacier.network.IcePickNetwork;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Normal boundary page for the currently-selected virtual Clipbrush. */
public final class ClipbrushBoundaryOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;

    public ClipbrushBoundaryOptionsScreen(CompoundNBT source) {
        super("Hammer - Clipbrush - Boundary");
        this.data = source == null ? new CompoundNBT() : source.copy();
    }

    @Override
    protected void init() {
        begin(186);
        int selected = ClipbrushZoneConfiguration.boundaryEditIndex(data);
        int y = top + 41;
        boolean hasBoundary = ClipbrushZoneConfiguration.boundaryHasField(data, selected);

        addNavigation(left + LEFT_COLUMN_X, y, "Boundary >",
                this::beginSelection,
                hasBoundary
                        ? "Edit this Clipbrush boundary. Hold Shift for quarter-block placement."
                        : "Set this Clipbrush boundary. Hold Shift for quarter-block placement.");
        addOption(left + RIGHT_COLUMN_X, y, "Off",
                data.getBoolean(ClipbrushZoneConfiguration.OFF_NBT), this::toggleOff,
                "Off disabled: this boundary is active by default and redstone/antline power turns it off. Off enabled: this boundary starts disabled and redstone/antline power turns it on.");

        y += ROW_SPACING;
        addNavigation(left + LEFT_COLUMN_X, y, "Entrance >",
                () -> minecraft.setScreen(new ClipbrushPassageOptionsScreen(data, ClipbrushPassage.Type.ENTRANCE)),
                "Edit yellow one-way entrance regions. Outside -> inside only.");
        addNavigation(left + RIGHT_COLUMN_X, y, "Exit >",
                () -> minecraft.setScreen(new ClipbrushPassageOptionsScreen(data, ClipbrushPassage.Type.EXIT)),
                "Edit yellow one-way exit regions. Inside -> outside only.");

        y += ROW_SPACING;
        addOption(left + LEFT_COLUMN_X, y, "Inverted",
                data.getBoolean(ClipbrushZoneConfiguration.INVERTED_NBT), this::toggleInverted,
                "One-way containment for whichever Block filters are enabled. Entities may enter freely but cannot leave unless an Exit region allows it. Inverted is incompatible with Solid Volume.");
        addOption(left + RIGHT_COLUMN_X, y, "Solid Volume",
                ClipbrushZoneConfiguration.boundarySolid(data, selected), this::toggleSolid,
                "Off: boundary walls only. On: solid throughout this Clipbrush volume. Enabling this turns Inverted off.");

        addDoneBack(this::saveAndClose, this::back);
    }

    private void toggleOff() {
        data.putBoolean(ClipbrushZoneConfiguration.OFF_NBT,
                !data.getBoolean(ClipbrushZoneConfiguration.OFF_NBT));
        minecraft.setScreen(new ClipbrushBoundaryOptionsScreen(data));
    }

    private void toggleSolid() {
        int selected = ClipbrushZoneConfiguration.boundaryEditIndex(data);
        boolean next=!ClipbrushZoneConfiguration.boundarySolid(data, selected);
        ClipbrushZoneConfiguration.setBoundarySolid(data, selected,next);
        if(next)data.putBoolean(ClipbrushZoneConfiguration.INVERTED_NBT,false);
        minecraft.setScreen(new ClipbrushBoundaryOptionsScreen(data));
    }


    private void toggleInverted() {
        int selected=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        boolean next=!data.getBoolean(ClipbrushZoneConfiguration.INVERTED_NBT);
        data.putBoolean(ClipbrushZoneConfiguration.INVERTED_NBT,next);
        if(next){
            ClipbrushZoneConfiguration.setBoundarySolid(data,selected,false);
        }
        minecraft.setScreen(new ClipbrushBoundaryOptionsScreen(data));
    }

    private void saveAndClose() {
        int selected = ClipbrushZoneConfiguration.boundaryEditIndex(data);
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, selected);
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void beginSelection() {
        int selected = ClipbrushZoneConfiguration.boundaryEditIndex(data);
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data, selected);
        // Save the draft first so the server knows a newly-added brush slot exists before selection.
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.StartSelectionRequestPacket(
                BlockPos.of(data.getLong(ClipbrushZoneConfiguration.TARGET_POS_NBT)), selected));
        if (minecraft != null) minecraft.setScreen(null);
    }

    private void back() { ClipbrushZoneScreen.openEditor(data); }

    @Override public void onClose() { back(); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            back(); return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(@Nonnull MatrixStack ms, int mx, int my, float partialTicks) {
        renderFrame(ms, "Boundary");
        super.render(ms, mx, my, partialTicks);
        renderTooltips(ms, mx, my);
    }
}
