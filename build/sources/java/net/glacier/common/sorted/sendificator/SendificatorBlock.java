package net.glacier.common.sorted.sendificator;

import net.glacier.compat.GravityCubePhysicsCollisionContext;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.OmnidirectionalQuadBlock;
import net.portalmod.common.sorted.antline.AntlineConnector;
import net.portalmod.common.sorted.button.QuadBlockCorner;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SendificatorBlock extends OmnidirectionalQuadBlock implements AntlineConnector {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final double[][] UP_LEFT_BOXES = {
            {6, 0, 6, 13, 3, 13},
            {10, 0, 4, 16, 3, 12},
            {4, 0, 10, 12, 3, 16},
            {5, 0, 5, 10, 2, 10},
            {3, 0, 9, 6, 2, 16},
            {9, 0, 3, 16, 2, 5},
            {15, 0.05, 15, 16, 2.05, 16},
    };
    private static final double[][] UP_RIGHT_BOXES = {
            {3, 0, 6, 10, 3, 13},
            {4, 0, 10, 12, 3, 16},
            {0, 0, 4, 6, 3, 12},
            {6, 0, 5, 11, 2, 10},
            {0, 0, 3, 7, 2, 6},
            {11, 0, 9, 13, 2, 16},
            {0, 0.05, 15, 1, 2.05, 16},
    };
    private static final double[][] DOWN_LEFT_BOXES = {
            {6, 0, 3, 13, 3, 10},
            {4, 0, 0, 12, 3, 6},
            {10, 0, 4, 16, 3, 12},
            {5, 0, 6, 10, 2, 11},
            {9, 0, 10, 16, 2, 13},
            {3, 0, 0, 5, 2, 7},
            {15, 0.05, 0, 16, 2.05, 1},
    };
    private static final double[][] DOWN_RIGHT_BOXES = {
            {3, 0, 3, 10, 3, 10},
            {0, 0, 4, 6, 3, 12},
            {4, 0, 0, 12, 3, 6},
            {6, 0, 6, 11, 2, 11},
            {10, 0, 0, 13, 2, 7},
            {0, 0, 11, 7, 2, 13},
            {0, 0.05, 0, 1, 2.05, 1},
    };
    private static final Map<String, Map<QuadBlockCorner, VoxelShape>> SHAPES = buildShapes();

    public SendificatorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(CORNER, QuadBlockCorner.UP_LEFT)
                .setValue(DIRECTION, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, CORNER, DIRECTION, ACTIVE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(ACTIVE, false);
    }

    @Override
    public boolean lookDirectionInfluencesLocation() {
        return true;
    }

    @Override
    public boolean isCornerPlaceable(BlockItemUseContext context, QuadBlockCorner corner) {
        Direction facing = context.getClickedFace();
        Direction direction = context.getHorizontalDirection();
        return this.getAllBlocks(context.getClickedPos(), corner, facing, direction).stream()
                .allMatch(pos -> ModUtil.canPlaceAt(context, pos));
    }

    @Override
    public boolean isSamePart(BlockState one, BlockState two) {
        return super.isSamePart(one, two) && one.getValue(DIRECTION) == two.getValue(DIRECTION);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return isMainBlock(state);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return isMainBlock(state) ? TileEntityTypeInit.SENDIFICATOR.get().create() : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        Map<QuadBlockCorner, VoxelShape> byCorner = SHAPES.get(shapeKey(state.getValue(FACING), state.getValue(DIRECTION)));
        return byCorner == null ? VoxelShapes.empty() : byCorner.getOrDefault(state.getValue(CORNER), VoxelShapes.empty());
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        // The authored Sendificator quarter is a union of several overlapping decorative boxes.
        // Vanilla/PortalMod collision handles that shape correctly, but Gravity Mod's newer rigid
        // CubePhysics solver can treat those coplanar/overlapping pieces as independent contacts and
        // repeatedly apply competing impulses/torque. During that solver only, expose one smooth
        // one smooth 3/16-thick support body for the complete 2x2 pad. It has the exact same
        // exposed surface height and mounting orientation, while eliminating internal contact faces,
        // quadrant seams and duplicate rigid contacts.
        Entity cubePhysicsCube = GravityCubePhysicsCollisionContext.getActiveCube(world);
        if (cubePhysicsCube != null) {
            return getCubePhysicsCollisionShape(state, pos, cubePhysicsCube);
        }
        return getShape(state, world, pos, context);
    }


    /**
     * PortalMod-style cube trigger for the Sendificator surface. Cube#isActive and the Sendificator
     * tile entity both use this exact volume, just like SuperButtonBlock#getTrigger is shared by the
     * Super Button's press/active-glow behavior.
     */
    @Nullable
    public AxisAlignedBB getCubeTrigger(BlockState state, BlockPos pos) {
        if (state == null || pos == null || state.getBlock() != this) return null;
        if (TestElementDisableConfiguration.isFunctionallyDisabled(state)) return null;

        List<BlockPos> positions = this.getAllPositions(state, pos);
        int minX = positions.stream().mapToInt(BlockPos::getX).min().orElse(pos.getX());
        int minY = positions.stream().mapToInt(BlockPos::getY).min().orElse(pos.getY());
        int minZ = positions.stream().mapToInt(BlockPos::getZ).min().orElse(pos.getZ());
        int maxX = positions.stream().mapToInt(BlockPos::getX).max().orElse(pos.getX()) + 1;
        int maxY = positions.stream().mapToInt(BlockPos::getY).max().orElse(pos.getY()) + 1;
        int maxZ = positions.stream().mapToInt(BlockPos::getZ).max().orElse(pos.getZ()) + 1;

        Direction facing = state.getValue(FACING);

        // The trigger represents actual contact with the exposed pad surface, not a proximity box.
        // The Sendificator model protrudes 3/16 of a block from its mounting plane. Keep the
        // activation slab thin around that face and inset the two tangential edges so a cube merely
        // standing beside the 2x2 pad cannot activate from an edge/corner touch.
        final double surface = 3.0D / 16.0D;
        final double inward = 1.0D / 32.0D;
        final double outward = 3.0D / 16.0D;
        final double edgeInset = 2.0D / 16.0D;

        double x1 = minX + edgeInset;
        double y1 = minY + edgeInset;
        double z1 = minZ + edgeInset;
        double x2 = maxX - edgeInset;
        double y2 = maxY - edgeInset;
        double z2 = maxZ - edgeInset;

        switch (facing) {
            case UP: {
                double face = minY + surface;
                y1 = face - inward;
                y2 = face + outward;
                break;
            }
            case DOWN: {
                double face = maxY - surface;
                y1 = face - outward;
                y2 = face + inward;
                break;
            }
            case EAST: {
                double face = minX + surface;
                x1 = face - inward;
                x2 = face + outward;
                break;
            }
            case WEST: {
                double face = maxX - surface;
                x1 = face - outward;
                x2 = face + inward;
                break;
            }
            case SOUTH: {
                double face = minZ + surface;
                z1 = face - inward;
                z2 = face + outward;
                break;
            }
            case NORTH: {
                double face = maxZ - surface;
                z1 = face - outward;
                z2 = face + inward;
                break;
            }
        }

        return new AxisAlignedBB(x1, y1, z1, x2, y2, z2);
    }

    public boolean isCubeOnSurface(BlockState state, BlockPos pos, AxisAlignedBB cubeBounds) {
        AxisAlignedBB trigger = getCubeTrigger(state, pos);
        return trigger != null && cubeBounds != null && trigger.intersects(cubeBounds);
    }

    public void setActive(BlockState state, World world, BlockPos pos, boolean active) {
        if (state.getBlock() != this || state.getValue(ACTIVE) == active) return;
        this.setBlockStateValue(ACTIVE, active, state, world, pos);
        this.updateAllNeighbors(world, pos, world.getBlockState(pos));
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return direction.getAxis() != getHorsedOn(state).getAxis();
    }


    @Override
    public void playerWillDestroy(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClientSide && !player.isCreative()) {
            BlockPos mainPos = this.getMainPosition(state, pos);
            if (!mainPos.equals(pos)) {
                BlockState mainState = world.getBlockState(mainPos);
                if (mainState.getBlock() == this) {
                    dropResources(mainState, world, mainPos, world.getBlockEntity(mainPos), player, player.getMainHandItem());
                }
            }
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        tooltip.add(new TranslationTextComponent("tooltip.glacier.sendificator_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.sendificator_2"));
    }

    private VoxelShape getCubePhysicsCollisionShape(BlockState state, BlockPos pos, Entity cube) {
        List<BlockPos> parts = this.getAllPositions(state, pos);
        if (parts.isEmpty()) {
            return VoxelShapes.empty();
        }

        // Give the rigid solver exactly one contact body for the whole 2x2 Sendificator instead
        // of four quadrant bodies. The owner is the quadrant nearest the cube in the pad plane,
        // so it is guaranteed to be part of the solver's local block query while the cube is on
        // the pad. The returned shape itself spans the complete 2x2 support surface.
        Direction facing = state.getValue(FACING);
        Vector3d cubeCenter = cube.getBoundingBox().getCenter();
        BlockPos owner = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (BlockPos part : parts) {
            double cx = part.getX() + 0.5D;
            double cy = part.getY() + 0.5D;
            double cz = part.getZ() + 0.5D;
            double dx = facing.getAxis() == Direction.Axis.X ? 0.0D : cubeCenter.x - cx;
            double dy = facing.getAxis() == Direction.Axis.Y ? 0.0D : cubeCenter.y - cy;
            double dz = facing.getAxis() == Direction.Axis.Z ? 0.0D : cubeCenter.z - cz;
            double distance = dx * dx + dy * dy + dz * dz;
            if (owner == null || distance < bestDistance - 1.0E-12D
                    || (Math.abs(distance - bestDistance) <= 1.0E-12D && comparePos(part, owner) < 0)) {
                owner = part;
                bestDistance = distance;
            }
        }
        if (!pos.equals(owner)) {
            return VoxelShapes.empty();
        }

        int minX = parts.stream().mapToInt(BlockPos::getX).min().orElse(pos.getX());
        int minY = parts.stream().mapToInt(BlockPos::getY).min().orElse(pos.getY());
        int minZ = parts.stream().mapToInt(BlockPos::getZ).min().orElse(pos.getZ());
        int maxX = parts.stream().mapToInt(BlockPos::getX).max().orElse(pos.getX()) + 1;
        int maxY = parts.stream().mapToInt(BlockPos::getY).max().orElse(pos.getY()) + 1;
        int maxZ = parts.stream().mapToInt(BlockPos::getZ).max().orElse(pos.getZ()) + 1;
        final double thickness = 3.0D / 16.0D;

        double x1 = minX;
        double y1 = minY;
        double z1 = minZ;
        double x2 = maxX;
        double y2 = maxY;
        double z2 = maxZ;
        switch (facing) {
            case UP:
                y2 = minY + thickness;
                break;
            case DOWN:
                y1 = maxY - thickness;
                break;
            case EAST:
                x2 = minX + thickness;
                break;
            case WEST:
                x1 = maxX - thickness;
                break;
            case SOUTH:
                z2 = minZ + thickness;
                break;
            case NORTH:
                z1 = maxZ - thickness;
                break;
        }

        return VoxelShapes.create(new AxisAlignedBB(
                x1 - pos.getX(), y1 - pos.getY(), z1 - pos.getZ(),
                x2 - pos.getX(), y2 - pos.getY(), z2 - pos.getZ()));
    }

    private static int comparePos(BlockPos one, BlockPos two) {
        int y = Integer.compare(one.getY(), two.getY());
        if (y != 0) return y;
        int z = Integer.compare(one.getZ(), two.getZ());
        if (z != 0) return z;
        return Integer.compare(one.getX(), two.getX());
    }

    private static Map<String, Map<QuadBlockCorner, VoxelShape>> buildShapes() {
        Map<QuadBlockCorner, double[][]> base = new EnumMap<>(QuadBlockCorner.class);
        base.put(QuadBlockCorner.UP_LEFT, UP_LEFT_BOXES);
        base.put(QuadBlockCorner.UP_RIGHT, UP_RIGHT_BOXES);
        base.put(QuadBlockCorner.DOWN_LEFT, DOWN_LEFT_BOXES);
        base.put(QuadBlockCorner.DOWN_RIGHT, DOWN_RIGHT_BOXES);

        Map<String, Map<QuadBlockCorner, VoxelShape>> out = new HashMap<>();
        Direction[] directions = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (Direction facing : Direction.values()) {
            for (Direction direction : directions) {
                Direction right = rightDirection(facing, direction);
                Map<QuadBlockCorner, VoxelShape> byCorner = new EnumMap<>(QuadBlockCorner.class);
                for (Map.Entry<QuadBlockCorner, double[][]> entry : base.entrySet()) {
                    byCorner.put(entry.getKey(), transformedShape(entry.getValue(), right, facing));
                }
                out.put(shapeKey(facing, direction), byCorner);
            }
        }
        return out;
    }

    private static Direction rightDirection(Direction facing, Direction direction) {
        Direction right;
        if (facing.getAxis() == Direction.Axis.X) {
            right = Direction.NORTH;
        } else if (facing.getAxis() == Direction.Axis.Z) {
            right = Direction.EAST;
        } else {
            right = direction.getClockWise();
        }
        if (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
            right = right.getOpposite();
        }
        return right;
    }

    private static VoxelShape transformedShape(double[][] boxes, Direction right, Direction normal) {
        int rx = right.getStepX();
        int ry = right.getStepY();
        int rz = right.getStepZ();
        int nx = normal.getStepX();
        int ny = normal.getStepY();
        int nz = normal.getStepZ();
        int dx = ry * nz - rz * ny;
        int dy = rz * nx - rx * nz;
        int dz = rx * ny - ry * nx;

        VoxelShape shape = VoxelShapes.empty();
        for (double[] box : boxes) {
            double minX = Double.POSITIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double maxY = Double.NEGATIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;

            for (double x : new double[]{box[0], box[3]}) {
                for (double y : new double[]{box[1], box[4]}) {
                    for (double z : new double[]{box[2], box[5]}) {
                        double lx = x / 16.0D - 0.5D;
                        double ly = y / 16.0D - 0.5D;
                        double lz = z / 16.0D - 0.5D;
                        double wx = 0.5D + lx * rx + ly * nx + lz * dx;
                        double wy = 0.5D + lx * ry + ly * ny + lz * dy;
                        double wz = 0.5D + lx * rz + ly * nz + lz * dz;
                        minX = Math.min(minX, wx);
                        minY = Math.min(minY, wy);
                        minZ = Math.min(minZ, wz);
                        maxX = Math.max(maxX, wx);
                        maxY = Math.max(maxY, wy);
                        maxZ = Math.max(maxZ, wz);
                    }
                }
            }

            shape = VoxelShapes.or(shape, VoxelShapes.box(minX, minY, minZ, maxX, maxY, maxZ));
        }
        return shape;
    }

    private static String shapeKey(Direction facing, Direction direction) {
        return facing.toString() + ":" + direction.toString();
    }
}
