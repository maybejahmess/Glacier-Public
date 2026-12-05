package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.mixins.accessors.EntityAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Avoids PortalMod's expensive voxel collision sweep when a Block Players Clipbrush wall stops the player before the candidate portal plane. */
@Mixin(value = PortalEntity.class, remap = false)
public abstract class PortalEntityClipbrushTraversalMixin {
    private static final double EPSILON_SQR = 1.0E-14D;

    @Redirect(
            method = "recursivelyTeleportEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/mixins/accessors/EntityAccessor;pmCollide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;"
            ),
            require = 1,
            remap = false
    )
    private static Vector3d glacier$clipBeforePortalCollision(EntityAccessor accessor, Vector3d requested) {
        Entity entity = (Entity)(Object)accessor;
        if (entity instanceof PlayerEntity && requested != null && requested.lengthSqr() > EPSILON_SQR) {
            Vector3d clipped = ClipbrushZoneManager.clipPortalTraversal(entity, requested);
            if (clipped != null && clipped.subtract(requested).lengthSqr() > EPSILON_SQR) {
                return clipped;
            }
        }
        return accessor.pmCollide(requested);
    }
}
