package net.portalmod.mixin.glacier;

import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.portal.PortalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Runtime-safe directed routing for Glacier's Tri-Shot companion portal. */
@Mixin(value = PortalEntity.class, remap = false)
public abstract class TriShotPortalEntityRoutingMixin {

    @Inject(method = "getOtherPortal", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$routeTriShotPortal(CallbackInfoReturnable<Optional<PortalEntity>> cir) {
        PortalEntity self = (PortalEntity)(Object)this;
        if (!TriShotPortalRuntime.hasCustomRoute(self)) {
            return;
        }

        cir.setReturnValue(Optional.ofNullable(TriShotPortalRuntime.getCustomDestination(self)));
    }

    @Inject(method = "isOpen", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$openTriShotPortalOnlyToDirectedTarget(CallbackInfoReturnable<Boolean> cir) {
        PortalEntity self = (PortalEntity)(Object)this;
        if (!TriShotPortalRuntime.hasCustomRoute(self)) {
            return;
        }

        cir.setReturnValue(TriShotPortalRuntime.customDestinationExists(self));
    }

    /**
     * Closed Tri-Shot destinations are valid exits but are not valid entrances.
     * PortalMod's runtime bytecode is not stable enough to redirect the internal
     * teleportPoint(...) invocation directly, so apply the tiny exit clearance
     * after the outermost recursive teleport pass finishes. At that point
     * ITeleportable2 already identifies the actual destination portal.
     */
    @Inject(method = "recursivelyTeleportEntity", at = @At("RETURN"), require = 1, remap = false)
    private static void glacier$clearClosedTriShotExitPlane(Entity entity, Vector3d delta, PortalEntity justExited,
                                                             int depth, CallbackInfoReturnable<Vector3d> cir) {
        if (depth == 0) {
            TriShotPortalRuntime.ensureClosedDestinationExitClearance(entity);
        }
    }
}
