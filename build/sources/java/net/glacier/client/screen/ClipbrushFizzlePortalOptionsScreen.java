package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Primary/Secondary/Tertiary portal reset selection for Clipbrush contact. */
public final class ClipbrushFizzlePortalOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private int mask;

    public ClipbrushFizzlePortalOptionsScreen(CompoundNBT d) {
        super("Hammer - Clipbrush - Fizzle Portals");
        data=d==null?new CompoundNBT():d.copy();
        mask=ClipbrushZoneConfiguration.readResetPortalMask(data);
        preserve();
    }

    @Override protected void init(){
        begin(176); int y=top+41;
        addOption(left+LEFT_COLUMN_X,y,"Primary",(mask&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.PRIMARY_MASK),"Resets the Primary portal when crossed.");
        addOption(left+RIGHT_COLUMN_X,y,"Secondary",(mask&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.SECONDARY_MASK),"Resets the Secondary portal when crossed.");
        addOption(left+LEFT_COLUMN_X,y+ROW_SPACING,"Tertiary",(mask&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.TERTIARY_MASK),"Resets the Tertiary portal when crossed.");
        addBackDone(this::back, data);
    }
    private void toggle(int bit){mask^=bit;preserve();minecraft.setScreen(new ClipbrushFizzlePortalOptionsScreen(data));}
    private void preserve(){ClipbrushZoneConfiguration.writeResetPortalMask(data,mask);}
    private void back(){preserve();minecraft.setScreen(new ClipbrushEffectsOptionsScreen(data));}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Fizzle portals");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
