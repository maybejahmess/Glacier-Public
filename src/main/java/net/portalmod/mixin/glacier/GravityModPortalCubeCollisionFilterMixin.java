package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;
import uk.co.mysterymayhem.gravitymod.util.PortalModGelHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Removes Gravity Mod's additional broad Cube support boxes when Glacier's exact model OBB sweep already owns that player's Cube contact. */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.PortalModCollisionHelper$Bridge", remap = false)
public abstract class GravityModPortalCubeCollisionFilterMixin {
    private static final double QUERY_EPSILON = 1.0E-7D;

    @Dynamic("Gravity Mod PortalModCollisionHelper.Bridge#cubesStoodOn")
    @Inject(
            method = "cubesStoodOn",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void glacier$removeModelCubeSupportAabbs(
            Entity entity,
            Vector3d moveVec,
            EnumGravityDirection direction,
            CallbackInfoReturnable<Stream<VoxelShape>> cir) {
        if (!(entity instanceof PlayerEntity)
                || !GravityModCompat.isNonDownGravity(entity)) {
            return;
        }
        if (PortalModNativeMomentumGuard.isProtected((PlayerEntity)entity)) {
            return;
        }

        /* Model-profile Cubes are always owned by Glacier's exact OBB support path. */
        AxisAlignedBB box = entity.getBoundingBox();
        AxisAlignedBB swept = box.expandTowards(moveVec);
        if (swept.getSize() < QUERY_EPSILON) {
            cir.setReturnValue(Stream.empty());
            return;
        }

        PlayerEntity player = (PlayerEntity)entity;
        Entity carrySuppressedPlatform = OrbitRiderCarryCollisionContext
                .getSuppressedPlatform(player);
        double entityFoot = glacier$relativeMin(direction, box);
        AxisAlignedBB exactQuery = swept.inflate(QUERY_EPSILON);

        List<VoxelShape> legacySupport = new ArrayList<>();
        List<Entity> candidates = entity.level.getEntities(
                entity,
                exactQuery,
                other -> other instanceof Cube
                        && other.isAlive()
                        && !other.isPassenger() // held cubes are handled only by Glacier's model path; never Gravity Mod's broad floor box
                        && other != carrySuppressedPlatform
                        && !CubeLockdown.hasNoEntityCollision(other)
                        && !ModelCubeCollisionResolver.shouldSuppressRecentDropCollision(
                        player, (Cube)other)
        );

        for (Entity candidate : candidates) {
            Cube cube = (Cube)candidate;
            if (ModelCubeCollisionProfiles.getProfile(cube) != null) {
                // Glacier's exact OBB is authoritative even during Gravity Mod's
                // stationary support probes. Re-adding the legacy broad Cube AABB here
                // makes a rotated side alternate between two incompatible surfaces.
                continue;
            }

            AxisAlignedBB cubeBox = cube.getBoundingBox();
            if (entityFoot > glacier$relativeMax(direction, cubeBox) - 0.001D
                    && cubeBox.intersects(exactQuery)) {
                legacySupport.add(VoxelShapes.create(cubeBox));
            }
        }

        cir.setReturnValue(legacySupport.stream());
    }

    private static double glacier$relativeMin(EnumGravityDirection direction,
                                               AxisAlignedBB box) {
        return Math.min(
                PortalModGelHelper.relativeHeight(
                        direction, box.minX, box.minY, box.minZ),
                PortalModGelHelper.relativeHeight(
                        direction, box.maxX, box.maxY, box.maxZ));
    }

    private static double glacier$relativeMax(EnumGravityDirection direction,
                                               AxisAlignedBB box) {
        return Math.max(
                PortalModGelHelper.relativeHeight(
                        direction, box.minX, box.minY, box.minZ),
                PortalModGelHelper.relativeHeight(
                        direction, box.maxX, box.maxY, box.maxZ));
    }
}
