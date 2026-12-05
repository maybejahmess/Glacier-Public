package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.nbt.CompoundNBT;
import net.glacier.network.IcePickNetwork;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/** Shared visual language for Clipbrush-only screens; mirrors Ice Pick Cube Options geometry. */
abstract class ClipbrushGuiBase extends Screen {
    static final int PANEL_WIDTH = 240;
    static final int FIELD_HEIGHT = 18;
    static final int COLUMN_WIDTH = 104;
    static final int LEFT_COLUMN_X = 12;
    static final int RIGHT_COLUMN_X = 124;
    static final int ROW_SPACING = 22;
    static final int ACTION_WIDTH = 88;

    static final int COLOR_BORDER = 0xFF8FEAFF;
    static final int COLOR_BACKGROUND = 0xF20C1A20;
    static final int COLOR_TITLE_BAR = 0xFF16333D;
    static final int COLOR_ACCENT = 0xFF8FEAFF;
    static final int COLOR_DIVIDER = 0x708FEAFF;
    static final int COLOR_LABEL = 0xFFD8F7FF;
    static final int COLOR_BUTTON_BORDER = 0xFF6FCFE6;
    static final int COLOR_BUTTON = 0xFF071216;
    static final int COLOR_BUTTON_HOVER = 0xFF183842;
    static final int COLOR_ON = 0xFF55FF55;
    static final int COLOR_OFF = 0xFFFF5555;

    final List<TooltipArea> tooltips = new ArrayList<>();
    final List<RightClickArea> rightClickAreas = new ArrayList<>();
    int left, top, panelHeight;

    ClipbrushGuiBase(String title) { super(new StringTextComponent(title)); }

    void begin(int height) {
        this.panelHeight = height;
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = (this.height - height) / 2;
        this.tooltips.clear();
        this.rightClickAreas.clear();
    }

    void addOption(int x, int y, String label, boolean on, Runnable action, String tooltip) {
        String symbol = on ? "[\u2714] " : "[\u2718] ";
        this.addButton(new FlatButton(x, y, COLUMN_WIDTH, FIELD_HEIGHT,
                new StringTextComponent(symbol + label), on ? COLOR_ON : COLOR_OFF,
                b -> action.run()));
        if (tooltip != null && !tooltip.isEmpty()) this.tooltips.add(new TooltipArea(x,y,COLUMN_WIDTH,FIELD_HEIGHT,tooltip));
    }


    void addOptionWithRightClick(int x,int y,String label,boolean on,Runnable leftAction,Runnable rightAction,String tooltip) {
        addOption(x,y,label,on,leftAction,tooltip);
        if (rightAction != null) this.rightClickAreas.add(new RightClickArea(x,y,COLUMN_WIDTH,FIELD_HEIGHT,rightAction));
    }

