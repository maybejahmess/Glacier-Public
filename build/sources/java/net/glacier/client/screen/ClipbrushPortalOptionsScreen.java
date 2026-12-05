package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Portal options mirror Ice Pick Cube Options: white navigation plus independent end filters. */
public final class ClipbrushPortalOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    public ClipbrushPortalOptionsScreen(CompoundNBT d){super("Hammer - Clipbrush - Portal Options");data=d==null?new CompoundNBT():d.copy();}
    @Override protected void init(){begin(176);int r0=top+41;
        addNavigation(left+LEFT_COLUMN_X,r0,"Portal Shots >",()->minecraft.setScreen(new ClipbrushPortalEndOptionsScreen(data,true)),"Choose which portal shots are blocked by the Clipbrush boundary itself.");
        addNavigation(left+RIGHT_COLUMN_X,r0,"Placement >",()->minecraft.setScreen(new ClipbrushPortalEndOptionsScreen(data,false)),"Choose which portals cannot be placed in the Clipbrush.");
        r0+=ROW_SPACING;
        addNavigation(left+LEFT_COLUMN_X,r0,"Gun Shot Locking >",()->minecraft.setScreen(new ClipbrushPortalGunLockOptionsScreen(data)),"Lock or unlock Portal Gun shots when a player enters or remains inside this zone.");
        addBackDone(this::back, data);
    }
    private void back(){ClipbrushZoneScreen.openEditor(data);}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Portal options");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
