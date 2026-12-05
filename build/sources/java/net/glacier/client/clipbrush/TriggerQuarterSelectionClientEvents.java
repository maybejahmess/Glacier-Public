package net.glacier.client.clipbrush;

import net.glacier.Glacier;
import net.glacier.common.sorted.trigger.TriggerQuarterSelectionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.trigger.TriggerSelectionClient;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;

/** Runs after/alongside PortalMod's native selector and supplies quarter-grid coordinates when Shift is held. */
@Mod.EventBusSubscriber(modid=Glacier.MODID,value=Dist.CLIENT)
public final class TriggerQuarterSelectionClientEvents {
    private TriggerQuarterSelectionClientEvents(){}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){if(e.phase!=TickEvent.Phase.START||!TriggerSelectionClient.isSelecting()||!TriggerQuarterSelectionClient.active())return;Minecraft mc=Minecraft.getInstance();PlayerEntity p=mc.player;World w=mc.level;TriggerTileEntity t=TriggerQuarterSelectionClient.selected();if(p==null||w==null||mc.gameMode==null||t==null)return;float len=mc.gameMode.getPickRange();Vector3d from=p.getEyePosition(0),to=from.add(p.getViewVector(0).scale(len));BlockRayTraceResult hit=w.clip(new RayTraceContext(from,to,RayTraceContext.BlockMode.OUTLINE,RayTraceContext.FluidMode.NONE,null));int[]q=QuarterBoundarySelectionUtil.getRelativeQuarterAnchor(w,hit,t.getBlockPos(),p.isShiftKeyDown());TriggerQuarterSelectionClient.update(q[0],q[1],q[2]);}
}