    @Override public boolean mouseClicked(double mouseX,double mouseY,int button) {
        if (button == 1) {
            for (RightClickArea area : rightClickAreas) {
                if (area.contains(mouseX,mouseY)) { area.action.run(); return true; }
            }
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
    void addNavigation(int x, int y, String label, Runnable action, String tooltip) {
        this.addButton(new FlatButton(x,y,COLUMN_WIDTH,FIELD_HEIGHT,new StringTextComponent(label),COLOR_LABEL,b->action.run()));
        if (tooltip != null && !tooltip.isEmpty()) this.tooltips.add(new TooltipArea(x,y,COLUMN_WIDTH,FIELD_HEIGHT,tooltip));
    }

    void addBack(Runnable action) {
        int y = this.top + this.panelHeight - 28;
        this.addButton(new FlatButton(this.left + (PANEL_WIDTH-ACTION_WIDTH)/2,y,ACTION_WIDTH,FIELD_HEIGHT,
                new StringTextComponent("Back"),0xFFFFFFFF,b->action.run()));
    }

    /** Submenu navigation: keep Back and Done close together instead of at opposite panel edges. */
    void addBackDone(Runnable back, CompoundNBT data) {
        int y = this.top + this.panelHeight - 28;
        int gap = 8;
        int total = ACTION_WIDTH * 2 + gap;
        int x = this.left + (PANEL_WIDTH - total) / 2;
        this.addButton(new FlatButton(x, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Done"), 0xFFFFFFFF, b -> saveAndClose(data)));
        this.addButton(new FlatButton(x + ACTION_WIDTH + gap, y, ACTION_WIDTH, FIELD_HEIGHT,
                new StringTextComponent("Back"), 0xFFFFFFFF, b -> back.run()));
    }

    private void saveAndClose(CompoundNBT data) {
        if (data == null) return;

        // Multi-Clipbrush editors keep the selected brush in the legacy/root GUI fields while its persistent state lives in BoundarySlots[index].Profile.
        if (data.getBoolean(ClipbrushZoneConfiguration.TARGET_CLIPBRUSH_NBT)) {
            ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(
                    data, ClipbrushZoneConfiguration.boundaryEditIndex(data));
        }

        IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SaveHammerPacket(
                data.getInt("EntityId"), data));
        if (Minecraft.getInstance() != null) Minecraft.getInstance().setScreen(null);
    }

    void addDoneCancel(Runnable done, Runnable cancel) {
        int y = this.top + this.panelHeight - 28;
        this.addButton(new FlatButton(this.left + 24,y,ACTION_WIDTH,FIELD_HEIGHT,new StringTextComponent("Done"),0xFFFFFFFF,b->done.run()));
        this.addButton(new FlatButton(this.left + PANEL_WIDTH - 24 - ACTION_WIDTH,y,ACTION_WIDTH,FIELD_HEIGHT,new StringTextComponent("Cancel"),0xFFFFFFFF,b->cancel.run()));
    }

    void addDoneBack(Runnable done, Runnable back) {
        int y = this.top + this.panelHeight - 28;
        this.addButton(new FlatButton(this.left + 24,y,ACTION_WIDTH,FIELD_HEIGHT,new StringTextComponent("Done"),0xFFFFFFFF,b->done.run()));
        this.addButton(new FlatButton(this.left + PANEL_WIDTH - 24 - ACTION_WIDTH,y,ACTION_WIDTH,FIELD_HEIGHT,new StringTextComponent("Back"),0xFFFFFFFF,b->back.run()));
    }

    void renderFrame(@Nonnull MatrixStack ms, String section) {
        this.renderBackground(ms);
        int r=left+PANEL_WIDTH,b=top+panelHeight;
        fill(ms,left+3,top+3,r+3,b+3,0x60000000);
        fill(ms,left,top,r,b,COLOR_BORDER);
        fill(ms,left+1,top+1,r-1,b-1,COLOR_BACKGROUND);
        fill(ms,left+1,top+1,r-1,top+20,COLOR_TITLE_BAR);
        fill(ms,left+1,top+20,r-1,top+21,COLOR_DIVIDER);
        drawCenteredString(ms,font,getTitle().getString(),left+PANEL_WIDTH/2,top+7,0xFFFFFFFF);
        drawSectionHeader(ms,section,27);
    }

    void renderTooltips(@Nonnull MatrixStack ms,int mx,int my) {
        for(TooltipArea a:tooltips) if(a.contains(mx,my)) {
            List<ITextComponent> lines=new ArrayList<>();
            for(String q:a.lines) lines.add(new StringTextComponent(q));
            this.renderComponentTooltip(ms,lines,mx,my); break;
        }
    }

    void drawSectionHeader(MatrixStack ms,String text,int y) {
        this.font.draw(ms,text,left+12,top+y,COLOR_ACCENT);
        int rl=left+12+font.width(text)+5, rr=left+PANEL_WIDTH-12;
        if(rr>rl) fill(ms,rl,top+y+3,rr,top+y+4,COLOR_DIVIDER);
    }

    @Override public boolean isPauseScreen(){return false;}

    static final class RightClickArea {
        final int x,y,w,h; final Runnable action;
        RightClickArea(int x,int y,int w,int h,Runnable a){this.x=x;this.y=y;this.w=w;this.h=h;this.action=a;}
        boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }

    static final class TooltipArea {
        final int x,y,w,h; final String[] lines;
        TooltipArea(int x,int y,int w,int h,String...lines){this.x=x;this.y=y;this.w=w;this.h=h;this.lines=lines;}
        boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }

    static class FlatButton extends Button {
        private int textColor;
        FlatButton(int x,int y,int w,int h,ITextComponent text,int textColor,IPressable press){super(x,y,w,h,text,press);this.textColor=textColor;}
        void setTextColor(int textColor){this.textColor=textColor;}
        @Override public void renderButton(@Nonnull MatrixStack ms,int mx,int my,float pt){
            int border=isHovered()?0xFFC9F7FF:COLOR_BUTTON_BORDER;
            int bg=isHovered()?COLOR_BUTTON_HOVER:COLOR_BUTTON;
            fill(ms,x,y,x+width,y+height,border); fill(ms,x+1,y+1,x+width-1,y+height-1,bg);
            Minecraft mc=Minecraft.getInstance();
            int textWidth=mc.font.width(getMessage());
            float maxWidth=Math.max(1.0F,width-6.0F);
            float scale=textWidth>maxWidth?maxWidth/textWidth:1.0F;
            if(scale<1.0F){
                ms.pushPose();
                ms.translate(x+width/2.0D,y+height/2.0D,0.0D);
                ms.scale(scale,scale,1.0F);
                drawCenteredString(ms,mc.font,getMessage(),0,-4,active?textColor:0xFF777777);
                ms.popPose();
            }else{
                drawCenteredString(ms,mc.font,getMessage(),x+width/2,y+(height-8)/2,active?textColor:0xFF777777);
            }
        }
    }
}
