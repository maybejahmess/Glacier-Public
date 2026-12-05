package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.FizzlerPortalResetConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Hammer editor shared by base, dyed, special, and Combination Fizzlers. */
public final class FizzlerPortalResetScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private int mask;

    private FizzlerPortalResetScreen(CompoundNBT d) {
        super("Hammer - Fizzler - Fizzle Portals");
        data = d == null ? new CompoundNBT() : d.copy();
        mask = data.contains(FizzlerPortalResetConfiguration.RESET_MASK_NBT, 3)
                ? ClipbrushZoneConfiguration.sanitizeMask(data.getInt(FizzlerPortalResetConfiguration.RESET_MASK_NBT))
                : ClipbrushZoneConfiguration.ALL_PORTALS_MASK;
        preserve();
    }

    public static void open(CompoundNBT data) {
        Minecraft.getInstance().setScreen(new FizzlerPortalResetScreen(data));
    }

    @Override protected void init() {
        begin(176); int y = top + 41;
        addOption(left+LEFT_COLUMN_X,y,"Primary",(mask&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0,
                ()->toggle(ClipbrushZoneConfiguration.PRIMARY_MASK),
                "Resets the Primary portal when crossed.");
        addOption(left+RIGHT_COLUMN_X,y,"Secondary",(mask&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0,
                ()->toggle(ClipbrushZoneConfiguration.SECONDARY_MASK),
                "Resets the Secondary portal when crossed.");
        addOption(left+LEFT_COLUMN_X,y+ROW_SPACING,"Tertiary",(mask&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0,
                ()->toggle(ClipbrushZoneConfiguration.TERTIARY_MASK),
                "Resets the Tertiary portal when crossed.");
        addDoneCancel(this::save,this::onClose);
    }

    private void toggle(int bit) {
        mask ^= bit;
        preserve();
        minecraft.setScreen(new FizzlerPortalResetScreen(data));
    }
    private void preserve() { data.putInt(FizzlerPortalResetConfiguration.RESET_MASK_NBT, ClipbrushZoneConfiguration.sanitizeMask(mask)); }
    private void save() {
        preserve();
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"), data));
        if (minecraft != null) minecraft.setScreen(null);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(null);}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){save();return true;}if(k==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Fizzle portals");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
