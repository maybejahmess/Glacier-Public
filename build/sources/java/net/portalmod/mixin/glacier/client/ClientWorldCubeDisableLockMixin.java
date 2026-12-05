package net.portalmod.mixin.glacier.client;

import net.glacier.util.CubeLockdown;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirrors the main lock after each complete client entity tick. */
@Mixin(ClientWorld.class)
public abstract class ClientWorldCubeDisableLockMixin {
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
