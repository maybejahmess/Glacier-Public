package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.compat.GravityModCompat;
import net.glacier.network.IcePickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Normal complete Clipbrush editor. */
public final class ClipbrushZoneScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private ClipbrushZoneScreen(CompoundNBT d){super("Hammer - Clipbrush Zone");data=d==null?new CompoundNBT():d.copy();}

    /** Entry from Hammer: one brush looks exactly normal; two or more use the numbered selector first. */
    public static void open(CompoundNBT d){
        CompoundNBT data=d==null?new CompoundNBT():d.copy();
        if(ClipbrushZoneConfiguration.boundaryCount(data)>1){ClipbrushBrushSelectionScreen.open(data);return;}
        ClipbrushZoneConfiguration.loadBoundaryProfileIntoRoot(data,0);
        openEditor(data);
    }

    /** Opens the normal options page for the BoundaryEditIndex already stored in data. */
    static void openEditor(CompoundNBT d){Minecraft.getInstance().setScreen(new ClipbrushZoneScreen(d));}

    @Override protected void init(){
        boolean gravityMod = GravityModCompat.isLoaded();
        begin(gravityMod ? 198 : 176);int y=top+41;
        addNavigation(left+LEFT_COLUMN_X,y,"Boundary >",()->minecraft.setScreen(new ClipbrushBoundaryOptionsScreen(data)),"Set this Clipbrush size and collision shape.");
        addNavigation(left+RIGHT_COLUMN_X,y,"Blocking >",()->minecraft.setScreen(new ClipbrushBlockingOptionsScreen(data)),"Choose what this Clipbrush blocks.");
        y+=ROW_SPACING;
        addNavigation(left+LEFT_COLUMN_X,y,"Portal Options >",()->minecraft.setScreen(new ClipbrushPortalOptionsScreen(data)),"Choose which portal shots and placements this Clipbrush blocks.");
        addNavigation(left+RIGHT_COLUMN_X,y,"Function >",()->minecraft.setScreen(new ClipbrushFunctionOptionsScreen(data)),"Set this Clipbrush fizzle and kill-on-contact behavior.");
        y+=ROW_SPACING;
        addNavigation(left+LEFT_COLUMN_X,y,"Lighting >",()->minecraft.setScreen(new ClipbrushLightingOptionsScreen(data)),"Configure visual Darkness or virtual light for this Clipbrush volume.");
        addNavigation(left+RIGHT_COLUMN_X,y,"Force >",()->minecraft.setScreen(new ClipbrushForceOptionsScreen(data)),"Configure a directional wind/force volume.");
        if (gravityMod) {
            y += ROW_SPACING;
            addNavigation(left+LEFT_COLUMN_X,y,"Gravity >",()->minecraft.setScreen(new ClipbrushGravityOptionsScreen(data)),"Override Gravity Mod direction and/or exact gravity strength while inside this Clipbrush.");
        }

        if(ClipbrushZoneConfiguration.boundaryCount(data)==1){
            // Small unobtrusive add control: the single-brush options layout otherwise stays unchanged.
            this.addButton(new FlatButton(left+PANEL_WIDTH-29,top+24,17,FIELD_HEIGHT,new StringTextComponent("+"),COLOR_ACCENT,b->addSecondBrush()));
            this.tooltips.add(new TooltipArea(left+PANEL_WIDTH-29,top+24,17,FIELD_HEIGHT,"Add another Clipbrush to this controller."));
            addDoneCancel(this::saveSingle,this::onClose);
        }else{
            addDoneBack(this::commitAndReturn,this::commitAndReturn);
        }
    }

    private void addSecondBrush(){
        int current=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,current);
        ClipbrushZoneConfiguration.setBoundaryCount(data,2);
        ClipbrushBrushSelectionScreen.open(data);
    }

    private void commitCurrent(){
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,ClipbrushZoneConfiguration.boundaryEditIndex(data));
    }
    private void commitAndReturn(){commitCurrent();ClipbrushBrushSelectionScreen.open(data);}
    private void saveSingle(){commitCurrent();IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"),data));if(minecraft!=null)minecraft.setScreen(null);}
    @Override public void onClose(){if(ClipbrushZoneConfiguration.boundaryCount(data)>1){commitAndReturn();return;}if(minecraft!=null)minecraft.setScreen(null);}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){if(ClipbrushZoneConfiguration.boundaryCount(data)>1)commitAndReturn();else saveSingle();return true;}if(k==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Clipbrush options");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
