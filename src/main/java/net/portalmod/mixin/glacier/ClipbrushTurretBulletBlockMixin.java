package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.turret.HitType;
import net.portalmod.common.sorted.turret.TurretEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the Clipbrush Bullet filter behave like a real opaque wall to PortalMod turrets. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class ClipbrushTurretBulletBlockMixin {
    @Inject(method = "turretView", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$clipbrushBlocksTurretBullets(Entity target, CallbackInfoReturnable<HitType> cir) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (target == null || target.level != turret.level) return;
        Vector3d from = new Vector3d(turret.getX(), turret.getEyeY(), turret.getZ());
        Vector3d to = new Vector3d(target.getX(), target.getEyeY(), target.getZ());
        if (ClipbrushZoneManager.firstBulletBoundaryHit(turret.level, from, to) != null) {
            cir.setReturnValue(HitType.SOLID);
        }
    }
}
