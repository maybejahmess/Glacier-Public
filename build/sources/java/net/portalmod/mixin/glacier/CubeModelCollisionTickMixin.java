package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the real PortalMod Cube tick movement, then runs Glacier's model-profile narrow phase after vanilla/PortalMod movement has completed. */
@Mixin(Cube.class)
public abstract class CubeModelCollisionTickMixin {
    @Unique
    private Vector3d glacier$modelCollisionStartPosition = Vector3d.ZERO;

    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("HEAD"), require = 0, remap = false)
    private void glacier$captureModelCollisionStart(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (!ModelCubeCollisionProfiles.usesModelCollision(cube)) {
            return;
        }
        this.glacier$modelCollisionStartPosition = cube.position();
    }

    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("RETURN"), require = 0, remap = false)
    private void glacier$resolveModelCollisionAfterTick(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (ModelCubeCollisionProfiles.usesModelCollision(cube)) {
            ModelCubeCollisionResolver.afterCubeTick(
                    cube,
                    this.glacier$modelCollisionStartPosition
            );
            ModelCubeCollisionResolver.processModelBlockInteractions(
                    cube,
                    this.glacier$modelCollisionStartPosition
            );
        }

    }
}
