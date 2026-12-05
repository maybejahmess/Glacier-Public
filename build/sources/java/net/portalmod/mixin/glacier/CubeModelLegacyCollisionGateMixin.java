package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes PortalMod's legacy cube AABB from every player physical-collision query whenever Glacier's rotated model profile is main. */
@Mixin(Cube.class)
public abstract class CubeModelLegacyCollisionGateMixin {
    @Inject(
            method = "canCollideWith(Lnet/minecraft/entity/Entity;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void glacier$hideLegacyAabbDuringModelPlayerMovement(
            Entity other,
            CallbackInfoReturnable<Boolean> cir) {
        Cube cube = (Cube)(Object)this;
        if (!(other instanceof PlayerEntity)) {
            return;
        }

        PlayerEntity player = (PlayerEntity)other;

        /* doCubeHopping=false also applies when model collision is disabled/fallen back. */
        if (ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(player, cube)) {
            cir.setReturnValue(false);
            return;
        }

        /* The explicit `collision` command is absolute player non-collision. */
        if (CubeLockdown.hasNoEntityCollision(cube)) {
            cir.setReturnValue(false);
            return;
        }

        if (ModelCubeCollisionProfiles.usesModelCollision(cube)) {
            // The model body is main for every player collision query, including stationary support/crouch probes where no movement ThreadLocal is active.
            cir.setReturnValue(false);
        }
    }
}
