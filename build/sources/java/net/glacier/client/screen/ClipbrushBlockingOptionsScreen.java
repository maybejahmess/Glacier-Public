package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Main blocking page with testing elements grouped into their own sub-page. */
public final class ClipbrushBlockingOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    public ClipbrushBlockingOptionsScreen(CompoundNBT d){super("Hammer - Clipbrush - Blocking");data=d==null?new CompoundNBT():d.copy();}
    @Override protected void init(){
        begin(176);
        int r0=top+41,r1=r0+ROW_SPACING,r2=r1+ROW_SPACING;
        addOption(left+LEFT_COLUMN_X,r0,"Block Players",data.getBoolean("BlockPlayers"),()->toggle("BlockPlayers"),"Stops players at the boundary.");
        addOption(left+RIGHT_COLUMN_X,r0,"Block Mobs",data.getBoolean("BlockMobs"),()->toggle("BlockMobs"),"Stops animals and monsters at the boundary.");
        addOption(left+LEFT_COLUMN_X,r1,"Block Items",data.getBoolean(ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT),()->toggle(ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT),"Stops dropped items at the boundary.");
        addNavigation(left+RIGHT_COLUMN_X,r1,"Block Elements >",()->minecraft.setScreen(new ClipbrushBlockElementsOptionsScreen(data)),"Laser, cube, turret, and bullet blocking.");
        addOptionWithRightClick(left+LEFT_COLUMN_X,r2,"Block Other >",allOther(),this::toggleAllOther,
                ()->minecraft.setScreen(new ClipbrushOtherOptionsScreen(data)),
                "Left-click toggles all. Right-click picks specific types.");
        addBackDone(this::back, data);
    }

    private static final String[] OTHER_KEYS={
            ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT,
            ClipbrushZoneConfiguration.BLOCK_BOATS_NBT,ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT,
            ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT,ClipbrushZoneConfiguration.BLOCK_TNT_NBT,
            ClipbrushZoneConfiguration.BLOCK_XP_NBT,ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT,
            ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT,ClipbrushZoneConfiguration.BLOCK_MISC_NBT};
    private boolean allOther(){for(String k:OTHER_KEYS)if(!data.getBoolean(k))return false;return true;}
    private void toggleAllOther(){boolean next=!allOther();for(String k:OTHER_KEYS)data.putBoolean(k,next);refresh();}
    private void toggle(String k){
        boolean next=!data.getBoolean(k);
        data.putBoolean(k,next);
        refresh();
    }
    private void refresh(){minecraft.setScreen(new ClipbrushBlockingOptionsScreen(data));}
    private void back(){ClipbrushZoneScreen.openEditor(data);}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Main blocking");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
