package net.portalmod.mixin.glacier;

import net.glacier.common.CubeHoldDistanceContext;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Alters PortalMod's own mutable held look vector only when a held Cube tick has armed CubeHoldDistanceContext. */
@Mixin(value = Vec3.class, remap = false)
public abstract class PortalModVec3HoldDistanceMixin {

    @ModifyVariable(
            method = "mul(D)Lnet/portalmod/core/math/Vec3;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 0,
            remap = false
    )
    private double glacier$prepareHeldCubeVector(double originalDistance) {
        return CubeHoldDistanceContext.preparePortalModHoldVector(
                (Vec3)(Object)this,
                originalDistance
        );
    }
}
