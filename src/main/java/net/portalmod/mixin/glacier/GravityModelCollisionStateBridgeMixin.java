package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clears Glacier's temporary Gravity Mod backed-off movement after collide(). */
@Mixin(value = Entity.class, priority = 500)
public abstract class GravityModelCollisionStateBridgeMixin {
    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/Entity;collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void glacier$clearSafeMovementAfterCollide(
            MoverType moverType,
            Vector3d movement,
            CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (GravityModCompat.isNonDownGravity(self)) {
            GravityModCompat.clearBackedOffMoveDelta(self);
        }
    }

    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("RETURN")
    )
    private void glacier$clearSafeMovementOnReturn(
            MoverType moverType,
            Vector3d movement,
            CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (GravityModCompat.isNonDownGravity(self)) {
            GravityModCompat.clearBackedOffMoveDelta(self);
        }
    }
}
