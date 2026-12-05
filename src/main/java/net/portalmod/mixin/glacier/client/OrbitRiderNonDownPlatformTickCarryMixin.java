package net.portalmod.mixin.glacier.client;

import net.glacier.client.OrbitRiderClientController;
import net.glacier.common.OrbitRiderPushSuppressionContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves only non-DOWN/mixed-gravity Orbit riders at the authorized Cube's real client-tick boundary. */
@Mixin(value = Cube.class, priority = 2290)
public abstract class OrbitRiderNonDownPlatformTickCarryMixin {
    @Unique
    private Vector3d glacier$nonDownPositionBeforeTick;

    @Unique
    private Vector3d glacier$nonDownPreCarriedMovement = Vector3d.ZERO;

    @Unique
    private boolean glacier$nonDownPushSuppressionActive;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$preCarryNonDownRiderAtRealCubeTick(CallbackInfo ci) {
        Entity cube = (Entity)(Object)this;
        glacier$nonDownPushSuppressionActive = false;
        if (!cube.level.isClientSide
                || !OrbitRiderClientController.shouldCaptureNonDownPlatformClientTick(cube)) {
            glacier$nonDownPositionBeforeTick = null;
            glacier$nonDownPreCarriedMovement = Vector3d.ZERO;
            return;
        }

        ClientPlayerEntity rider = Minecraft.getInstance().player;
        if (rider != null && rider.level == cube.level) {
            OrbitRiderPushSuppressionContext.enter(rider, cube);
            glacier$nonDownPushSuppressionActive = true;
        }

        glacier$nonDownPositionBeforeTick = cube.position();
        glacier$nonDownPreCarriedMovement =
                OrbitRiderClientController.beforeNonDownPlatformClientTick(cube);
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$reconcileNonDownRiderAfterRealCubeTick(CallbackInfo ci) {
        Entity cube = (Entity)(Object)this;
        Vector3d before = glacier$nonDownPositionBeforeTick;
        Vector3d preCarried = glacier$nonDownPreCarriedMovement;
        glacier$nonDownPositionBeforeTick = null;
        glacier$nonDownPreCarriedMovement = Vector3d.ZERO;
        try {
            if (before != null) {
                OrbitRiderClientController.afterNonDownPlatformClientTick(
                        cube, before, preCarried);
            }
        } finally {
            if (glacier$nonDownPushSuppressionActive) {
                OrbitRiderPushSuppressionContext.exit(cube);
                glacier$nonDownPushSuppressionActive = false;
            }
        }
    }
}
