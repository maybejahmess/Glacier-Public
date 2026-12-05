package net.portalmod.mixin.glacier;

import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraftforge.fml.network.NetworkEvent;
import net.portalmod.common.sorted.portalgun.CPortalGunInteractionPacket;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

/**
 * Reuses PortalMod's existing portal-gun packet format for Tertiary without
 * extending PortalEnd or replacing PortalMod's packet class at runtime.
 */
@Mixin(value = CPortalGunInteractionPacket.class, remap = false)
public abstract class TriShotPortalGunPacketMixin {
    @Shadow private PortalGunInteraction type;
    @Shadow private int data;
    @Shadow private BlockRayTraceResult blockHit;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$handleTertiaryShot(Supplier<NetworkEvent.Context> contextSupplier,
                                            CallbackInfoReturnable<Boolean> cir) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayerEntity player = context.getSender();

        if (this.type == PortalGunInteraction.SHOOT_PORTAL
                && player != null
                && player.getMainHandItem().getItem() instanceof TriShotPortalGun) {
            // Mark the real/root UUID before PortalMod executes its native
            // PRIMARY/SECONDARY placement. This prevents SECONDARY from ever
            // falling back to PortalMod's normal bidirectional pairing simply
            // because Tertiary has not been placed yet.
            context.enqueueWork(() -> {
                PortalGun.addUUID(player.getMainHandItem());
                PortalGun.getUUID(player.getMainHandItem()).ifPresent(TriShotPortalRuntime::registerServerRootAndBroadcast);
            });
        }

        if (this.type != PortalGunInteraction.SHOOT_PORTAL
                || this.data != TriShotPortalRuntime.TERTIARY_PACKET_MAGIC) {
            return;
        }

        if (player != null) {
            BlockRayTraceResult ray = this.blockHit;
            context.enqueueWork(() -> TriShotPortalRuntime.placeTertiary(player, ray));
        }
        context.setPacketHandled(true);
        cir.setReturnValue(true);
    }
}
