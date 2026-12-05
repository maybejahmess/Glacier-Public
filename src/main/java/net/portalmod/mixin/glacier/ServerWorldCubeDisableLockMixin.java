package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Restores disabled cubes/turrets after their complete server subclass tick returns. */
@Mixin(ServerWorld.class)
public abstract class ServerWorldCubeDisableLockMixin {
    @Inject(method = "tickNonPassenger(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void glacier$beforeDisabledCubeTick(Entity entity, CallbackInfo ci) {
        CubeLockdown.beforeEntityTick(entity);
    }

    @Inject(method = "tickNonPassenger(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void glacier$afterDisabledCubeTick(Entity entity, CallbackInfo ci) {
        CubeLockdown.afterEntityTick(entity);
    }

    @Inject(method = "tickPassenger(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void glacier$beforeDisabledCubeRideTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        CubeLockdown.beforeEntityTick(passenger);
    }

    @Inject(method = "tickPassenger(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void glacier$afterDisabledCubeRideTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        CubeLockdown.afterEntityTick(passenger);
    }
}
