package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.util.PortalCollisionContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Opens a narrowly-scoped collision-query context around the original DOWN Entity#collide path. */
@Mixin(value = Entity.class, priority = 2000)
public abstract class PortalModCubeCollisionShapeFilterMixin {
    @Inject(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD")
    )
    private void glacier$beginPortalCollisionQuery(
            Vector3d requestedMovement,
            CallbackInfoReturnable<Vector3d> cir) {
        Entity entity = (Entity)(Object)this;
        // Gravity Mod cancels Entity#collide at HEAD for alternate gravity.
        if (!GravityModCompat.isNonDownGravity(entity)) {
            PortalCollisionContext.enter(entity);
        }
    }

    @Inject(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("RETURN")
    )
    private void glacier$endPortalCollisionQuery(
            Vector3d requestedMovement,
            CallbackInfoReturnable<Vector3d> cir) {
        Entity entity = (Entity)(Object)this;
        if (!GravityModCompat.isNonDownGravity(entity)) {
            PortalCollisionContext.exit(entity);
        }
    }
}
