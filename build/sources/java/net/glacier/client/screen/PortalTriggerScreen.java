package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.trigger.PortalTriggerConfiguration;
import net.glacier.network.IcePickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Normal complete Trigger editor. */
public final class PortalTriggerScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private int detectionMode;

    private PortalTriggerScreen(CompoundNBT source) {
        super("Hammer - Trigger"); this.data=source==null?new CompoundNBT():source.copy();
        String mode=this.data.getString(PortalTriggerConfiguration.TYPE_NBT);
        this.detectionMode="portal".equalsIgnoreCase(mode)?2:"mob".equalsIgnoreCase(mode)?1:0;
    }

    public static void open(CompoundNBT data){
        CompoundNBT d=data==null?new CompoundNBT():data.copy();
        if(PortalTriggerConfiguration.boundaryCount(d)>1){PortalTriggerBrushSelectionScreen.open(d);return;}
        PortalTriggerConfiguration.loadBoundaryModeIntoRoot(d,0);openEditor(d);
    }
    static void openEditor(CompoundNBT data){Minecraft.getInstance().setScreen(new PortalTriggerScreen(data));}

    @Override protected void init(){
        begin(142);int y=top+42;
        addNavigation(left+LEFT_COLUMN_X,y,"Boundary >",this::openBoundary,"Configure this Trigger boundary.");
        addNavigation(left+RIGHT_COLUMN_X,y,detectLabel(),this::cycleDetection,"PLAYERS detects players. MOBS detects mobs. PORTALS detects PortalEntity endpoints.");
        if(PortalTriggerConfiguration.boundaryCount(data)==1){
            this.addButton(new FlatButton(left+PANEL_WIDTH-29,top+24,17,FIELD_HEIGHT,new StringTextComponent("+"),COLOR_ACCENT,b->addSecond()));
            this.tooltips.add(new TooltipArea(left+PANEL_WIDTH-29,top+24,17,FIELD_HEIGHT,"Add another Trigger brush to this block."));
            addDoneCancel(this::saveSingle,this::onClose);
        }else addDoneBack(this::commitAndReturn,this::commitAndReturn);
    }
    private String detectLabel(){return detectionMode==2?"PORTALS":detectionMode==1?"MOBS":"PLAYERS";}
    private void cycleDetection(){detectionMode=(detectionMode+1)%3;writeState();minecraft.setScreen(new PortalTriggerScreen(data));}
    private void writeState(){data.putString(PortalTriggerConfiguration.TYPE_NBT,detectionMode==2?"portal":detectionMode==1?"mob":"player");}
    private void commitCurrent(){writeState();PortalTriggerConfiguration.storeRootModeIntoBoundary(data,PortalTriggerConfiguration.boundaryEditIndex(data));}
    private void openBoundary(){commitCurrent();minecraft.setScreen(new PortalTriggerBoundaryScreen(data));}
    private void addSecond(){commitCurrent();PortalTriggerConfiguration.setBoundaryCount(data,2);PortalTriggerBrushSelectionScreen.open(data);}
    private void commitAndReturn(){commitCurrent();PortalTriggerBrushSelectionScreen.open(data);}
    private void saveSingle(){commitCurrent();IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"),data));if(minecraft!=null)minecraft.setScreen(null);}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){if(PortalTriggerConfiguration.boundaryCount(data)>1)commitAndReturn();else saveSingle();return true;}if(key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public void onClose(){if(PortalTriggerConfiguration.boundaryCount(data)>1){commitAndReturn();return;}if(minecraft!=null)minecraft.setScreen(null);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float partialTicks){renderFrame(ms,"Trigger options");super.render(ms,mx,my,partialTicks);renderTooltips(ms,mx,my);}
}
