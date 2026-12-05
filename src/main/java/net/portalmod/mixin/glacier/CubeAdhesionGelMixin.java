package net.portalmod.mixin.glacier;

import net.glacier.event.CubeAdhesionGelHandler;
import net.glacier.event.CohesionGelHandler;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs exact model-body Adhesion Gel anchoring after normal Cube movement. */
@Mixin(Cube.class)
public abstract class CubeAdhesionGelMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$stickReleasedCubeToAdhesionGel(CallbackInfo ci) {
        CubeAdhesionGelHandler.tick((Cube)(Object)this);
        CohesionGelHandler.tickCube((Cube)(Object)this);
    }
}
