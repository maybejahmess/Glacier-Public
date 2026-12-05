package net.portalmod.mixin.glacier;

import net.glacier.common.CubeHoldDistanceContext;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Corrects PortalMod's held-Cube release error without targeting the mapped TestElementEntity#rideTick method that caused the startup crash. */
@Mixin(Vector3d.class)
public abstract class PortalModHeldReleaseDistanceMixin {

    @Inject(
            method = "distanceTo(Lnet/minecraft/util/math/vector/Vector3d;)D",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void glacier$ignoreIntentionalHeldCenterOffset(
            Vector3d other,
            CallbackInfoReturnable<Double> cir) {
        Vector3d self = (Vector3d)(Object)this;
        double rawDistance = cir.getReturnValue();
        double corrected = CubeHoldDistanceContext.adjustPortalModReleaseDistance(
                self,
                other,
                rawDistance
        );
        if (Double.doubleToLongBits(corrected) != Double.doubleToLongBits(rawDistance)) {
            cir.setReturnValue(corrected);
        }
    }
}
