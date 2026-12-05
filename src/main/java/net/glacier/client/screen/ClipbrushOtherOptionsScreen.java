package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/** Scrollable long-tail entity filters, separate from Main blocking. */
public final class ClipbrushOtherOptionsScreen extends ClipbrushGuiBase {
    private static final int VISIBLE_ROWS = 4;
    private static final int THUMB_HEIGHT = 14;
    private static final Entry[] ENTRIES = {
            new Entry("Projectiles", ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT, "Arrows and other projectiles."),
            new Entry("Boats", ClipbrushZoneConfiguration.BLOCK_BOATS_NBT, "Boats."),
            new Entry("Minecarts", ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT, "Minecarts."),
            new Entry("Armor Stands", ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT, "Armor stands."),
            new Entry("TNT", ClipbrushZoneConfiguration.BLOCK_TNT_NBT, "Primed TNT."),
            new Entry("XP Orbs", ClipbrushZoneConfiguration.BLOCK_XP_NBT, "Experience orbs."),
            new Entry("Item Frames", ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT, "Item frames."),
            new Entry("Falling Blocks", ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT, "Falling sand, gravel, anvils, and similar blocks."),
            new Entry("Misc", ClipbrushZoneConfiguration.BLOCK_MISC_NBT, "Anything not listed above.")
    };

    private final CompoundNBT data;
    private int scrollRow;
    private boolean draggingScroll;
    private double dragOffset;
    private final List<FlatButton> entryButtons = new ArrayList<>();

    public ClipbrushOtherOptionsScreen(CompoundNBT d){this(d,0);}
    private ClipbrushOtherOptionsScreen(CompoundNBT d,int scroll){
        super("Hammer - Clipbrush - Other");
        data=d==null?new CompoundNBT():d.copy();
        scrollRow=clampScroll(scroll);
    }
    private static int totalRows(){return (ENTRIES.length+1)/2;}
    private static int maxScroll(){return Math.max(0,totalRows()-VISIBLE_ROWS);}
    private static int clampScroll(int value){return Math.max(0,Math.min(maxScroll(),value));}

    @Override protected void init(){
        begin(176);
        entryButtons.clear();
        for(int row=0;row<VISIBLE_ROWS;row++){
            int y=top+41+row*ROW_SPACING;
            addSlot(left+LEFT_COLUMN_X,y,row*2);
            addSlot(left+RIGHT_COLUMN_X,y,row*2+1);
        }
        refreshVisibleEntries();
        addBackDone(this::back, data);
    }

    private void addSlot(int x,int y,int slot){
        FlatButton button=new FlatButton(x,y,COLUMN_WIDTH,FIELD_HEIGHT,new StringTextComponent(""),COLOR_LABEL,b->toggleSlot(slot));
        this.addButton(button);
        this.entryButtons.add(button);
    }

    private int entryIndexForSlot(int slot){return scrollRow*2+slot;}

    private void toggleSlot(int slot){
        int index=entryIndexForSlot(slot);
        if(index<0||index>=ENTRIES.length)return;
        Entry e=ENTRIES[index];
        data.putBoolean(e.key,!data.getBoolean(e.key));
        refreshVisibleEntries();
    }

    private void refreshVisibleEntries(){
        tooltips.clear();
        for(int slot=0;slot<entryButtons.size();slot++){
            FlatButton button=entryButtons.get(slot);
            int index=entryIndexForSlot(slot);
            if(index>=ENTRIES.length){button.visible=false;button.active=false;continue;}
            Entry e=ENTRIES[index];
            boolean on=data.getBoolean(e.key);
            button.visible=true;button.active=true;
            button.setMessage(new StringTextComponent((on?"[\u2714] ":"[\u2718] ")+e.label));
            button.setTextColor(on?COLOR_ON:COLOR_OFF);
            tooltips.add(new TooltipArea(button.x,button.y,COLUMN_WIDTH,FIELD_HEIGHT,e.tip));
        }
    }

    private void setScroll(int next){
        int clamped=clampScroll(next);
        if(clamped==scrollRow)return;
        scrollRow=clamped;
        refreshVisibleEntries();
    }

    private int trackTop(){return top+41;}
    private int trackBottom(){return top+41+VISIBLE_ROWS*ROW_SPACING-4;}
    private int scrollBarX(){return left+PANEL_WIDTH-7;}
    private int thumbTop(){
        int max=maxScroll();
        if(max<=0)return trackTop();
        int travel=trackBottom()-trackTop()-THUMB_HEIGHT;
        return trackTop()+(int)Math.round(travel*((double)scrollRow/max));
    }

    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0&&maxScroll()>0){
            int x=scrollBarX();
            int y0=trackTop(),y1=trackBottom(),ty=thumbTop();
            if(mx>=x-5&&mx<=x+7&&my>=y0&&my<=y1){
                if(my>=ty&&my<=ty+THUMB_HEIGHT){
                    draggingScroll=true;
                    dragOffset=my-ty;
                }else{
                    draggingScroll=true;
                    dragOffset=THUMB_HEIGHT/2.0D;
                    updateScrollFromMouse(my);
                }
                return true;
            }
        }
        return super.mouseClicked(mx,my,button);
    }

    @Override public boolean mouseDragged(double mx,double my,int button,double dragX,double dragY){
        if(button==0&&draggingScroll&&maxScroll()>0){
            updateScrollFromMouse(my);
            return true;
        }
        return super.mouseDragged(mx,my,button,dragX,dragY);
    }

    @Override public boolean mouseReleased(double mx,double my,int button){
        if(button==0&&draggingScroll){draggingScroll=false;return true;}
        return super.mouseReleased(mx,my,button);
    }

    private void updateScrollFromMouse(double my){
        int y0=trackTop();
        int travel=trackBottom()-y0-THUMB_HEIGHT;
        if(travel<=0){setScroll(0);return;}
        double thumbY=Math.max(y0,Math.min(y0+travel,my-dragOffset));
        double ratio=(thumbY-y0)/travel;
        setScroll((int)Math.round(ratio*maxScroll()));
    }

    private void back(){if(minecraft!=null)minecraft.setScreen(new ClipbrushBlockingOptionsScreen(data));}
    @Override public boolean mouseScrolled(double mx,double my,double delta){if(delta==0)return false;int old=scrollRow;setScroll(scrollRow+(delta<0?1:-1));return scrollRow!=old;}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int k,int s,int m){if(k==GLFW.GLFW_KEY_ESCAPE||k==GLFW.GLFW_KEY_ENTER||k==GLFW.GLFW_KEY_KP_ENTER){back();return true;}return super.keyPressed(k,s,m);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Other blocking");drawScrollBar(ms);super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}
    private void drawScrollBar(MatrixStack ms){if(maxScroll()<=0)return;int x=scrollBarX(),y0=trackTop(),y1=trackBottom(),ty=thumbTop();fill(ms,x,y0,x+2,y1,0x506FCFE6);fill(ms,x-2,ty,x+4,ty+THUMB_HEIGHT,COLOR_BORDER);}
    private static final class Entry{final String label,key,tip;Entry(String l,String k,String t){label=l;key=k;tip=t;}}
}
