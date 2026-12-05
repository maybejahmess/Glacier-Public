package net.portalmod.mixin.glacier.client;

import net.glacier.client.OrbitRiderClientController;
import net.glacier.client.SendificatorFadeClient;
import net.minecraft.client.network.play.ClientPlayNetHandler;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Applies Orbit rider pre-carry only at the two client packet handlers that update an already-existing entity. */
@Mixin(ClientPlayNetHandler.class)
public abstract class OrbitRiderPlatformPacketPreMoveMixin {
    @Redirect(
            method = "handleMoveEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/Entity;lerpTo(DDDFFIZ)V"
            ),
            require = 1
    )
    private void glacier$preCarryBeforeRelativePlatformLerp(
            Entity entity,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            int lerpSteps,
            boolean teleport) {
        if (SendificatorFadeClient.shouldSnapMovement(entity)) {
            SendificatorFadeClient.snapMovement(entity, x, y, z, yaw, pitch);
            return;
        }
        glacier$preCarry(entity, x, y, z, lerpSteps);
        entity.lerpTo(x, y, z, yaw, pitch, lerpSteps, teleport);
    }

    @Redirect(
            method = "handleTeleportEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/Entity;lerpTo(DDDFFIZ)V"
            ),
            require = 1
    )
    private void glacier$preCarryBeforeTeleportPlatformLerp(
            Entity entity,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            int lerpSteps,
            boolean teleport) {
        if (SendificatorFadeClient.shouldSnapMovement(entity)) {
            SendificatorFadeClient.snapMovement(entity, x, y, z, yaw, pitch);
            return;
        }
        glacier$preCarry(entity, x, y, z, lerpSteps);
        entity.lerpTo(x, y, z, yaw, pitch, lerpSteps, teleport);
    }

    private static void glacier$preCarry(Entity entity,
                                         double x,
                                         double y,
                                         double z,
                                         int lerpSteps) {
        if (!(entity instanceof Cube)) {
            return;
        }

        OrbitRiderClientController.beforePlatformLerpStep(
                entity,
                new Vector3d(x, y, z),
                lerpSteps);
    }
}
