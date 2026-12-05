package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Primary/Secondary/Tertiary are independent portal-slot bits. */
public final class ClipbrushPortalEndOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data; private final boolean shots; private int mask;
    public ClipbrushPortalEndOptionsScreen(CompoundNBT d,boolean shots){super(shots?"Hammer - Portal Shots":"Hammer - Portal Placement");data=d==null?new CompoundNBT():d.copy();this.shots=shots;mask=ClipbrushZoneConfiguration.readPortalMask(data,shots);preserve();}
    @Override protected void init(){begin(176);int y=top+41;
        addOption(left+LEFT_COLUMN_X,y,"Primary",(mask&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.PRIMARY_MASK),shots?"Blocks Primary portal shots.":"Blocks Primary portal placement.");
        addOption(left+RIGHT_COLUMN_X,y,"Secondary",(mask&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.SECONDARY_MASK),shots?"Blocks Secondary portal shots.":"Blocks Secondary portal placement.");
        addOption(left+LEFT_COLUMN_X,y+ROW_SPACING,"Tertiary",(mask&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0,()->toggle(ClipbrushZoneConfiguration.TERTIARY_MASK),shots?"Blocks Tertiary portal shots.":"Blocks Tertiary portal placement.");
        addBackDone(this::back, data);
    }
    private void toggle(int bit){mask^=bit;preserve();minecraft.setScreen(new ClipbrushPortalEndOptionsScreen(data,shots));}
    private void preserve(){ClipbrushZoneConfiguration.writePortalMask(data,shots,mask);}
    private void back(){preserve();if(minecraft!=null)minecraft.setScreen(new ClipbrushPortalOptionsScreen(data));}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,shots?"Portal shot blocking":"Portal placement blocking");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
