package net.glacier.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nonnull;

/** Visual-only Clipbrush darkness / virtual block-light controls. */
public final class ClipbrushLightingOptionsScreen extends ClipbrushGuiBase {
    private final CompoundNBT data;
    private TextFieldWidget lightField;

    public ClipbrushLightingOptionsScreen(CompoundNBT source){super("Hammer - Clipbrush - Lighting");data=source==null?new CompoundNBT():source.copy();}

    @Override protected void init(){
        begin(154);int y=top+43;
        addOption(left+LEFT_COLUMN_X,y,"Darkness",data.getBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT),this::toggleDarkness,
                "Visually forces rendered light inside this Clipbrush to zero. Gameplay light is unchanged.");
        addOption(left+RIGHT_COLUMN_X,y,"Lighting",data.getBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT),this::toggleLighting,
                "Adds virtual rendered block light inside this Clipbrush without placing light blocks.");
        y+=ROW_SPACING;
        this.lightField=new TextFieldWidget(font,left+RIGHT_COLUMN_X,y,COLUMN_WIDTH,FIELD_HEIGHT,StringTextComponent.EMPTY);
        lightField.setMaxLength(2);lightField.setFilter(v->v.isEmpty()||v.matches("[0-9]{0,2}"));
        lightField.setValue(Integer.toString(ClipbrushZoneConfiguration.clampLightLevel(data.getInt(ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT))));
        lightField.active=data.getBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT);addButton(lightField);
        tooltips.add(new TooltipArea(left+RIGHT_COLUMN_X,y,COLUMN_WIDTH,FIELD_HEIGHT,"Light level: 0-15."));
        addDoneBack(this::saveAndClose,this::back);
    }
    private void toggleDarkness(){saveField();boolean next=!data.getBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT);data.putBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT,next);if(next)data.putBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT,false);minecraft.setScreen(new ClipbrushLightingOptionsScreen(data));}
    private void toggleLighting(){saveField();boolean next=!data.getBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT);data.putBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT,next);if(next)data.putBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT,false);minecraft.setScreen(new ClipbrushLightingOptionsScreen(data));}
    private void saveField(){if(lightField==null)return;try{data.putInt(ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT,ClipbrushZoneConfiguration.clampLightLevel(Integer.parseInt(lightField.getValue())));}catch(NumberFormatException ignored){}}
    private void back(){saveField();ClipbrushZoneScreen.openEditor(data);}
    private void saveAndClose(){saveField();ClipbrushZoneConfiguration.storeRootIntoBoundaryProfile(data,ClipbrushZoneConfiguration.boundaryEditIndex(data));net.glacier.network.IcePickNetwork.CHANNEL.sendToServer(new net.glacier.network.IcePickNetwork.SaveHammerPacket(data.getInt("EntityId"),data));if(minecraft!=null)minecraft.setScreen(null);}
    @Override public void onClose(){back();}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_ESCAPE){back();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){saveAndClose();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void render(@Nonnull MatrixStack ms,int mx,int my,float pt){renderFrame(ms,"Lighting");font.draw(ms,"Light Level",left+LEFT_COLUMN_X,top+70,COLOR_LABEL);super.render(ms,mx,my,pt);renderTooltips(ms,mx,my);}

}
