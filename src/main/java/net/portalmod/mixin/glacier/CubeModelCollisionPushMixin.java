package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces broad AABB crowd-push for model-profile cubes. */
@Mixin(value = Entity.class, priority = 850)
public abstract class CubeModelCollisionPushMixin {
    @Inject(method = "push(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void glacier$replaceBroadCubePush(Entity other, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (ModelCubeCollisionResolver.shouldSuppressVanillaPush(self, other)) {
            ci.cancel();
        }
    }
}
