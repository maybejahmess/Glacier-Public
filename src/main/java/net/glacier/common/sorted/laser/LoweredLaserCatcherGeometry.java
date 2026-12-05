package net.glacier.common.sorted.laser;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3d;

/**
 * Server-safe geometry matching the Java Blockbench transforms used by the two
 * lowered catcher renderers.
 *
 * The full lowered variant intentionally derives its gameplay boxes from the
 * authored model coordinates rather than approximating the normal catcher's
 * centered hitbox. That keeps ray blocking, selection/collision, and the 7x7x3
 * activation head on the same rotated geometry that the player actually sees.
 */
public final class LoweredLaserCatcherGeometry {
    private static final double HEAD_TANGENT_HALF = 3.5D / 16.0D;
    private static final double HEAD_NORMAL_HALF = 1.5D / 16.0D;

    private LoweredLaserCatcherGeometry() {}

    public static VoxelShape wallHead(BlockState state) {
        return wallHeadShape(state);
    }

    /** Exact outer 7x7x3 head from LoweredLaserCatcherFullModel. */
    public static VoxelShape fullHead(BlockState state) {
        if (state == null) return VoxelShapes.empty();
        // bone.setPos(0, 18.5, -9.25) + outer addBox(-3.5,-3.5,-0.75, 7,7,3)
        return transformFullModelBox(state,
                -3.5D, 15.0D, -10.0D,
                 3.5D, 22.0D,  -7.0D);
    }

    /**
     * The full lowered catcher keeps PortalMod/Glacier's original catcher collision:
     * one complete 16x16x16 block plus a one-pixel-thick slab on the laser-catching
     * face. The lowered model/roll only moves the activation aperture; it does not
     * turn the decorative head/frame/glass into separate physical platforms.
     */
    public static VoxelShape fullCollisionShape(BlockState state) {
        if (state == null) return VoxelShapes.empty();
        return LaserCatcherBlock.getDirectionalShape(state.getValue(LaserCatcherBlock.FACING));
    }

    /**
     * Lasers use the same 17-pixel-deep stock catcher body. A ray therefore stops on
     * the glass/front face instead of passing through the block, while activation is
     * still decided separately by the rotated lowered catcher-head aperture.
     */
    public static VoxelShape fullLaserShape(BlockState state) {
        return fullCollisionShape(state);
    }

    /** Selection/outline mirrors the stock catcher collision footprint exactly. */
    public static VoxelShape fullShape(BlockState state) {
        return fullCollisionShape(state);
    }

    public static boolean isPointInsideHead(BlockState state, Vector3d localPoint) {
        if (state == null || localPoint == null) return false;
        VoxelShape shape;
        if (state.getBlock() instanceof LoweredWallLaserCatcherBlock) {
            shape = wallHead(state);
        } else if (state.getBlock() instanceof LoweredLaserCatcherBlock) {
            shape = fullHead(state);
        } else {
            return false;
        }
        final double epsilon = 0.002D;
        return shape.toAabbs().stream().anyMatch(box ->
                localPoint.x >= box.minX - epsilon && localPoint.x <= box.maxX + epsilon
                        && localPoint.y >= box.minY - epsilon && localPoint.y <= box.maxY + epsilon
                        && localPoint.z >= box.minZ - epsilon && localPoint.z <= box.maxZ + epsilon);
    }

    private static VoxelShape wallHeadShape(BlockState state) {
        Direction facing = state.getValue(LaserCatcherBlock.FACING);
        Direction rotation = state.hasProperty(LoweredLaserCatcherBlock.ROTATION)
                ? state.getValue(LoweredLaserCatcherBlock.ROTATION)
                : Direction.NORTH;
        Vector3d center = transformedWallHeadCenter(facing, rotation);

        double hx = HEAD_TANGENT_HALF;
        double hy = HEAD_TANGENT_HALF;
        double hz = HEAD_TANGENT_HALF;
        switch (facing.getAxis()) {
            case X: hx = HEAD_NORMAL_HALF; break;
            case Y: hy = HEAD_NORMAL_HALF; break;
            case Z: hz = HEAD_NORMAL_HALF; break;
            default: break;
        }
        return Block.box((center.x - hx) * 16.0D, (center.y - hy) * 16.0D, (center.z - hz) * 16.0D,
                (center.x + hx) * 16.0D, (center.y + hy) * 16.0D, (center.z + hz) * 16.0D);
    }

    /** Transform one AABB authored in LoweredLaserCatcherFullModel pixel coordinates. */
    private static VoxelShape transformFullModelBox(BlockState state,
                                                    double minX, double minY, double minZ,
                                                    double maxX, double maxY, double maxZ) {
        Direction facing = state.getValue(LaserCatcherBlock.FACING);
        Direction rotation = state.hasProperty(LoweredLaserCatcherBlock.ROTATION)
                ? state.getValue(LoweredLaserCatcherBlock.ROTATION)
                : Direction.NORTH;

        double outMinX = Double.POSITIVE_INFINITY;
        double outMinY = Double.POSITIVE_INFINITY;
        double outMinZ = Double.POSITIVE_INFINITY;
        double outMaxX = Double.NEGATIVE_INFINITY;
        double outMaxY = Double.NEGATIVE_INFINITY;
        double outMaxZ = Double.NEGATIVE_INFINITY;

        for (int xi = 0; xi < 2; xi++) {
            for (int yi = 0; yi < 2; yi++) {
                for (int zi = 0; zi < 2; zi++) {
                    double x = xi == 0 ? minX : maxX;
                    double y = yi == 0 ? minY : maxY;
                    double z = zi == 0 ? minZ : maxZ;
                    Vector3d transformed = transformFullModelPoint(
                            new Vector3d(x / 16.0D, y / 16.0D, z / 16.0D),
                            facing, rotation);
                    outMinX = Math.min(outMinX, transformed.x);
                    outMinY = Math.min(outMinY, transformed.y);
                    outMinZ = Math.min(outMinZ, transformed.z);
                    outMaxX = Math.max(outMaxX, transformed.x);
                    outMaxY = Math.max(outMaxY, transformed.y);
                    outMaxZ = Math.max(outMaxZ, transformed.z);
                }
            }
        }

        return Block.box(
                outMinX * 16.0D, outMinY * 16.0D, outMinZ * 16.0D,
                outMaxX * 16.0D, outMaxY * 16.0D, outMaxZ * 16.0D);
    }

