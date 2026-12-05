package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.EntityPredicate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.turret.HitType;
import net.portalmod.common.sorted.turret.TurretEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Friendly, Peaceful, Disable, and Deactivated target rules for PortalMod turrets. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretIcePickTargetingMixin {
    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("TAIL"), require = 0, remap = false)
    private void glacier$neverRetainRejectedTarget(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (turret.targetEntity != null
                && glacier$isRejectedTarget(turret, turret.targetEntity)) {
            glacier$dropRejectedTarget(turret);
        }
    }

    @Inject(method = "updateTargetEntity()V", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$applyIcePickTargetRules(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!turret.level.isClientSide) IcePickConfig.syncFriendNames(turret);
        if (glacier$isPoweredOff(turret)) {
            glacier$dropRejectedTarget(turret);
            ci.cancel();
            return;
        }

        boolean friendly = IcePickConfig.isFriendly(turret);
        boolean peaceful = IcePickConfig.isPeaceful(turret);
        if (!friendly && !peaceful) return;

        AxisAlignedBB box = turret.getBoundingBox().inflate(turret.viewDistance);
        List<TargetCandidate> candidates = new ArrayList<>();
        for (LivingEntity entity : turret.level.getNearbyEntities(LivingEntity.class,
                new EntityPredicate().selector(TurretEntity.TARGETS), turret, box)) {
            if (glacier$isRejectedTarget(turret, entity)) continue;
            if (turret.getTeam() != null && entity.getTeam() != null
                    && turret.getTeam().isAlliedTo(entity.getTeam())) continue;

            Vector3d ray = entity.position().subtract(turret.position());
            double distance = ray.lengthSqr();
            if (distance < 1.0E-8D || ray.normalize().dot(turret.getLookAngle()) <= 0.6D) continue;
            candidates.add(new TargetCandidate(entity, distance));
        }
        candidates.sort(Comparator.comparingDouble(candidate -> candidate.distance));

        LivingEntity selected = null;
        for (TargetCandidate candidate : candidates) {
            if (turret.turretView(candidate.entity) != HitType.SOLID) {
                selected = candidate.entity;
                break;
            }
        }

        if (selected != null) {
            if (selected != turret.targetEntity) turret.targetAcquired(selected);
        } else if (turret.targetEntity != null) {
            turret.targetLost();
        }
        ci.cancel();
    }

    @Inject(method = "targetAcquired(Lnet/minecraft/entity/LivingEntity;)V", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void glacier$rejectProtectedTargetOnAcquire(LivingEntity target, CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!glacier$isRejectedTarget(turret, target)) return;
        glacier$dropRejectedTarget(turret);
        ci.cancel();
    }

    @Inject(method = "shouldShoot()Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$neverShootRejectedTarget(CallbackInfoReturnable<Boolean> cir) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (glacier$isRejectedTarget(turret, turret.targetEntity)) cir.setReturnValue(false);
    }

    @Inject(method = "shoot()V", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$clearRejectedTargetBeforeFire(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!glacier$isRejectedTarget(turret, turret.targetEntity)) return;
        glacier$dropRejectedTarget(turret);
        ci.cancel();
    }

    @Unique
    private static boolean glacier$isPoweredOff(TurretEntity turret) {
        return CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret);
    }

    @Unique
    private static boolean glacier$isRejectedTarget(TurretEntity turret, LivingEntity entity) {
        if (entity == null || glacier$isPoweredOff(turret)) return true;
        if (IcePickConfig.isFriendly(turret) && entity instanceof PlayerEntity
                && IcePickConfig.isProtectedPlayer(turret, (PlayerEntity)entity)) return true;
        return IcePickConfig.isPeaceful(turret) && !IcePickConfig.peacefulTarget(entity);
    }

    @Unique
    private static void glacier$dropRejectedTarget(TurretEntity turret) {
        if (turret.targetEntity != null) turret.targetLost();
        turret.previousTargetEntity = null;
        turret.lastLaserPos = Vector3d.ZERO;
        turret.turretToTarget = Vector3d.ZERO;
    }

    private static final class TargetCandidate {
        private final LivingEntity entity;
        private final double distance;

        private TargetCandidate(LivingEntity entity, double distance) {
            this.entity = entity;
            this.distance = distance;
        }
    }
}
