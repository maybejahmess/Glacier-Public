package net.portalmod.mixin.glacier;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes Minecraft's collision-clipping calculation without moving the entity. */
@Mixin(Entity.class)
public interface EntityCollisionInvoker {
    @Invoker("collide")
    Vector3d glacier$clipMovementAgainstCollisions(Vector3d requestedMovement);
}
