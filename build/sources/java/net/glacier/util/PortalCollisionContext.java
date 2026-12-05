package net.glacier.util;

import net.minecraft.entity.Entity;

import java.util.ArrayDeque;
import java.util.Deque;

/** Tracks the entity currently executing Entity#collide on this thread. */
public final class PortalCollisionContext {
    private static final ThreadLocal<Deque<Entity>> COLLIDING_ENTITIES =
            ThreadLocal.withInitial(ArrayDeque::new);

    private PortalCollisionContext() {
    }

    public static void enter(Entity entity) {
        if (entity != null) {
            COLLIDING_ENTITIES.get().push(entity);
        }
    }

    public static void exit(Entity entity) {
        Deque<Entity> stack = COLLIDING_ENTITIES.get();
        if (stack.isEmpty()) {
            COLLIDING_ENTITIES.remove();
            return;
        }

        if (stack.peek() == entity) {
            stack.pop();
        } else {
            stack.removeFirstOccurrence(entity);
        }

        if (stack.isEmpty()) {
            COLLIDING_ENTITIES.remove();
        }
    }

    public static Entity currentEntity() {
        Deque<Entity> stack = COLLIDING_ENTITIES.get();
        return stack.isEmpty() ? null : stack.peek();
    }
}
