package net.portalmod.mixin.glacier.client;

import net.glacier.client.CubeImpactShakeClient;
import net.glacier.compat.GravityModCompat;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the real client-side drop distance before Cube landing resets it. */
@Mixin(Cube.class)
public abstract class CubeImpactShakeMixin {
    @Unique private Vector3d glacier$impactTickStart = Vector3d.ZERO;
    @Unique private double glacier$accumulatedDropDistance;
    @Unique private float glacier$vanillaFallDistanceBeforeTick;
    @Unique private double glacier$fallSpeedBeforeTick;
    @Unique private boolean glacier$wasGroundedBeforeTick;

    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("HEAD"), require = 0, remap = false)
    private void glacier$captureCubeImpactStart(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        this.glacier$impactTickStart = cube.position();
        this.glacier$vanillaFallDistanceBeforeTick = cube.fallDistance;
        this.glacier$fallSpeedBeforeTick = cube.oldDeltaY;
        this.glacier$wasGroundedBeforeTick = cube.wasOnGround;
    }

    @Inject(method = {"tick()V", "func_70071_h_()V"}, at = @At("TAIL"), require = 0, remap = false)
    private void glacier$triggerHeavyCubeImpactShake(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (cube.level == null || !cube.level.isClientSide || cube.isPassenger() || cube.isFizzling()) {
            this.glacier$accumulatedDropDistance = 0.0D;
            return;
        }

        Vector3d worldDelta = cube.position().subtract(this.glacier$impactTickStart);
        Vector3d localDelta = GravityModCompat.worldToLocal(cube, worldDelta);
        double downwardDistance = Math.max(0.0D, -localDelta.y);
        if (!cube.isOnGround()) {
            this.glacier$accumulatedDropDistance += downwardDistance;
            return;
        }

        if (!this.glacier$wasGroundedBeforeTick) {
            double dropDistance = Math.max(
                    this.glacier$accumulatedDropDistance + downwardDistance,
                    this.glacier$vanillaFallDistanceBeforeTick
            );
            double localFallSpeed = localDelta.y < 0.0D
                    ? localDelta.y
                    : this.glacier$fallSpeedBeforeTick;
            CubeImpactShakeClient.trigger(cube, dropDistance, localFallSpeed);
        }
        this.glacier$accumulatedDropDistance = 0.0D;
    }
}
