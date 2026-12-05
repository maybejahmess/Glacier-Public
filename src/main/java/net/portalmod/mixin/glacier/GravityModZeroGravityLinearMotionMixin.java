package net.portalmod.mixin.glacier;

import net.glacier.compat.ZeroGravityLinearMotionBridge;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Substitutes Glacier's preserved no-drag linear motion at Gravity Mod's rigid-body input boundary.
 * Gravity Mod still owns contacts, impulses, bouncing, angular velocity and orientation.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubeRigidBody", remap = false)
public abstract class GravityModZeroGravityLinearMotionMixin {
    @Dynamic("Gravity Mod CubeRigidBody#step")
    @Redirect(
            method = "step",
            at = @At(
                    value = "INVOKE",
                    target = "Luk/co/mysterymayhem/gravitymod/util/CubeRigidBody;sanitise(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;"
            ),
            require = 0,
            remap = false
    )
    private Vector3d glacier$keepZeroGravityLinearFlight(Vector3d movement) {
        return ZeroGravityLinearMotionBridge.rigidStepMovement(movement);
    }
}
