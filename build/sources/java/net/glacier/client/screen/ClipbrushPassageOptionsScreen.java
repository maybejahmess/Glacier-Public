package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.network.ClipbrushNetwork;
import net.glacier.network.IcePickNetwork;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Numbered editor for multiple one-way Entrance or Exit patches on one boundary. */
public final class ClipbrushPassageOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private final ClipbrushPassage.Type type;
    public ClipbrushPassageOptionsScreen(CompoundNBT source,ClipbrushPassage.Type type){
        super("Hammer - Clipbrush - "+(type==ClipbrushPassage.Type.EXIT?"Exits":"Entrances"));
        this.data=source==null?new CompoundNBT():source.copy();
        this.type=type==null?ClipbrushPassage.Type.ENTRANCE:type;
    }

    @Override protected void init(){
        begin(132);
        int boundary=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        int actual=ClipbrushZoneConfiguration.passageCount(data,boundary,type);
        int count=ClipbrushZoneConfiguration.passageSlotCount(data,boundary,type);
        int y=top+43,buttonW=20,gap=2,total=(count+2)*buttonW+(count+1)*gap,x=left+(PANEL_WIDTH-total)/2;
        FlatButton minus=new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent("-"),0xFFFFFFFF,b->removeLast(count,actual));
        minus.active=count>0;addButton(minus);x+=buttonW+gap;
        for(int i=0;i<count;i++){
            final int index=i;
            FlatButton slot=new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent(Integer.toString(i+1)),
                    index<actual?COLOR_LABEL:COLOR_ACCENT,b->beginSelection(index));
            // Reserved slots may be created in bulk. PortalMod's selector still writes targets in
            // list order, so only the next unplaced slot can be positioned; later reservations stay visible.
            slot.active=index<=actual;
            addButton(slot);
            x+=buttonW+gap;
        }
        FlatButton plus=new FlatButton(x,y,buttonW,FIELD_HEIGHT,new StringTextComponent("+"),0xFFFFFFFF,b->addBlankSlot(count));
        plus.active=count<ClipbrushZoneConfiguration.MAX_PASSAGES_PER_TYPE;
        addButton(plus);
        tooltips.add(new TooltipArea(left+12,top+41,PANEL_WIDTH-24,FIELD_HEIGHT,
                "Click + repeatedly to reserve multiple numbered regions before placing any of them. Existing regions may be redrawn at any time; reserved new regions are placed in number order. Hold Shift and scroll with the Hammer for Full, Half, Quarter, or Pixel snapping."));
        addBack(this::back);
    }

    private void preserve(){
        ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,ClipbrushZoneConfiguration.boundaryEditIndex(data));
        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"),data));
    }

    private void addBlankSlot(int count){
        if(count>=ClipbrushZoneConfiguration.MAX_PASSAGES_PER_TYPE)return;
        int boundary=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        ClipbrushZoneConfiguration.setPassageSlotCount(data,boundary,type,count+1);
        preserve();
        if(minecraft!=null)minecraft.setScreen(new ClipbrushPassageOptionsScreen(data,type));
    }

    private void beginSelection(int index){
        int boundary=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        int actual=ClipbrushZoneConfiguration.passageCount(data,boundary,type);
        if(index<0||index>actual)return;
        preserve();
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.StartPassageSelectionRequestPacket(
                BlockPos.of(data.getLong(ClipbrushZoneConfiguration.TARGET_POS_NBT)),boundary,type,index));
        if(minecraft!=null)minecraft.setScreen(null);
    }

    private void removeLast(int count,int actual){
        if(count<=0)return;
        int boundary=ClipbrushZoneConfiguration.boundaryEditIndex(data);
        if(count>actual){
            ClipbrushZoneConfiguration.setPassageSlotCount(data,boundary,type,count-1);
            preserve();
            if(minecraft!=null)minecraft.setScreen(new ClipbrushPassageOptionsScreen(data,type));
            return;
        }
        if(!ClipbrushZoneConfiguration.removeLastPassage(data,boundary,type))return;
        ClipbrushZoneConfiguration.setPassageSlotCount(data,boundary,type,Math.max(0,actual-1));
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.RemoveLastPassagePacket(
                BlockPos.of(data.getLong(ClipbrushZoneConfiguration.TARGET_POS_NBT)),boundary,type));
        preserve();
        if(minecraft!=null)minecraft.setScreen(new ClipbrushPassageOptionsScreen(data,type));
    }

    private void back(){if(minecraft!=null)minecraft.setScreen(new ClipbrushBoundaryOptionsScreen(data));}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_ESCAPE){back();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,type==ClipbrushPassage.Type.EXIT?"Exit Regions":"Entrance Regions");super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
}
