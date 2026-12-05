package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes virtual Clipbrush faces participate in PlayerEntity sneak-edge support. */
@Mixin(value = PlayerEntity.class, priority = 2100)
public abstract class ClipbrushSneakEdgeMixin {
    @Inject(
            method = "maybeBackOffFromEdge(Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/entity/MoverType;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$clipbrushSneakSupport(Vector3d requested, MoverType moverType,
                                                CallbackInfoReturnable<Vector3d> cir) {
        if (moverType != MoverType.SELF && moverType != MoverType.PLAYER) return;
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (PortalModNativeMomentumGuard.isProtected(player)) return;
        Vector3d clamped = ClipbrushZoneManager.clampSneakMovementOnBoundary(player, requested);
        if (clamped == null) return;
        GravityModCompat.setBackedOffMoveDelta(player, clamped);
        cir.setReturnValue(clamped);
    }
}
