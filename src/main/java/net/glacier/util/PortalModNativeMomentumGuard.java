package net.glacier.util;

import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.sorted.faithplate.Flingable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps Glacier's synthetic player/cube collision and moving-platform helpers out of
 * PortalMod's native launch/portal ballistic movement path.
 *
 * This class NEVER writes player velocity.  It is only an ownership gate: while
 * PortalMod is actively flinging a player (Faith Plate or portal fling), or for a few
 * ticks immediately after an explicit Portal/Faith-Plate launch, PortalMod/vanilla owns
 * player movement and Glacier's model-cube recovery/carry helpers must stand down.
 */
public final class PortalModNativeMomentumGuard {
    private static final int EXPLICIT_GUARD_TICKS = 4;
    private static final Map<PlayerEntity, Integer> GUARDED_UNTIL_TICK =
            Collections.synchronizedMap(new WeakHashMap<>());

    private PortalModNativeMomentumGuard() {
    }

    public static void mark(PlayerEntity player) {
        if (player == null) return;
        GUARDED_UNTIL_TICK.put(player, player.tickCount + EXPLICIT_GUARD_TICKS);
    }

    public static boolean isProtected(PlayerEntity player) {
        if (player == null) return false;

        // PortalMod itself uses Flingable for Faith-Plate and portal-launched living
        // entities.  Respect that state for the entire native ballistic flight rather
        // than guessing a velocity threshold in Glacier.
        if (player instanceof Flingable && ((Flingable) player).isFlinging()) {
            return true;
        }

        Integer until = GUARDED_UNTIL_TICK.get(player);
        if (until == null) return false;
        if (player.tickCount <= until) return true;

        GUARDED_UNTIL_TICK.remove(player);
        return false;
    }

    public static void clear(PlayerEntity player) {
        if (player != null) GUARDED_UNTIL_TICK.remove(player);
    }
}
