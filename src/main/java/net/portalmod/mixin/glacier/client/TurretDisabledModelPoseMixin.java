package net.portalmod.mixin.glacier.client;

import net.glacier.util.CubeLockdown;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Locks PortalMod's stock turret arms to the fully deployed neutral pose while the hidden disable state is active. */
@Mixin(value = TurretModel.class, remap = false)
public abstract class TurretDisabledModelPoseMixin {
    @Shadow @Final private ModelRenderer wing_left;
    @Shadow @Final private ModelRenderer wing_right;

    @Inject(
            method = "setupAnim(Lnet/portalmod/common/sorted/turret/TurretEntity;FFFFF)V",
            at = @At("TAIL"),
            require = 0
    )
    private void glacier$lockDisabledTurretArms(TurretEntity turret,
                                                 float limbSwing,
                                                 float limbSwingAmount,
                                                 float ageInTicks,
                                                 float netHeadYaw,
                                                 float headPitch,
                                                 CallbackInfo ci) {
        if (!CubeLockdown.isDisabledElement(turret)) {
            return;
        }

        this.wing_left.xRot = 0.0F;
        this.wing_left.yRot = 0.0F;
        this.wing_left.zRot = 0.0F;
        this.wing_left.setPos(2.5F, 12.0F, 0.0F);

        this.wing_right.xRot = 0.0F;
        this.wing_right.yRot = 0.0F;
        this.wing_right.zRot = 0.0F;
        this.wing_right.setPos(-2.5F, 12.0F, 0.0F);
    }
}
