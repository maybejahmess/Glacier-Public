package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gravity Mod rigid-body integration for PortalMod's doCubeHopping gamerule.
 *
 * The native CubePhysics solver has its own dynamic-contact/rigid-body paths
 * outside PortalMod's normal player-floor, entity-push and collision streams.
 * Disabling Gravity Mod cube physics globally prevents the exploit; disable its
 * ownership for ONLY a carried Cube and that Cube's short post-release window
 * instead. This leaves the rest of Gravity Mod cube physics intact.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubePhysics", remap = false)
public abstract class GravityModCubeHoppingPhysicsMixin {
    @Dynamic("Gravity Mod CubePhysics#controls(Entity)")
    @Inject(
            method = "controls(Lnet/minecraft/entity/Entity;)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false
    )
    private static void glacier$doNotSimulateHeldOrFreshlyDroppedCube(
            Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Cube
                && ModelCubeCollisionResolver.shouldSuspendGravityCubePhysics((Cube) entity)) {
            cir.setReturnValue(false);
        }
    }
}
