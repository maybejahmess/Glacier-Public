package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.common.OrbitRiderPoseCollisionContext;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ReuseableStream;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import net.portalmod.common.sorted.portal.PortalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.List;

/** Removes non-physical and model-replaced cube shapes from Entity#collide after PortalMod has appended its special cube-floor stream. */
@Mixin(value = Entity.class, priority = 900)
public abstract class PortalModAdditionalCubeCollisionFilterMixin {
    private static final double QUERY_EPSILON = 1.0E-7D;
    private static final double SHAPE_EPSILON = 1.0E-6D;

    @ModifyVariable(
            method = "collide(Lnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;",
            at = @At(value = "STORE", ordinal = 0),
            ordinal = 0,
            require = 0
    )
    private ReuseableStream<VoxelShape> glacier$filterPortalModCubeCollisionShapes(
            ReuseableStream<VoxelShape> collisions,
            Vector3d requestedMovement) {
        Entity movingEntity = (Entity)(Object)this;
        if (collisions == null || movingEntity.level == null || requestedMovement == null) {
            return collisions;
        }

        AxisAlignedBB queryBox = movingEntity.getBoundingBox()
                .expandTowards(requestedMovement)
                .inflate(QUERY_EPSILON);
        if (queryBox.getSize() < QUERY_EPSILON) {
            return collisions;
        }

        Entity suppressedOrbitPlatform = glacier$getSuppressedOrbitPlatform(movingEntity);
        List<AxisAlignedBB> suppressedBoxes = new ArrayList<>();
        for (Entity candidate : movingEntity.level.getEntities(
                movingEntity,
                queryBox,
                entity -> entity instanceof Cube
                        && (CubeLockdown.hasNoEntityCollision(entity)
                        || entity == suppressedOrbitPlatform
                        || ((movingEntity instanceof WaterCube && entity instanceof WireMeshCube)
                        || (movingEntity instanceof WireMeshCube && entity instanceof WaterCube))
                        || (movingEntity instanceof PlayerEntity
                        && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision((PlayerEntity)movingEntity, (Cube)entity))
                        || (movingEntity instanceof PlayerEntity && glacier$isPortalSplitCubeCollision((PlayerEntity)movingEntity, entity, queryBox))
                        || (movingEntity instanceof PlayerEntity
                        && !PortalModNativeMomentumGuard.isProtected((PlayerEntity)movingEntity)
                        && ModelCubeCollisionProfiles.usesModelCollision(entity))))) {
            suppressedBoxes.add(candidate.getBoundingBox());
        }

        if (suppressedBoxes.isEmpty()) {
            return collisions;
        }

        return new ReuseableStream<>(collisions.getStream().filter(shape -> {
            for (AxisAlignedBB box : suppressedBoxes) {
                if (glacier$shapeMatchesBox(shape, box)) {
                    return false;
                }
            }
            return true;
        }));
    }

    /**
     * A cube straddling a portal must not contribute PortalMod's synthetic whole-cube
     * collision box to a player who is traversing that same portal. The synthetic box
     * exists entirely on one side of the portal and can otherwise push the teleported
     * player into the destination wall. Normal cube collision resumes as soon as either
     * body is no longer intersecting the same open portal.
     */
    private static boolean glacier$isPortalSplitCubeCollision(PlayerEntity player, Entity cube, AxisAlignedBB playerTravelBox) {
        if (!(cube instanceof Cube) || player == null || player.level == null || playerTravelBox == null) {
            return false;
        }
        AxisAlignedBB cubeBox = cube.getBoundingBox().inflate(0.03D);
        AxisAlignedBB sharedArea = cubeBox.minmax(playerTravelBox.inflate(0.10D));
        for (PortalEntity portal : PortalEntity.getPortals(player.level, sharedArea, p -> p != null && p.isAlive() && p.isOpen())) {
            AxisAlignedBB portalBox = portal.getBoundingBox().inflate(0.18D);
            if (portalBox.intersects(cubeBox) && portalBox.intersects(playerTravelBox.inflate(0.18D))) {
                return true;
            }
        }
        return false;
    }

    /** Forced carry and crouch pose-fit checks ignore the exact translated platform. */
    private static Entity glacier$getSuppressedOrbitPlatform(Entity movingEntity) {
        if (!(movingEntity instanceof PlayerEntity)) {
            return null;
        }

        PlayerEntity player = (PlayerEntity)movingEntity;
        Entity forcedCarryPlatform = OrbitRiderCarryCollisionContext
                .getSuppressedPlatform(player);
        if (forcedCarryPlatform != null) {
            return forcedCarryPlatform;
        }

        if (GravityModCompat.isNonDownGravity(player)) {
            return null;
        }
        return OrbitRiderPoseCollisionContext.getSuppressedPlatform(player);
    }

    private static boolean glacier$shapeMatchesBox(VoxelShape shape,
                                                    AxisAlignedBB box) {
        if (shape == null || shape.isEmpty() || box == null) {
            return false;
        }

        AxisAlignedBB shapeBox = shape.bounds();
        return Math.abs(shapeBox.minX - box.minX) <= SHAPE_EPSILON
                && Math.abs(shapeBox.minY - box.minY) <= SHAPE_EPSILON
                && Math.abs(shapeBox.minZ - box.minZ) <= SHAPE_EPSILON
                && Math.abs(shapeBox.maxX - box.maxX) <= SHAPE_EPSILON
                && Math.abs(shapeBox.maxY - box.maxY) <= SHAPE_EPSILON
                && Math.abs(shapeBox.maxZ - box.maxZ) <= SHAPE_EPSILON;
    }
}
