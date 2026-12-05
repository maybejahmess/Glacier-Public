package net.portalmod.common.sorted.cube.glacier;

import net.glacier.compat.GravityModCompat;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;

/** Shared Gravity Mod frame helpers for Glacier cube behaviors. */
public final class GravityAwareCubeMotion {
    private static final double EPSILON = 1.0E-7D;

    private GravityAwareCubeMotion() {
    }

    public static Vector3d addLocalImpulse(Entity entity, Vector3d localImpulse) {
        Vector3d currentLocal = GravityModCompat.worldToLocal(entity, entity.getDeltaMovement());
        return GravityModCompat.localToWorld(entity, currentLocal.add(localImpulse));
    }

    public static Vector3d dampForBlockedTop(Entity entity) {
        Vector3d localMotion = GravityModCompat.worldToLocal(entity, entity.getDeltaMovement());
        Vector3d damped = new Vector3d(
                localMotion.x * 0.25D,
                Math.min(0.0D, localMotion.y),
                localMotion.z * 0.25D);
        return GravityModCompat.localToWorld(entity, damped);
    }

    /** Tests the face above the cube in the cube's own gravity frame. */
    public static boolean isTopBlocked(Cube cube) {
        AxisAlignedBB cubeWorldBox = cube.getBoundingBox();
        if (cubeWorldBox == null || cube.level == null) {
            return false;
        }

        Vector3d origin = cube.position();
        AxisAlignedBB cubeLocalBox = toLocalBounds(cube, cubeWorldBox, origin);
        AxisAlignedBB worldSearch = cubeWorldBox.inflate(1.25D);

        List<Entity> entities = cube.level.getEntities(cube, worldSearch,
                entity -> entity != null && entity.isAlive());
        for (Entity entity : entities) {
            if (!(entity instanceof PlayerEntity) && !(entity instanceof Cube)) {
                continue;
            }
            if (entity instanceof PlayerEntity && ((PlayerEntity) entity).isSpectator()) {
                continue;
            }

            AxisAlignedBB otherLocal = toLocalBounds(cube, entity.getBoundingBox(), origin);
            boolean verticallyOnTop = otherLocal.minY >= cubeLocalBox.maxY - 0.12D
                    && otherLocal.minY <= cubeLocalBox.maxY + 0.65D;
            boolean overlapsX = otherLocal.maxX > cubeLocalBox.minX - 0.20D
                    && otherLocal.minX < cubeLocalBox.maxX + 0.20D;
            boolean overlapsZ = otherLocal.maxZ > cubeLocalBox.minZ - 0.20D
                    && otherLocal.minZ < cubeLocalBox.maxZ + 0.20D;

            if (verticallyOnTop && overlapsX && overlapsZ) {
                return true;
            }
        }

        return false;
    }

    /** Returns the same eleven sample locations used by the original DOWN-only hopping logic, expressed in the cube's gravity-local frame. */
    public static Vector3d[] getVisibilitySamplePoints(Entity entity) {
        Vector3d origin = entity.position();
        double halfWidth = Math.max(0.35D, entity.getBbWidth() * 0.5D);
        double midY = entity.getBbHeight() * 0.5D;
        double topY = entity.getBbHeight() * 0.95D;
        double bottomY = entity.getBbHeight() * 0.10D;

        Vector3d[] local = new Vector3d[] {
                new Vector3d(0.0D, midY, 0.0D),
                new Vector3d(-halfWidth, midY, 0.0D),
                new Vector3d(halfWidth, midY, 0.0D),
                new Vector3d(0.0D, midY, -halfWidth),
                new Vector3d(0.0D, midY, halfWidth),
                new Vector3d(-halfWidth, topY, -halfWidth),
                new Vector3d(halfWidth, topY, halfWidth),
                new Vector3d(-halfWidth, bottomY, halfWidth),
                new Vector3d(halfWidth, bottomY, -halfWidth),
                new Vector3d(0.0D, topY, 0.0D),
                new Vector3d(0.0D, bottomY, 0.0D)
        };

        Vector3d[] world = new Vector3d[local.length];
        for (int i = 0; i < local.length; i++) {
            world[i] = origin.add(GravityModCompat.localToWorld(entity, local[i]));
        }
        return world;
    }

    /** Finds the small correction needed to keep a resized cube above the solid surface beneath it in its own gravity frame. */
    public static Vector3d getGravitySurfaceCorrection(Entity entity, double clearance) {
        AxisAlignedBB worldBox = entity.getBoundingBox();
        if (worldBox == null || entity.level == null) {
            return Vector3d.ZERO;
        }

        Vector3d origin = entity.position();
        AxisAlignedBB localBox = toLocalBounds(entity, worldBox, origin);
        double highestLocalTop = Double.NEGATIVE_INFINITY;

        int minX = MathHelper.floor(worldBox.minX - 1.0D);
        int maxX = MathHelper.floor(worldBox.maxX + 1.0D);
        int minY = MathHelper.floor(worldBox.minY - 1.0D);
        int maxY = MathHelper.floor(worldBox.maxY + 1.0D);
        int minZ = MathHelper.floor(worldBox.minZ - 1.0D);
        int maxZ = MathHelper.floor(worldBox.maxZ + 1.0D);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos blockPos = new BlockPos(x, y, z);
                    BlockState state = entity.level.getBlockState(blockPos);
                    VoxelShape shape = state.getCollisionShape(entity.level, blockPos);
                    if (shape.isEmpty()) {
                        continue;
                    }

                    for (AxisAlignedBB localShapeBox : shape.toAabbs()) {
                        AxisAlignedBB worldCollision = localShapeBox.move(blockPos);
                        AxisAlignedBB localCollision = toLocalBounds(entity, worldCollision, origin);

                        boolean overlapsX = localCollision.maxX > localBox.minX + EPSILON
                                && localCollision.minX < localBox.maxX - EPSILON;
                        boolean overlapsZ = localCollision.maxZ > localBox.minZ + EPSILON
                                && localCollision.minZ < localBox.maxZ - EPSILON;
                        if (!overlapsX || !overlapsZ) {
                            continue;
                        }

                        double top = localCollision.maxY;
                        if (top <= localBox.maxY + clearance
                                && localBox.minY < top + clearance
                                && top > highestLocalTop) {
                            highestLocalTop = top;
                        }
                    }
                }
            }
        }

        if (highestLocalTop == Double.NEGATIVE_INFINITY) {
            return Vector3d.ZERO;
        }

        double lift = highestLocalTop + clearance - localBox.minY;
        if (lift <= 0.0D) {
            return Vector3d.ZERO;
        }

        return GravityModCompat.localToWorld(entity, new Vector3d(0.0D, lift, 0.0D));
    }

    /** Converts a world AABB into the reference entity's gravity-local frame. */
    public static AxisAlignedBB toLocalBounds(Entity reference, AxisAlignedBB worldBox, Vector3d worldOrigin) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;

        double[] xs = new double[] {worldBox.minX, worldBox.maxX};
        double[] ys = new double[] {worldBox.minY, worldBox.maxY};
        double[] zs = new double[] {worldBox.minZ, worldBox.maxZ};

        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    Vector3d local = GravityModCompat.worldToLocal(
                            reference,
                            new Vector3d(x, y, z).subtract(worldOrigin));
                    minX = Math.min(minX, local.x);
                    minY = Math.min(minY, local.y);
                    minZ = Math.min(minZ, local.z);
                    maxX = Math.max(maxX, local.x);
                    maxY = Math.max(maxY, local.y);
                    maxZ = Math.max(maxZ, local.z);
                }
            }
        }

        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
