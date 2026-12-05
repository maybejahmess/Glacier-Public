package net.portalmod.mixin.glacier;

import net.glacier.common.CubeHoldDistanceContext;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Directly intercepts PortalMod's real held-ray multiplication inside TestElementEntity#rideTick. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementHeldCubeInertiaMixin {

    @Redirect(
            method = {"rideTick()V", "func_70098_U()V"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/core/math/Vec3;mul(D)Lnet/portalmod/core/math/Vec3;",
                    ordinal = 0,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private Vec3 glacier$applyDirectHeldCubeWeight(Vec3 direction, double distance) {
        TestElementEntity held = (TestElementEntity)(Object)this;
        if (!(held instanceof Cube)) {
            return direction.mul(distance);
        }
        return CubeHoldDistanceContext.buildDirectPortalModHeldVector(
                (Cube)held,
                direction,
                distance
        );
    }

    /** Intercepts the second Vec3#add(Vec3) call in rideTick, which is exactly `eyePos.clone().add(ridingVec)` when PortalMod creates ridingPos. */
    @Redirect(
            method = {"rideTick()V", "func_70098_U()V"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/core/math/Vec3;add(Lnet/portalmod/core/math/Vec3;)Lnet/portalmod/core/math/Vec3;",
                    ordinal = 1,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private Vec3 glacier$applyHolderMovementWeight(Vec3 eyeOrigin, Vec3 ridingVector) {
        TestElementEntity held = (TestElementEntity)(Object)this;
        if (!(held instanceof Cube)) {
            return eyeOrigin.add(ridingVector);
        }
        return CubeHoldDistanceContext.buildDirectPortalModHeldTarget(
                (Cube)held,
                eyeOrigin,
                ridingVector
        );
    }
}
