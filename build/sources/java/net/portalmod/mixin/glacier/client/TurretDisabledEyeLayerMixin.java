package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretEyeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Removes the glowing eye while a turret is disabled. */
@Mixin(value = TurretEyeLayer.class, remap = false)
public abstract class TurretDisabledEyeLayerMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$hideDisabledTurretEye(MatrixStack matrixStack,
                                                IRenderTypeBuffer buffer,
                                                int packedLight,
                                                TurretEntity turret,
                                                float limbSwing,
                                                float limbSwingAmount,
                                                float partialTicks,
                                                float ageInTicks,
                                                float netHeadYaw,
                                                float headPitch,
                                                CallbackInfo ci) {
        if ((CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret))) {
            ci.cancel();
        }
    }
}
