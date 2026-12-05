package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gravity Mod's CubeRigidBody owns tangential damping through CubePhysics#frictionOf.
 * Undoing that damping after CubePhysics#step was too late: the solver could already put
 * the body to sleep and zero both movement and solved velocity. Make a configured Glacier
 * Frictionless cube truly frictionless at the contact-material source instead.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubePhysics", remap = false)
public abstract class GravityModFrictionlessCubePhysicsMixin {
    @Dynamic("Gravity Mod CubePhysics#frictionOf")
    @Inject(method = "frictionOf", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void glacier$zeroRigidBodySurfaceFriction(
            BlockState state,
            World level,
            BlockPos pos,
            Entity cube,
            CallbackInfoReturnable<Double> cir) {
        if (cube == null || !cube.isAlive()
                || !IcePickConfig.isFrictionless(cube)
                || CubeLockdown.isPositionLocked(cube)
                || CubeLockdown.hasNoEntityCollision(cube)
                || cube.isPassenger()) {
            return;
        }

        // CubeRigidBody uses this value directly as the Coulomb-friction coefficient.
        // Returning zero here preserves normal impulses/collision blocking while removing
        // only the tangent impulse that was stopping Frictionless cubes.
        cir.setReturnValue(0.0D);
    }
}
