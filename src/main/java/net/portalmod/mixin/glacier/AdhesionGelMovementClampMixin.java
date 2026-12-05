package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.event.AdhesionGelGravityHandler;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Runs the rewritten Adhesion edge guard before Gravity Mod consumes the player's movement. */
@Mixin(value = PlayerEntity.class, priority = 2500)
public abstract class AdhesionGelMovementClampMixin {
    @Inject(
            method = "maybeBackOffFromEdge(Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/entity/MoverType;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$adhesionEdgeGuard(Vector3d requested,
                                            MoverType moverType,
                                            CallbackInfoReturnable<Vector3d> cir) {
        if (moverType != MoverType.SELF && moverType != MoverType.PLAYER) return;
        PlayerEntity player = (PlayerEntity)(Object)this;
        Vector3d clamped = AdhesionGelGravityHandler.clampAdhesionMovement(player, requested);
        if (clamped == null) return;

        // Gravity Mod snapshots movement before maybeBackOffFromEdge.
        GravityModCompat.setBackedOffMoveDelta(player, clamped);
        cir.setReturnValue(clamped);
    }
}
