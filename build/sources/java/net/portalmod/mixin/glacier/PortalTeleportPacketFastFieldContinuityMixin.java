package net.portalmod.mixin.glacier;

import net.glacier.event.FastFieldPlayerTickHandler;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.NetworkEvent;
import net.portalmod.core.packet.CPlayerPortalTeleportPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

/** PortalMod player traversal is client-predicted. */
@Mixin(value = CPlayerPortalTeleportPacket.class, remap = false)
public abstract class PortalTeleportPacketFastFieldContinuityMixin {
    @Inject(method = "handle", at = @At("HEAD"), remap = false, require = 0)
    private void glacier$markClientPredictedPortalTeleport(
            Supplier<NetworkEvent.Context> contextSupplier,
            CallbackInfoReturnable<Boolean> cir) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayerEntity sender = context == null ? null : context.getSender();
        if (sender == null) return;

        context.enqueueWork(() -> {
            PortalModNativeMomentumGuard.mark(sender);
            FastFieldPlayerTickHandler.markPortalTeleport(sender);
        });
    }
}
