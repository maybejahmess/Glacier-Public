package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Clipbrush fizzle behavior, separate from collision and portal-ray filtering. */
public final class ClipbrushEffectsOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    public ClipbrushEffectsOptionsScreen(CompoundNBT d){super("Hammer - Clipbrush - Fizzle Options");data=d==null?new CompoundNBT():d.copy();}
    @Override protected void init(){
        begin(154);
        int y=top+41;
        addOption(left+LEFT_COLUMN_X,y,"Fizzle on Contact",data.getBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT),()->toggle(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT),"Fizzles cubes when they touch the Clipbrush.");
        addNavigation(left+RIGHT_COLUMN_X,y,"Fizzle Portals >",()->minecraft.setScreen(new ClipbrushFizzlePortalOptionsScreen(data)),"Choose which portal is reset when a player crosses.");
        addBackDone(this::back, data);
    }
    private void toggle(String key){data.putBoolean(key,!data.getBoolean(key));minecraft.setScreen(new ClipbrushEffectsOptionsScreen(data));}
    private void back(){if(minecraft!=null)minecraft.setScreen(new ClipbrushFunctionOptionsScreen(data));}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Fizzle options");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
