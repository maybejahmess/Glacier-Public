package net.glacier.client;

import net.glacier.Glacier;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cube.Cube;

/** Keeps cube render interpolation on the shortest angular path across the 180/180 boundary. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class CubeRotationWrapClientHandler {
    private CubeRotationWrapClientHandler() {
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof Cube)) {
                continue;
            }

            // Normalize pitch, yaw, body yaw, and head yaw.
            CubeRotationInterpolation.normalizePreviousRotations(entity);
        }
    }
    /** Run again immediately before LivingRenderer consumes the rotation fields. */
    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof Cube) {
            CubeRotationInterpolation.normalizePreviousRotations(event.getEntity());
        }
    }

}
