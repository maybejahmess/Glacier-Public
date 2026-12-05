package net.portalmod.mixin.glacier;

import net.glacier.event.FastFieldEntityTickHandler;
import net.minecraft.entity.Entity;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures exact non-player entity movement around the complete server entity tick. */
@Mixin(ServerWorld.class)
public abstract class ServerWorldFastFieldEntityContinuityMixin {
    @Inject(method = "tickNonPassenger(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void glacier$beforeFastFieldEntityTick(Entity entity, CallbackInfo ci) {
        FastFieldEntityTickHandler.beforeEntityTick(entity);
    }

    @Inject(method = "tickNonPassenger(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void glacier$afterFastFieldEntityTick(Entity entity, CallbackInfo ci) {
        FastFieldEntityTickHandler.afterEntityTick(entity);
    }

    @Inject(method = "tickPassenger(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
    private void glacier$beforeFastFieldPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        FastFieldEntityTickHandler.beforeEntityTick(passenger);
    }

    @Inject(method = "tickPassenger(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void glacier$afterFastFieldPassengerTick(Entity vehicle, Entity passenger, CallbackInfo ci) {
        FastFieldEntityTickHandler.afterEntityTick(passenger);
    }
}
