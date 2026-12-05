package net.portalmod.mixin.glacier;

import net.glacier.util.IcePickConfig;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.portalmod.common.sorted.cube.Cube;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops Faith Plates at the final launch boundary for Cubes configured to ignore them. */
@Mixin(targets = "net.portalmod.common.sorted.faithplate.FaithPlateTileEntity", remap = false)
public abstract class FaithPlateIcePickIgnoreMixin {
    @Inject(
            method = "launchEntity(Lnet/minecraft/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private void glacier$cancelIgnoredFaithPlateLaunch(Entity entity, CallbackInfo ci) {
        if (IcePickConfig.ignoresFaithPlates(entity)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "launchEntity(Lnet/minecraft/entity/Entity;)V",
            at = @At("TAIL"),
            require = 1,
            remap = false
    )
    private void glacier$wakeModelCollisionAfterFaithPlateLaunch(Entity entity, CallbackInfo ci) {
        if (entity instanceof PlayerEntity) {
            PortalModNativeMomentumGuard.mark((PlayerEntity) entity);
        }
        if (entity instanceof Cube && !IcePickConfig.ignoresFaithPlates(entity)) {
            ModelCubeCollisionResolver.wakeAfterExternalLaunch((Cube)entity);
        }
    }
}
