package net.glacier.common.sorted.cube;

import net.glacier.Glacier;
import net.glacier.GlacierConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.RedirectionCube;

/** Fixes PortalMod cube yaw desync when cubes are dropped from player hands. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CubeDropRotationFixEventHandler {
    private CubeDropRotationFixEventHandler() {
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (!GlacierConfig.portalModCubeDropFixesEnabled()) {
            return;
        }

        if (event.isMounting()) {
            return;
        }

        Entity mounting = event.getEntityMounting();
        Entity vehicle = event.getEntityBeingMounted();

        if (!(mounting instanceof Cube) || !(vehicle instanceof PlayerEntity)) {
            return;
        }

        /* Do not recalculate from the player's current head yaw here. */
        syncDroppedCubeRotation((Cube) mounting);
    }

    private static void syncDroppedCubeRotation(Cube cube) {
        float yaw = Float.isFinite(cube.yBodyRot) ? cube.yBodyRot : cube.yRot;

        cube.yRot = yaw;
        cube.yRotO = yaw;
        cube.yBodyRot = yaw;
        cube.yBodyRotO = yaw;
        cube.yHeadRot = yaw;
        cube.yHeadRotO = yaw;
        cube.hasImpulse = true;

        if (cube instanceof RedirectionCube) {
            ((RedirectionCube) cube).syncDroppedLaserRotationToVisual();
            return;
        }

        if (cube instanceof CopyCubeBase) {
            ((CopyCubeBase) cube).syncDroppedLaserRotationToVisual();
        }
    }
}
