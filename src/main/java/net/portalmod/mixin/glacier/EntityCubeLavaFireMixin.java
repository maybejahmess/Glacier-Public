package net.portalmod.mixin.glacier;

import net.glacier.common.CubeFluidContact;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents PortalMod Cubes from entering Minecraft's visual fire state while their physical model body touches lava. */
@Mixin(Entity.class)
public abstract class EntityCubeLavaFireMixin {

    @Inject(
            method = "setSecondsOnFire(I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$rejectCubeLavaIgnition(int seconds, CallbackInfo ci) {
        Entity entity = (Entity)(Object)this;
        if (seconds > 0 && glacier$isCubeTouchingLava(entity)) {
            entity.clearFire();
            ci.cancel();
        }
    }

    @Inject(
            method = "isOnFire()Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$hideCubeLavaFire(CallbackInfoReturnable<Boolean> cir) {
        Entity entity = (Entity)(Object)this;
        if (glacier$isCubeTouchingLava(entity)) {
            entity.clearFire();
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean glacier$isCubeTouchingLava(Entity entity) {
        if (!(entity instanceof Cube)) return false;
        Cube cube = (Cube)entity;
        return cube.isInLava() || CubeFluidContact.isTouchingLava(cube);
    }
}
