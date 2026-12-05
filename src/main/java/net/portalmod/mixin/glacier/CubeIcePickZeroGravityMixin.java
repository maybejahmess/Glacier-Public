package net.portalmod.mixin.glacier;

import net.glacier.common.CubeBuoyancyState;
import net.glacier.compat.ZeroGravityLinearMotionBridge;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.glacier.util.PortalGunThrowState;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.SpaceCube;
import net.portalmod.common.sorted.portal.ITeleportable2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies Space-Cube-style zero gravity and no-air-drag to tagged Cubes. */
@Mixin(Cube.class)
public abstract class CubeIcePickZeroGravityMixin {
    @Unique private Vector3d glacier$zeroGravityPreTickMotion = Vector3d.ZERO;
    @Unique private boolean glacier$zeroGravityTickActive;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$prepareZeroGravity(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        boolean nativeSpacePhysics = cube instanceof SpaceCube
                && ((SpaceCube)cube).hasNativeSpaceCubePhysics();
        this.glacier$zeroGravityTickActive = IcePickConfig.isZeroGravity(cube)
                && !nativeSpacePhysics;
        if (!this.glacier$zeroGravityTickActive) {
            // Native Space/Orbit tick code consumes the same short-lived throw state after Cube#tick returns.
            if (!nativeSpacePhysics) PortalGunThrowState.clear(cube);
            return;
        }

        this.glacier$zeroGravityPreTickMotion = ZeroGravityInertiaState.prepare(cube, cube.getDeltaMovement());
        if (!this.glacier$zeroGravityPreTickMotion.equals(cube.getDeltaMovement())) {
            cube.setDeltaMovement(this.glacier$zeroGravityPreTickMotion);
        }
        cube.setOnGround(false);
        ZeroGravityLinearMotionBridge.begin(cube, this.glacier$zeroGravityPreTickMotion);
        IcePickConfig.enforceZeroGravityPhysics(cube);
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$finishZeroGravity(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (this.glacier$zeroGravityTickActive) {
            ZeroGravityLinearMotionBridge.end(cube);
        }
        if (!this.glacier$zeroGravityTickActive || !IcePickConfig.isZeroGravity(cube)) return;

        IcePickConfig.enforceZeroGravityPhysics(cube);

        // The buoyancy mixin owns the post-tick velocity while a selected fluid is touching the Cube.
        if (cube instanceof CubeBuoyancyState
                && ((CubeBuoyancyState)cube).glacier$isBuoyancyActiveThisTick()) {
            ZeroGravityInertiaState.commit(cube, cube.getDeltaMovement());
            cube.hasImpulse = true;
            return;
        }

        if (cube.isFizzling() || cube.isPassenger() || CubeLockdown.isPositionLocked(cube)) {
            ZeroGravityInertiaState.clear(cube);
            return;
        }

        Vector3d postTickMotion = cube.getDeltaMovement();
        if (PortalGunThrowState.applyFreshMotion(cube, postTickMotion)) {
            ZeroGravityInertiaState.commit(cube, cube.getDeltaMovement());
        } else if (((ITeleportable2)cube).hasJustUsedPortal()) {
            // PortalMod has already transformed the velocity into the exit frame.
            cube.setDeltaMovement(postTickMotion);
            ZeroGravityInertiaState.commit(cube, postTickMotion);
        } else if (cube.horizontalCollision || cube.verticalCollision) {
            // Collision removes only the blocked component.
            cube.setDeltaMovement(PortalGunThrowState.resolvePersistentMotion(
                    cube, this.glacier$zeroGravityPreTickMotion, postTickMotion));
            ZeroGravityInertiaState.commit(cube, cube.getDeltaMovement());
        } else {
            cube.setDeltaMovement(this.glacier$zeroGravityPreTickMotion);
            ZeroGravityInertiaState.commit(cube, this.glacier$zeroGravityPreTickMotion);
        }
        cube.hasImpulse = true;
    }
}
