package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

public final class ClipbrushCubeOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    public ClipbrushCubeOptionsScreen(CompoundNBT d){super("Hammer - Clipbrush - Cube Options");data=d==null?new CompoundNBT():d.copy();}
    @Override protected void init(){begin(154);int y=top+41;
        addOption(left+LEFT_COLUMN_X,y,"Block Cubes",data.getBoolean("BlockCubes"),this::toggleBlock,"Stops cubes at the boundary.");
        addOption(left+RIGHT_COLUMN_X,y,"Fizzle on Contact",data.getBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT),this::toggleFizzle,"Fizzles cubes when they touch the Clipbrush.");
        addBackDone(this::back, data);
    }
    private void toggleBlock(){data.putBoolean("BlockCubes",!data.getBoolean("BlockCubes"));refresh();}
    private void toggleFizzle(){data.putBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT,!data.getBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT));refresh();}
    private void refresh(){minecraft.setScreen(new ClipbrushCubeOptionsScreen(data));}
    private void back(){if(minecraft!=null)minecraft.setScreen(new ClipbrushBlockingOptionsScreen(data));}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Cube options");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
