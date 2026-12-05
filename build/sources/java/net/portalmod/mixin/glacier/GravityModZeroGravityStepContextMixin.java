package net.portalmod.mixin.glacier;

import net.glacier.compat.GravityCubePhysicsCollisionContext;
import net.glacier.compat.ZeroGravityLinearMotionBridge;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;

/**
 * Marks Gravity Mod's exact rigid-body step for Glacier compatibility.
 * ZeroGravityLinearMotionBridge only claims matching zero-gravity ticks; the separate collision
 * context is active for every CubePhysics step so authored blocks can expose a stable rigid-body
 * contact manifold without changing their ordinary collision shape.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubePhysics", remap = false)
public abstract class GravityModZeroGravityStepContextMixin {
    @Dynamic("Gravity Mod CubePhysics#step")
    @Inject(method = "step", at = @At("HEAD"), require = 0, remap = false)
    private static void glacier$enterZeroGravityRigidStep(
            Entity cube,
            Vector3d movement,
            EnumGravityDirection direction,
            CallbackInfoReturnable<Vector3d> cir) {
        GravityCubePhysicsCollisionContext.enter(cube);
        ZeroGravityLinearMotionBridge.enterRigidStep(cube);
    }

    @Dynamic("Gravity Mod CubePhysics#step")
    @Inject(method = "step", at = @At("RETURN"), require = 0, remap = false)
    private static void glacier$leaveZeroGravityRigidStep(
            Entity cube,
            Vector3d movement,
            EnumGravityDirection direction,
            CallbackInfoReturnable<Vector3d> cir) {
        ZeroGravityLinearMotionBridge.exitRigidStep(cube);
        GravityCubePhysicsCollisionContext.exit(cube);
    }
}
