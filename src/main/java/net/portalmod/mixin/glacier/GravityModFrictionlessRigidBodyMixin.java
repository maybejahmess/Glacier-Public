package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;

import java.util.List;

/**
 * Removes only Gravity Mod CubeRigidBody's tangential friction impulse for a Frictionless cube.
 * Normal/contact impulses and applyRestitution are deliberately untouched, so the cube keeps
 * Gravity Mod's normal little gravity bounce instead of being flattened by a velocity rewrite.
 */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.CubeRigidBody", remap = false)
public abstract class GravityModFrictionlessRigidBodyMixin {
    @Unique private Entity glacier$frictionlessStepCube;

    @Dynamic("Gravity Mod CubeRigidBody#step")
    @Inject(
            method = "step(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Luk/co/mysterymayhem/gravitymod/api/EnumGravityDirection;Ljava/util/List;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("HEAD"),
            require = 0,
            remap = false
    )
    private void glacier$beginFrictionlessRigidStep(
            Entity cube,
            Vector3d center,
            Vector3d movement,
            EnumGravityDirection direction,
            List<?> obstacles,
            CallbackInfoReturnable<Vector3d> cir) {
        this.glacier$frictionlessStepCube = cube != null
                && cube.isAlive()
                && IcePickConfig.isFrictionless(cube)
                && !CubeLockdown.isPositionLocked(cube)
                && !CubeLockdown.hasNoEntityCollision(cube)
                && !cube.isPassenger()
                ? cube : null;
    }

    @Dynamic("Gravity Mod CubeRigidBody#solveFriction")
    @Inject(
            method = "solveFriction",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void glacier$skipTangentialImpulse(CallbackInfo ci) {
        if (this.glacier$frictionlessStepCube != null) {
            ci.cancel();
        }
    }

    @Dynamic("Gravity Mod CubeRigidBody#step")
    @Inject(
            method = "step(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/vector/Vector3d;Lnet/minecraft/util/math/vector/Vector3d;Luk/co/mysterymayhem/gravitymod/api/EnumGravityDirection;Ljava/util/List;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At("RETURN"),
            require = 0,
            remap = false
    )
    private void glacier$endFrictionlessRigidStep(
            Entity cube,
            Vector3d center,
            Vector3d movement,
            EnumGravityDirection direction,
            List<?> obstacles,
            CallbackInfoReturnable<Vector3d> cir) {
        this.glacier$frictionlessStepCube = null;
    }
}
