package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses mutual push impulses for Disabled or No-Collision test elements. */
@Mixin(Entity.class)
public abstract class CubeDisableEntityPushMixin {
    @Inject(method = "push(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void glacier$cancelDisabledCubeMutualPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        boolean suppressedCubeVsHolder = self instanceof Cube && other instanceof PlayerEntity
                && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision((PlayerEntity)other, (Cube)self);
        boolean holderVsSuppressedCube = other instanceof Cube && self instanceof PlayerEntity
                && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision((PlayerEntity)self, (Cube)other);
        if (CubeLockdown.hasNoEntityPush(self) || CubeLockdown.hasNoEntityPush(other)
                || suppressedCubeVsHolder || holderVsSuppressedCube
                || ((self instanceof WaterCube && other instanceof WireMeshCube)
                || (self instanceof WireMeshCube && other instanceof WaterCube))) {
            ci.cancel();
        }
    }

    @Inject(method = "push(DDD)V", at = @At("HEAD"), cancellable = true)
    private void glacier$cancelDisabledCubeImpulse(double x, double y, double z, CallbackInfo ci) {
        if (CubeLockdown.hasNoEntityPush((Entity) (Object) this)) {
            ci.cancel();
        }
    }
}
