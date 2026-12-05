package net.portalmod.mixin.glacier;

import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps targeting, animation, and firing active while a turret rides its holder. */
@Mixin(value = TurretEntity.class, remap = false)
public abstract class TurretHeldCombatMixin {
    /** PortalMod resets a carried turret to LOST_TARGET immediately before its hard return. */
    @Redirect(
            method = {"tick()V", "func_70071_h_()V"},
            at = @At(value = "INVOKE",
                    target = "Lnet/portalmod/common/sorted/turret/TurretEntity;setState(Lnet/portalmod/common/sorted/turret/TurretState;)V",
                    ordinal = 0),
            require = 1,
            remap = false
    )
    private void glacier$keepHeldTurretState(TurretEntity turret, TurretState ignoredLostState) {
        boolean heldByPlayer = turret.getVehicle() instanceof PlayerEntity;

        // Stock PortalMod moves a carried turret into LOST_TARGET.
        if (!heldByPlayer
                || turret.getState() == TurretState.FALLING
                || turret.getState() == TurretState.DEAD) {
            turret.setState(ignoredLostState);
        }
    }

    @Inject(
            method = {"tick()V", "func_70071_h_()V"},
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private void glacier$runHeldTurretCombat(CallbackInfo ci) {
        TurretEntity turret = (TurretEntity)(Object)this;
        if (!(turret.getVehicle() instanceof PlayerEntity) || turret.isFizzling()) return;

        turret.animate();
        turret.updateTargetEntity();
        if (turret.getState() == TurretState.SHOOTING
                || turret.getState() == TurretState.FALLING) {
            turret.shoot();
        }
        turret.previousTargetEntity = turret.targetEntity;
        if (turret.tickCount == 1) turret.refreshDimensions();
    }
}
