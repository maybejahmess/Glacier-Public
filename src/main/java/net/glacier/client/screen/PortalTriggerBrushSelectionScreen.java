package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.trigger.PortalTriggerConfiguration;
import net.glacier.network.IcePickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Numbered selector for up to six complete Trigger brushes owned by one Trigger block. */
public final class PortalTriggerBrushSelectionScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private PortalTriggerBrushSelectionScreen(CompoundNBT source){super("Hammer - Triggers");this.data=source==null?new CompoundNBT():source.copy();}
    public static void open(CompoundNBT data){Minecraft.getInstance().setScreen(new PortalTriggerBrushSelectionScreen(data));}

    @Override protected void init(){
        begin(132);int count=PortalTriggerConfiguration.boundaryCount(data),y=top+43,buttonW=24,gap=4;
        int total=(count+2)*buttonW+(count+1)*gap,x=left+(PANEL_WIDTH-total)/2;
        FlatButton minus=new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent("-"),0xFFFFFFFF,b->changeCount(-1));minus.active=count>1;addButton(minus);x+=buttonW+gap;
        for(int i=0;i<count;i++){final int index=i;addButton(new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent(Integer.toString(i+1)),COLOR_LABEL,b->edit(index)));x+=buttonW+gap;}
        FlatButton plus=new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent("+"),0xFFFFFFFF,b->changeCount(1));plus.active=count<PortalTriggerConfiguration.MAX_BOUNDARIES;addButton(plus);
        addDoneCancel(this::save,this::cancel);
    }
    private void edit(int index){PortalTriggerConfiguration.loadBoundaryModeIntoRoot(data,index);PortalTriggerScreen.openEditor(data);}
    private void changeCount(int delta){int old=PortalTriggerConfiguration.boundaryCount(data),next=Math.max(1,Math.min(PortalTriggerConfiguration.MAX_BOUNDARIES,old+delta));if(next==old)return;PortalTriggerConfiguration.setBoundaryCount(data,next);if(next==1){PortalTriggerConfiguration.loadBoundaryModeIntoRoot(data,0);PortalTriggerScreen.openEditor(data);return;}minecraft.setScreen(new PortalTriggerBrushSelectionScreen(data));}
    private void save(){IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"),data));if(minecraft!=null)minecraft.setScreen(null);}
    private void cancel(){if(minecraft!=null)minecraft.setScreen(null);}
    @Override public void onClose(){cancel();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE){cancel();return true;}if(k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){save();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Trigger Selection");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
