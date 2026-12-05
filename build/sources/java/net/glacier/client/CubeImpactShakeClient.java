package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.GlacierConfig;
import net.glacier.common.CubePhysicalProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cube.Cube;

/** Client-only camera impulse produced by heavy Cube landings. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class CubeImpactShakeClient {
    private static float amplitudeDegrees;
    private static int ticksRemaining;
    private static int totalTicks;
    private static long phaseSeed;

    private CubeImpactShakeClient() {
    }

    public static void trigger(Cube cube, double fallDistance, double fallSpeed) {
        if (GlacierConfig.DISABLE_CUBE_SCREEN_SHAKE.get()) {
            clearShake();
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        PlayerEntity player = minecraft.player;
        if (cube == null || player == null || cube.level != player.level) {
            return;
        }

        if (!CubePhysicalProperties.isMaximumWeight(cube)) {
            return;
        }

        // Weight is designated independently from size.
        double impactScale = Math.cbrt(CubePhysicalProperties.getWeight(cube));
        double effectiveDrop = Math.max(0.0D, fallDistance - 0.75D)
                + Math.max(0.0D, -fallSpeed) * 2.0D;
        if (effectiveDrop <= 0.20D) {
            return;
        }

        double radius = Math.min(32.0D, 5.0D + impactScale * 4.0D + effectiveDrop * 0.45D);
        double distance = player.position().distanceTo(cube.position());
        if (distance >= radius) {
            return;
        }

        double attenuation = 1.0D - distance / radius;
        attenuation *= attenuation;

        // Configured weight controls the feel.
        float impactAmplitude = (float)Math.min(
                7.0D,
                effectiveDrop * impactScale * 0.105D * attenuation
        );
        if (impactAmplitude < 0.04F) {
            return;
        }

        int impactTicks = Math.max(3, Math.min(14,
                3 + (int)Math.ceil(effectiveDrop * 0.45D + impactScale)));
        if (impactAmplitude >= amplitudeDegrees) {
            amplitudeDegrees = impactAmplitude;
            totalTicks = impactTicks;
            ticksRemaining = impactTicks;
            phaseSeed = cube.getId() * 31L + cube.level.getGameTime();
        } else {
            // Nearby simultaneous impacts may extend, but never multiply, shake.
            ticksRemaining = Math.max(ticksRemaining, impactTicks / 2);
            totalTicks = Math.max(totalTicks, ticksRemaining);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (GlacierConfig.DISABLE_CUBE_SCREEN_SHAKE.get()) {
            clearShake();
            return;
        }
        if (ticksRemaining <= 0) {
            return;
        }
        ticksRemaining--;
        if (ticksRemaining <= 0) {
            amplitudeDegrees = 0.0F;
            totalTicks = 0;
        }
    }

    private static void clearShake() {
        amplitudeDegrees = 0.0F;
        ticksRemaining = 0;
        totalTicks = 0;
        phaseSeed = 0L;
    }

    @SubscribeEvent
    public static void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        if (GlacierConfig.DISABLE_CUBE_SCREEN_SHAKE.get()) {
            clearShake();
            return;
        }
        if (ticksRemaining <= 0 || totalTicks <= 0 || amplitudeDegrees <= 0.0F) {
            return;
        }

        float envelope = (float)ticksRemaining / (float)totalTicks;
        envelope *= envelope;
        double time = (totalTicks - ticksRemaining) + Minecraft.getInstance().getFrameTime();
        double phase = phaseSeed * 0.017453292519943295D;
        float amount = amplitudeDegrees * envelope;

        event.setPitch(event.getPitch() + (float)Math.sin(time * 2.65D + phase) * amount * 0.55F);
        event.setYaw(event.getYaw() + (float)Math.cos(time * 2.10D + phase * 0.7D) * amount * 0.35F);
        event.setRoll(event.getRoll() + (float)Math.sin(time * 3.15D + phase * 1.3D) * amount * 0.80F);
    }
}
