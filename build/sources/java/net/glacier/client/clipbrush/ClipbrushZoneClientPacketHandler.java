package net.glacier.client.clipbrush;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;

/** Client-only endpoint for Clipbrush selection network packets. */
public final class ClipbrushZoneClientPacketHandler {
    private ClipbrushZoneClientPacketHandler() {}

    public static void startSelection(BlockPos pos, int boundary) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || pos == null) return;
        TileEntity tile = minecraft.level.getBlockEntity(pos);
        if (tile instanceof ClipbrushZoneTileEntity) {
            ClipbrushZoneSelectionClient.startSelecting((ClipbrushZoneTileEntity)tile, boundary);
        }
    }

    public static void startPassageSelection(BlockPos pos,int boundary,ClipbrushPassage.Type type,int index){
        Minecraft minecraft=Minecraft.getInstance();if(minecraft.level==null||pos==null)return;
        TileEntity tile=minecraft.level.getBlockEntity(pos);
        if(tile instanceof ClipbrushZoneTileEntity){
            ClipbrushZoneSelectionClient.startPassageSelecting((ClipbrushZoneTileEntity)tile,boundary,type,index);
            if(minecraft.player!=null)minecraft.player.displayClientMessage(new StringTextComponent("Entrance/Exit snap: Full"),true);
        }
    }
}
