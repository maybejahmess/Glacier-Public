package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.CubeHeadCollisionPoseContext;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.ICollisionReader;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Filters model-replaced Cube entity AABBs at the interface method Gravity Mod actually invokes. */
@Mixin(ICollisionReader.class)
public abstract class PortalModCollisionReaderCubeFilterMixin {
    private static final double QUERY_EPSILON = 1.0E-7D;
    private static final double SHAPE_EPSILON = 1.0E-6D;

    @Inject(
            method = "getEntityCollisions(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/stream/Stream;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void glacier$removeModelCubeEntityAabbs(
            Entity movingEntity,
            AxisAlignedBB queryBox,
            Predicate<Entity> predicate,
            CallbackInfoReturnable<Stream<VoxelShape>> cir) {
        if (movingEntity == null || queryBox == null || movingEntity.level == null) {
            return;
        }

        /* A configured No Collide entity must not collide with other entities through its own movement either. */
        if (CubeLockdown.hasNoEntityCollision(movingEntity)) {
            cir.setReturnValue(Stream.empty());
            return;
        }

        List<AxisAlignedBB> suppressedBoxes = new ArrayList<>();
        List<AxisAlignedBB> passThroughBoxes = new ArrayList<>();

        // Gravity Mod calls ICollisionReader#getEntityCollisions directly for its rigid
        // CubePhysics step. The generic World-stream filter is not guaranteed to sit on
        // that exact invocation path, so suppress the Water/Wire-Mesh pair HERE as well.
        // This is the authoritative entity-collision stream and therefore overlap matching
        // is safe: any returned entity shape overlapping the known partner belongs to the
        // pair that intentionally passes through one another.
        if (movingEntity instanceof WaterCube || movingEntity instanceof WireMeshCube) {
            final boolean movingWater = movingEntity instanceof WaterCube;
            for (Entity candidate : movingEntity.level.getEntities(
                    movingEntity,
                    queryBox.inflate(QUERY_EPSILON),
                    other -> (predicate == null || predicate.test(other))
                            && other.isAlive()
                            && (movingWater ? other instanceof WireMeshCube : other instanceof WaterCube))) {
                passThroughBoxes.add(candidate.getBoundingBox());
                // This query only admits WaterCube/WireMeshCube partners and both are
                // Cube subclasses, but getEntities() exposes them as Entity. Cast only
                // after the runtime type guard so the model-physics bounds helper gets
                // the Cube type it requires.
                if (candidate instanceof Cube) {
                    AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds((Cube)candidate);
                    if (physical != null) passThroughBoxes.add(physical);
                }
            }
        }
        for (Entity candidate : movingEntity.level.getEntities(
                movingEntity,
                queryBox.inflate(QUERY_EPSILON),
                other -> (predicate == null || predicate.test(other))
                        && other.isAlive()
                        && CubeLockdown.isCommandElement(other)
                        && CubeLockdown.hasNoEntityCollision(other))) {
            suppressedBoxes.add(candidate.getBoundingBox());
        }

        if (!(movingEntity instanceof PlayerEntity)) {
            glacier$applySuppressedBoxes(cir, suppressedBoxes, passThroughBoxes);
            return;
        }

        PlayerEntity player = (PlayerEntity)movingEntity;

        // Held and just-released PortalMod cubes must not become support for their own
        // holder while doCubeHopping=false. Gravity Mod queries this interface directly;
        // without the recent-drop half, releasing a cube under your feet can immediately
        // resolve the player upward onto the cube even though held collision was suppressed.
        for (Entity candidate : movingEntity.level.getEntities(
                movingEntity,
                queryBox.inflate(QUERY_EPSILON),
                other -> (predicate == null || predicate.test(other))
                        && other instanceof Cube
                        && other.isAlive()
                        && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(player, (Cube)other))) {
            suppressedBoxes.add(candidate.getBoundingBox());
        }

        /* cubeHeadCollision=true must preserve the player's standing-height volume. */
        if (CubeHeadCollisionPoseContext.isActive(player)) {
            for (Entity candidate : movingEntity.level.getEntities(
                    movingEntity,
                    queryBox.inflate(0.02D),
                    other -> (predicate == null || predicate.test(other))
                            && ModelCubeCollisionResolver
                            .isCubeHeadPoseCollisionCandidate(player, other, queryBox))) {
                suppressedBoxes.add(candidate.getBoundingBox());
            }
        }

        /* During the exact alternate-gravity player movement, remove broad model-Cube AABBs so Gravity Mod sees the OBB-clipped result rather. */
        if (GravityModCompat.isNonDownGravity(movingEntity)
                && ModelCubeCollisionResolver.isExclusivePlayerMovement(movingEntity)) {
            Entity suppressedPlatform = OrbitRiderCarryCollisionContext
                    .getSuppressedPlatform(player);
            for (Entity candidate : movingEntity.level.getEntities(
                    movingEntity,
                    queryBox.inflate(QUERY_EPSILON),
                    other -> (predicate == null || predicate.test(other))
                            && other instanceof Cube
                            && other.isAlive()
                            && (other == suppressedPlatform
                            || CubeLockdown.hasNoEntityCollision(other)
                            || ModelCubeCollisionProfiles.getProfile((Cube)other) != null))) {
                suppressedBoxes.add(candidate.getBoundingBox());
            }
        }

        glacier$applySuppressedBoxes(cir, suppressedBoxes, passThroughBoxes);
    }

    private static void glacier$applySuppressedBoxes(
            CallbackInfoReturnable<Stream<VoxelShape>> cir,
            List<AxisAlignedBB> suppressedBoxes,
            List<AxisAlignedBB> passThroughBoxes) {
        if (suppressedBoxes.isEmpty() && passThroughBoxes.isEmpty()) return;

        Stream<VoxelShape> original = cir.getReturnValue();
        if (original == null) return;

        cir.setReturnValue(original.filter(shape -> {
            if (shape == null || shape.isEmpty()) return true;
            AxisAlignedBB bounds = shape.bounds();
            for (AxisAlignedBB box : suppressedBoxes) {
                if (glacier$matches(bounds, box)) return false;
            }
            for (AxisAlignedBB box : passThroughBoxes) {
                if (glacier$matches(bounds, box)
                        || bounds.inflate(SHAPE_EPSILON).intersects(box)) return false;
            }
            return true;
        }));
    }

    private static boolean glacier$matches(AxisAlignedBB first,
                                            AxisAlignedBB second) {
        return Math.abs(first.minX - second.minX) <= SHAPE_EPSILON
                && Math.abs(first.minY - second.minY) <= SHAPE_EPSILON
                && Math.abs(first.minZ - second.minZ) <= SHAPE_EPSILON
                && Math.abs(first.maxX - second.maxX) <= SHAPE_EPSILON
                && Math.abs(first.maxY - second.maxY) <= SHAPE_EPSILON
                && Math.abs(first.maxZ - second.maxZ) <= SHAPE_EPSILON;
    }
}