    /** Exact matrix order used by LaserCatcherRenderer#renderLoweredFullCatcher. */
    private static Vector3d transformFullModelPoint(Vector3d modelPoint,
                                                    Direction facing,
                                                    Direction rotation) {
        // matrixStack.scale(-1,-1,1) is the final call, therefore first operation on vertices.
        Vector3d v = new Vector3d(-modelPoint.x, -modelPoint.y, modelPoint.z);

        // applyLoweredFullRoll: T(0,-1,0) * Rz * T(0,+1,0)
        Direction r = rotation == null ? Direction.NORTH : rotation;
        if (r != Direction.NORTH) {
            v = v.add(0.0D, 1.0D, 0.0D);
            v = rotateZ(v, rollDegrees(r));
            v = v.add(0.0D, -1.0D, 0.0D);
        }

        v = rotateNorthToFacing(v, facing);
        return v.add(fullTranslation(facing));
    }

    private static Vector3d fullTranslation(Direction facing) {
        switch (facing) {
            case UP: return new Vector3d(0.5D, 0.5D, 1.5D);
            case DOWN: return new Vector3d(0.5D, 0.5D, -0.5D);
            default: return new Vector3d(0.5D, 1.5D, 0.5D);
        }
    }

    private static Vector3d transformedWallHeadCenter(Direction facing, Direction rotation) {
        // Existing wall-lowered model center after its render-space scale.
        Vector3d v = new Vector3d(0.0D, -18.5D / 16.0D, 7.5D / 16.0D);
        v = rotateZ(v, rollDegrees(rotation));
        v = rotateNorthToFacing(v, facing);
        return v.add(wallTranslation(facing, rotation));
    }

    private static Vector3d wallTranslation(Direction facing, Direction rotation) {
        Direction r = rotation == null ? Direction.NORTH : rotation;
        if (facing.getAxis().isHorizontal()) {
            switch (r) {
                case EAST:
                    switch (facing) {
                        case SOUTH: return new Vector3d(1.5D, 0.5D, 0.5D);
                        case EAST: return new Vector3d(0.5D, 0.5D, -0.5D);
                        case WEST: return new Vector3d(0.5D, 0.5D, 1.5D);
                        default: return new Vector3d(-0.5D, 0.5D, 0.5D);
                    }
                case SOUTH: return new Vector3d(0.5D, -0.5D, 0.5D);
                case WEST:
                    switch (facing) {
                        case SOUTH: return new Vector3d(-0.5D, 0.5D, 0.5D);
                        case EAST: return new Vector3d(0.5D, 0.5D, 1.5D);
                        case WEST: return new Vector3d(0.5D, 0.5D, -0.5D);
                        default: return new Vector3d(1.5D, 0.5D, 0.5D);
                    }
                default: return new Vector3d(0.5D, 1.5D, 0.5D);
            }
        }

        if (facing == Direction.UP) {
            switch (r) {
                case EAST: return new Vector3d(-0.5D, 1.0D, 0.5D);
                case SOUTH: return new Vector3d(0.5D, 1.0D, -0.5D);
                case WEST: return new Vector3d(1.5D, 1.0D, 0.5D);
                default: return new Vector3d(0.5D, 1.0D, 1.5D);
            }
        }
        switch (r) {
            case EAST: return new Vector3d(-0.5D, 0.0D, 0.5D);
            case SOUTH: return new Vector3d(0.5D, 0.0D, 1.5D);
            case WEST: return new Vector3d(1.5D, 0.0D, 0.5D);
            default: return new Vector3d(0.5D, 0.0D, -0.5D);
        }
    }

    private static int rollDegrees(Direction rotation) {
        if (rotation == Direction.EAST) return 90;
        if (rotation == Direction.SOUTH) return 180;
        if (rotation == Direction.WEST) return 270;
        return 0;
    }

    private static Vector3d rotateZ(Vector3d v, int degrees) {
        switch ((degrees % 360 + 360) % 360) {
            case 90: return new Vector3d(-v.y, v.x, v.z);
            case 180: return new Vector3d(-v.x, -v.y, v.z);
            case 270: return new Vector3d(v.y, -v.x, v.z);
            default: return v;
        }
    }

    private static Vector3d rotateNorthToFacing(Vector3d v, Direction facing) {
        switch (facing) {
            case SOUTH: return new Vector3d(-v.x, v.y, -v.z);
            case EAST: return new Vector3d(-v.z, v.y, v.x);   // Y -90
            case WEST: return new Vector3d(v.z, v.y, -v.x);  // Y +90
            case UP: return new Vector3d(v.x, -v.z, v.y);    // X +90
            case DOWN: return new Vector3d(v.x, v.z, -v.y);  // X -90
            default: return v;
        }
    }
}
