package net.portalmod.mixin.glacier.client;

import net.glacier.client.compat.CustomizablePortalGunSkinsCompat;
import net.glacier.portal.TriShotPortalRuntime;
import net.portalmod.common.sorted.portal.PortalEntity;

import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional CPGS compatibility for Tri-Shot portal rendering.
 *
 * Tri-Shot uses Glacier's owner-validated three-end appearance snapshot.
 * Ordinary Portal Guns use a separate owner-validated two-end snapshot when one
 * exists for that exact gun UUID, with native CPGS retained as the fallback.
 */
@Pseudo
@Mixin(targets = "com.openai.portalmodskinsearch.relay.RelaySkinSync", remap = false)
public abstract class TriShotCpgsPortalAliasMixin {
    @Inject(
            method = "getPortalRgb(Lnet/portalmod/common/sorted/portal/PortalEntity;)Ljava/lang/Integer;",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false
    )
    private static void glacier$triShotRgb(PortalEntity portal, CallbackInfoReturnable<Integer> cir) {
        int slot = TriShotPortalRuntime.getTriShotPortalSlot(portal);
        if (slot != 0) {
            UUID root = TriShotPortalRuntime.getRootUuidForPortal(portal);
            cir.setReturnValue(CustomizablePortalGunSkinsCompat.getSyncedTriShotPortalRgb(root, slot));
            return;
        }

        UUID gun = portal.getGunUUID();
        if (CustomizablePortalGunSkinsCompat.hasSyncedPortalGunAppearance(gun)) {
            cir.setReturnValue(CustomizablePortalGunSkinsCompat.getSyncedPortalGunRgb(gun, portal.getEnd()));
        }
    }

    @Inject(
            method = "getPortalSkinDefinition(Lnet/portalmod/common/sorted/portal/PortalEntity;)Lcom/openai/portalmodskinsearch/portal/PortalSkinDefinition;",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false
    )
    private static void glacier$triShotSkin(PortalEntity portal, CallbackInfoReturnable<Object> cir) {
        int slot = TriShotPortalRuntime.getTriShotPortalSlot(portal);
        if (slot != 0) {
            UUID root = TriShotPortalRuntime.getRootUuidForPortal(portal);
            cir.setReturnValue(CustomizablePortalGunSkinsCompat.getSyncedTriShotSkinDefinition(root, slot));
            return;
        }

        UUID gun = portal.getGunUUID();
        if (CustomizablePortalGunSkinsCompat.hasSyncedPortalGunAppearance(gun)) {
            cir.setReturnValue(CustomizablePortalGunSkinsCompat.getSyncedPortalGunSkinDefinition(gun, portal.getEnd()));
        }
    }
}
