package net.glacier.util;

import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;

import java.util.ArrayDeque;
import java.util.Deque;

public final class WaterCubeCollisionContext {
    private static final ThreadLocal<Deque<Entity>> ACTIVE =
            ThreadLocal.withInitial(ArrayDeque::new);

    private WaterCubeCollisionContext() {
    }

    public static void enter(Entity entity) {
        if (entity instanceof WaterCube || entity instanceof WireMeshCube) {
            ACTIVE.get().push(entity);
        }
    }

    public static void exit(Entity entity) {
        if (!(entity instanceof WaterCube) && !(entity instanceof WireMeshCube)) {
            return;
        }

        Deque<Entity> stack = ACTIVE.get();
        if (!stack.isEmpty()) {
            if (stack.peek() == entity) {
                stack.pop();
            } else {
                stack.remove(entity);
            }
        }
        if (stack.isEmpty()) {
            ACTIVE.remove();
        }
    }

    public static Entity current() {
        Deque<Entity> stack = ACTIVE.get();
        return stack.isEmpty() ? null : stack.peek();
    }
}
