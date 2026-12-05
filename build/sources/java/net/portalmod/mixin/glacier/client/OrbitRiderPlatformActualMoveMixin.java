package net.portalmod.mixin.glacier.client;

import net.glacier.client.OrbitRiderClientController;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the real client movement of a Cube across its own tick and lets the DOWN/DOWN Orbit rider consume that exact completed delta immediately. */
@Mixin(value = Cube.class, priority = 2300)
public abstract class OrbitRiderPlatformActualMoveMixin {
    @Unique
    private Vector3d glacier$positionBeforeOrbitRiderTick;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void glacier$capturePositionBeforeTrackedCubeTick(CallbackInfo ci) {
        Entity cube = (Entity)(Object)this;
        if (!cube.level.isClientSide
                || !OrbitRiderClientController.shouldCapturePlatformClientTick(cube)) {
            glacier$positionBeforeOrbitRiderTick = null;
            return;
        }
        glacier$positionBeforeOrbitRiderTick = cube.position();
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void glacier$carryRiderAfterTrackedCubeTick(CallbackInfo ci) {
        Vector3d before = glacier$positionBeforeOrbitRiderTick;
        glacier$positionBeforeOrbitRiderTick = null;
        if (before == null) {
            return;
        }

        OrbitRiderClientController.afterPlatformClientTick(
                (Entity)(Object)this, before);
    }
}
