package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.common.OrbitRiderPoseCollisionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalCollisionContext;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Filters collision-command bodies only from Minecraft's physical collision streams. */
@Mixin(World.class)
public abstract class PortalModWorldCubeCollisionQueryMixin {
    /** Removes the exact DOWN-gravity Orbit platform from PortalMod's artificial cube-support query only during a forced carry or crouch pose-fit check. */
    @Inject(
            method = "getEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void glacier$suppressOrbitPlatformInExplicitContext(
            Entity excludedEntity,
            AxisAlignedBB queryBox,
            Predicate<? super Entity> predicate,
            CallbackInfoReturnable<List<Entity>> cir) {
        Entity movingEntity = PortalCollisionContext.currentEntity();
        World world = (World)(Object)this;
        if (!(movingEntity instanceof PlayerEntity) || movingEntity.level != world) return;
        List<Entity> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) return;

        PlayerEntity player = (PlayerEntity)movingEntity;
        // Avoid reflective GravityMod capability queries on *every* World#getEntities
        // call. They matter only when an Orbit carry/pose scope is actually active.
        Entity platform = OrbitRiderCarryCollisionContext.getSuppressedPlatform(player);
        if (platform == null) platform = OrbitRiderPoseCollisionContext.getSuppressedPlatform(player);
        if (platform != null && (PortalModNativeMomentumGuard.isProtected(player)
                || GravityModCompat.isNonDownGravity(player)
                || GravityModCompat.isNonDownGravity(platform))) platform = null;

        /* PortalMod's DOWN-gravity EntityMixin creates its artificial Cube floor directly from this World#getEntities result. */
        List<Entity> filtered = new ArrayList<>(original.size());
        boolean changed = false;
        for (Entity candidate : original) {
            boolean removeCollisionTaggedCube = candidate instanceof Cube
                    && CubeLockdown.hasNoEntityCollision(candidate);
            boolean removeCubeHopPair = candidate instanceof Cube
                    && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(
                    player, (Cube)candidate);
            boolean removeExplicitOrbitPlatform = candidate == platform;
            if (removeCollisionTaggedCube || removeCubeHopPair || removeExplicitOrbitPlatform) {
                changed = true;
                continue;
            }
            filtered.add(candidate);
        }
        if (changed) {
            cir.setReturnValue(filtered);
        }
    }

    /* Non-DOWN model-cube replacement is not injected into World#getEntityCollisions here. */

    /** Gravity Mod replaces PlayerEntity#maybeBackOffFromEdge for non-DOWN directions and calls World#noCollision directly. */
    @Inject(
            method = "noCollision(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;)Z",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private void glacier$includeOrbitPlatformInAlternateGravityNoCollision(
            Entity entity,
            AxisAlignedBB queryBox,
            CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())
                || !(entity instanceof PlayerEntity)
                || queryBox == null
                || !GravityModCompat.isNonDownGravity(entity)) {
            return;
        }

        PlayerEntity player = (PlayerEntity)entity;
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            return;
        }
        Entity platform = OrbitRiderSupportTracker.getSupportedPlatform(player);
        if (platform == null
                || platform.level != (World)(Object)this
                || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            return;
        }

        if (OrbitRiderPoseCollisionContext.getSuppressedPlatform(player) == platform
                || OrbitRiderCarryCollisionContext.getSuppressedPlatform(player) == platform) {
            return;
        }

        if (platform.getBoundingBox().intersects(queryBox.inflate(1.0E-7D))) {
            cir.setReturnValue(false);
        }
    }

}
