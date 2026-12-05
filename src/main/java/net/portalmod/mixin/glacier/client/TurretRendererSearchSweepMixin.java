package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.GravityRenderCompat;
import net.glacier.util.CubeLockdown;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretRenderer;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the missing Portal-style turret search/pickup laser motion to PortalMod turrets. */
@Mixin(value = TurretRenderer.class, remap = false)
public abstract class TurretRendererSearchSweepMixin {
    @Inject(method = "render(Lnet/portalmod/common/sorted/turret/TurretEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V", at = @At("HEAD"), require = 0)
    private void glacier$seedPortalStyleLaserMotion(TurretEntity turret, float yaw, float partialTicks,
                                                     MatrixStack matrixStack, IRenderTypeBuffer buffer,
                                                     int light, CallbackInfo ci) {
        if (turret == null || turret.isFizzling() || CubeLockdown.isDisabledElement(turret)) return;

        boolean heldByPlayer = turret.getVehicle() instanceof PlayerEntity;
        boolean heldIdleScan = heldByPlayer && !turret.hasTarget();
        boolean lostTargetSearch = turret.getState() == TurretState.LOST_TARGET && !heldByPlayer;
        if (!heldIdleScan && !lostTargetSearch) return;

        float rotation = -MathHelper.lerp(partialTicks, turret.yBodyRotO, turret.yBodyRot)
                * ((float)Math.PI / 180f);
        double forwardZ = MathHelper.cos(rotation);
        double forwardX = MathHelper.sin(rotation);

        /* PortalMod's turret yaw is model/local-space yaw. */
        Vector3d localForward = new Vector3d(forwardX, 0.0D, forwardZ).normalize();
        Vector3d localRight = new Vector3d(localForward.z, 0.0D, -localForward.x).normalize();
        Vector3d forward = GravityRenderCompat.localToWorld(
                turret, partialTicks, localForward).normalize();
        Vector3d right = GravityRenderCompat.localToWorld(
                turret, partialTicks, localRight).normalize();
        Vector3d up = GravityRenderCompat.localToWorld(
                turret, partialTicks, new Vector3d(0.0D, 1.0D, 0.0D)).normalize();

        Vector3d localEyeOffset = localForward.scale(2.5D / 16.0D)
                .add(0.0D, turret.getEyeHeight(), 0.0D);
        Vector3d eye = turret.getPosition(partialTicks).add(
                GravityRenderCompat.localToWorld(turret, partialTicks, localEyeOffset));

        Vector3d target;
        if (heldIdleScan) {
            // Separate Portal-style carried look-around: slow curious side scan with a small bob.
            double t = turret.tickCount + partialTicks;
            double radians = t * 0.075D;
            double horizontal = Math.sin(radians) * 1.35D + Math.sin(radians * 0.43D) * 0.45D;
            double vertical = Math.sin(radians * 0.72D + 1.1D) * 0.42D;
            target = eye.add(forward.scale(4.75D))
                    .add(right.scale(horizontal))
                    .add(up.scale(vertical));
        } else {
            // Active lost-target search: one slow figure-eight sweep across the three-second window.
            double progressTicks = turret.getAnimationTicks() + partialTicks;
            double radians = progressTicks * 0.105D;
            double horizontal = Math.sin(radians) * 1.65D;
            double vertical = Math.sin(radians * 2.0D) * 0.48D;
            target = eye.add(forward.scale(5.25D))
                    .add(right.scale(horizontal))
                    .add(up.scale(vertical));
        }

        turret.lastLaserPos = target;
        turret.turretToTarget = target.subtract(eye);
    }
}
