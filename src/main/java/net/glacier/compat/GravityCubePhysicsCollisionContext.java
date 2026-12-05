package net.glacier.compat;

import net.minecraft.entity.Entity;
import net.minecraft.world.IBlockReader;

/**
 * Exposes the entity currently being solved by Gravity Mod's optional CubePhysics step.
 *
 * Glacier uses this only to let authored blocks provide a rigid-body-friendly collision
 * manifold without changing their normal vanilla/PortalMod collision shape. The context is
 * thread-local because block collision queries happen synchronously inside CubePhysics#step.
 */
public final class GravityCubePhysicsCollisionContext {
    private static final ThreadLocal<Entity> ACTIVE_CUBE = new ThreadLocal<>();

    private GravityCubePhysicsCollisionContext() {}

    public static void enter(Entity cube) {
        if (cube != null) {
            ACTIVE_CUBE.set(cube);
        }
    }

    public static void exit(Entity cube) {
        if (ACTIVE_CUBE.get() == cube) {
            ACTIVE_CUBE.remove();
        }
    }

    public static Entity getActiveCube(IBlockReader world) {
        Entity cube = ACTIVE_CUBE.get();
        if (cube == null) {
            return null;
        }
        if (world != null && cube.level != world) {
            return null;
        }
        return cube;
    }
}
