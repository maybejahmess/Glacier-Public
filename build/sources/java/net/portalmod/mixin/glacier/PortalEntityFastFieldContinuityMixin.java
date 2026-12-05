package net.portalmod.mixin.glacier;

import net.glacier.event.FastFieldEntityTickHandler;
import net.glacier.event.FastFieldPlayerTickHandler;
import net.glacier.event.AdhesionGelGravityHandler;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.portal.ITeleportable2;
import net.portalmod.common.sorted.portal.PortalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marks the exact server tick in which PortalMod successfully teleports an entity. */
@Mixin(value = PortalEntity.class, remap = false)
public abstract class PortalEntityFastFieldContinuityMixin {
    @Inject(
            method = "teleportEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("RETURN"),
            remap = false,
            require = 0
    )
    private static void glacier$markSuccessfulPortalTeleport(
            Entity entity,
            Vector3d movement,
            CallbackInfoReturnable<Vector3d> cir) {
        if (entity == null
                || entity.level == null
                || !(entity instanceof ITeleportable2)
                || !((ITeleportable2) entity).hasJustUsedPortal()) {
            return;
        }

        if (entity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) entity;

            // Explicitly hand player movement ownership to PortalMod for the launch/exit
            // window. This marker does not alter velocity; it only prevents Glacier's
            // synthetic model-cube/platform helpers from rewriting that native motion.
            PortalModNativeMomentumGuard.mark(player);

            // PortalMod owns the actual portal transform, position and velocity. Glacier must
            // only drop stale Adhesion ownership here; it must never predict/replace the portal
            // movement vector or pivot the player again on the same tick.
            AdhesionGelGravityHandler.onPortalTraversal(player);

            if (entity.level.isClientSide) {
                return;
            }
            FastFieldPlayerTickHandler.markPortalTeleport(player);
        } else if (!entity.level.isClientSide) {
            FastFieldEntityTickHandler.markPortalTeleport(entity);
        }
    }
}
