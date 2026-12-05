package net.glacier.event;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.portalmod.common.sorted.cube.Cube;

/** @deprecated Source-compatibility wrapper for source trees. */
@Deprecated
public final class AdhesiveGelHandler {
    private AdhesiveGelHandler() {}

    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        CohesionGelHandler.onLivingJump(event);
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        CohesionGelHandler.onPlayerTick(event);
    }

    public static void tickCube(Cube cube) {
        CohesionGelHandler.tickCube(cube);
    }
}
