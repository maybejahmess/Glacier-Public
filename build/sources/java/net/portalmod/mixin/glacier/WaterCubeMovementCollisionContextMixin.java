package net.portalmod.mixin.glacier;

import net.glacier.util.WaterCubeCollisionContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class WaterCubeMovementCollisionContextMixin {
    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("HEAD")
    )
    private void glacier$beginWaterCubeCollisionContext(MoverType moverType, Vector3d movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof WaterCube || self instanceof WireMeshCube) {
            WaterCubeCollisionContext.enter(self);
        }
    }

    @Inject(
            method = "move(Lnet/minecraft/entity/MoverType;Lnet/minecraft/util/math/vector/Vector3d;)V",
            at = @At("RETURN")
    )
    private void glacier$endWaterCubeCollisionContext(MoverType moverType, Vector3d movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof WaterCube || self instanceof WireMeshCube) {
            WaterCubeCollisionContext.exit(self);
        }
    }
}
