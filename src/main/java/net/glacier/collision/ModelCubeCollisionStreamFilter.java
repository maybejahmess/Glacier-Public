package net.glacier.collision;

import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Removes only the legacy broad entity AABBs for Cubes whose physical collision is already owned by Glacier's exact model OBB sweep. */
public final class ModelCubeCollisionStreamFilter {
    private static final double QUERY_EPSILON = 1.0E-7D;
    private static final double SHAPE_EPSILON = 1.0E-6D;

    private ModelCubeCollisionStreamFilter() {
    }

    public static Stream<VoxelShape> filter(World level,
                                             Entity movingEntity,
                                             AxisAlignedBB queryBox,
                                             Predicate<Entity> predicate,
                                             Stream<VoxelShape> original) {
        if (original == null || level == null || movingEntity == null || queryBox == null) {
            return original;
        }

        // Gravity Mod performs its own relative entity-collision stream for rigid
        // cubes. Water/Wire-Mesh is intentionally non-colliding, so remove that
        // legacy broad AABB here too instead of letting Gravity Mod reintroduce a
        // collision after Glacier's normal cube filters already removed it.
        if (movingEntity instanceof WaterCube || movingEntity instanceof WireMeshCube) {
            final boolean waterMoving = movingEntity instanceof WaterCube;
            List<AxisAlignedBB> passThroughBoxes = new ArrayList<>();
            for (Entity candidate : level.getEntities(movingEntity, queryBox.inflate(QUERY_EPSILON),
                    other -> other != null && other.isAlive()
                            && (waterMoving ? other instanceof WireMeshCube : other instanceof WaterCube))) {
                passThroughBoxes.add(candidate.getBoundingBox());
            }
            if (!passThroughBoxes.isEmpty()) {
                original = original.filter(shape -> {
                    if (shape == null || shape.isEmpty()) return true;
                    AxisAlignedBB bounds = shape.bounds();
                    for (AxisAlignedBB passBox : passThroughBoxes) {
                        // Gravity Mod can emit a rotated/expanded rigid-body entity shape rather
                        // than the exact legacy entity AABB. This stream is entity-collision-only,
                        // so any shape overlapping the known Water/Wire-Mesh partner belongs to
                        // the pair we intentionally remove.
                        if (matches(bounds, passBox) || bounds.inflate(SHAPE_EPSILON).intersects(passBox)) return false;
                    }
                    return true;
                });
            }
        }

        if (!(movingEntity instanceof PlayerEntity)) {
            return original;
        }

        PlayerEntity player = (PlayerEntity)movingEntity;
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            // During PortalMod ballistic movement, keep the original broad Cube collision
            // stream and let PortalMod/vanilla own the complete movement solve.
            return original;
        }

        boolean exclusiveModelMovement = true;
        Entity carrySuppressedPlatform = OrbitRiderCarryCollisionContext
                .getSuppressedPlatform(player);
        List<AxisAlignedBB> suppressedBoxes = new ArrayList<>();
        for (Entity candidate : level.getEntities(
                movingEntity,
                queryBox.inflate(QUERY_EPSILON),
                other -> (predicate == null || predicate.test(other))
                        && other instanceof Cube
                        && other.isAlive()
                        && (other == carrySuppressedPlatform
                        || CubeLockdown.hasNoEntityCollision(other)
                        || ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(player, (Cube)other)
                        || (exclusiveModelMovement
                        && ModelCubeCollisionProfiles.usesModelCollision(other))))) {
            suppressedBoxes.add(candidate.getBoundingBox());
        }

        if (suppressedBoxes.isEmpty()) {
            return original;
        }

        return original.filter(shape -> {
            if (shape == null || shape.isEmpty()) {
                return true;
            }
            AxisAlignedBB bounds = shape.bounds();
            for (AxisAlignedBB cubeBox : suppressedBoxes) {
                if (matches(bounds, cubeBox)) {
                    return false;
                }
            }
            return true;
        });
    }

    private static boolean matches(AxisAlignedBB first,
                                   AxisAlignedBB second) {
        return first != null
                && second != null
                && Math.abs(first.minX - second.minX) <= SHAPE_EPSILON
                && Math.abs(first.minY - second.minY) <= SHAPE_EPSILON
                && Math.abs(first.minZ - second.minZ) <= SHAPE_EPSILON
                && Math.abs(first.maxX - second.maxX) <= SHAPE_EPSILON
                && Math.abs(first.maxY - second.maxY) <= SHAPE_EPSILON
                && Math.abs(first.maxZ - second.maxZ) <= SHAPE_EPSILON;
    }
}
