package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.trigger.TriggerQuarterSelectionClient;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.sorted.trigger.TriggerSelectionClient;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps PortalMod's selector UI/workflow while replacing only its final coordinates with quarter-aware values. */
@Mixin(value=TriggerSelectionClient.class,remap=false)
public abstract class TriggerSelectionQuarterMixin {
    @Inject(method="startSelecting",at=@At("TAIL"),remap=false) private static void glacier$start(TriggerTileEntity t,CallbackInfo ci){TriggerQuarterSelectionClient.start(t);}
    @Inject(method="stopSelecting",at=@At("TAIL"),remap=false) private static void glacier$stop(CallbackInfo ci){TriggerQuarterSelectionClient.stop();}
    @Inject(method="confirmSelection",at=@At("HEAD"),cancellable=true,remap=false) private static void glacier$confirm(CallbackInfo ci){if(TriggerQuarterSelectionClient.confirm()){TriggerSelectionClient.stopSelecting();ci.cancel();}}
    @Inject(method="getBox",at=@At("HEAD"),cancellable=true,remap=false) private static void glacier$box(CallbackInfoReturnable<AxisAlignedBB> cir){AxisAlignedBB b=TriggerQuarterSelectionClient.box();if(b!=null)cir.setReturnValue(b);}
}
