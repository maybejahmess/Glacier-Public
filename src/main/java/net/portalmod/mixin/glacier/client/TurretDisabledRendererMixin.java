package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.PortalMod;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretRenderer;
import net.portalmod.common.sorted.turret.TurretState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives disabled turrets PortalMod's powered-off skin and suppresses the beam. */
@Mixin(value = TurretRenderer.class, remap = false)
public abstract class TurretDisabledRendererMixin {
    @Unique
    private static final ResourceLocation GLACIER$TURRET_OFF =
            new ResourceLocation(PortalMod.MODID, "textures/entity/turret/turret_off.png");

    @Inject(method = "getTextureLocation(Lnet/portalmod/common/sorted/turret/TurretEntity;)Lnet/minecraft/util/ResourceLocation;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$usePoweredOffTexture(TurretEntity turret,
                                               CallbackInfoReturnable<ResourceLocation> cir) {
        if ((CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret))) {
            cir.setReturnValue(GLACIER$TURRET_OFF);
        }
    }

    /** Cancel only the laser portion of PortalMod's renderer. */
    @Inject(
            method = "render(Lnet/portalmod/common/sorted/turret/TurretEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V",
            at = @At(value = "INVOKE", target = "Lnet/portalmod/common/sorted/turret/TurretEntity;hasTarget()Z"),
            cancellable = true,
            require = 1
    )
    private void glacier$skipDisabledTurretLaser(TurretEntity turret,
                                                  float yaw,
                                                  float partialTicks,
                                                  MatrixStack matrixStack,
                                                  IRenderTypeBuffer buffer,
                                                  int light,
                                                  CallbackInfo ci) {
        if (CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret)) {
            turret.lastLaserPos = Vector3d.ZERO;
            turret.turretToTarget = Vector3d.ZERO;
            ci.cancel();
        }
    }

    /** Hide only the stock laser draw call for Stealth. */
    @Redirect(
            method = "render(Lnet/portalmod/common/sorted/turret/TurretEntity;FFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/portalmod/common/sorted/turret/TurretState;isStanding()Z",
                    ordinal = 2),
            require = 1
    )
    private boolean glacier$hideOnlyStealthLaserDraw(TurretState state,
                                                       TurretEntity turret,
                                                       float yaw,
                                                       float partialTicks,
                                                       MatrixStack matrixStack,
                                                       IRenderTypeBuffer buffer,
                                                       int light) {
        return !IcePickConfig.isStealth(turret) && state.isStanding();
    }
}
