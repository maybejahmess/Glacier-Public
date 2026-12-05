package net.glacier.common.sorted.laser;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;

import javax.annotation.Nullable;

/** Relay-style mounted laser emitter. */
public class WallLaserEmitterBlock extends LaserEmitterBlock {

    private static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 15, 16, 16, 16);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 0, 16, 16, 1);
    private static final VoxelShape SHAPE_WEST = Block.box(15, 0, 0, 16, 16, 16);
    private static final VoxelShape SHAPE_EAST = Block.box(0, 0, 0, 1, 16, 16);
    private static final VoxelShape SHAPE_UP = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape SHAPE_DOWN = Block.box(0, 15, 0, 16, 16, 16);

    public static VoxelShape getOnePixelMountedShape(Direction facing) {
        switch (facing) {
            case SOUTH: return SHAPE_SOUTH;
            case EAST: return SHAPE_EAST;
            case WEST: return SHAPE_WEST;
            case UP: return SHAPE_UP;
            case DOWN: return SHAPE_DOWN;
            case NORTH:
            default: return SHAPE_NORTH;
        }
    }

    public WallLaserEmitterBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        /* Keep relay-style clicked-face placement, but make the lowered protruding emitter use the same ROTATION rules as the full lowered. */
        Direction facing = context.getClickedFace();

        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROTATION, getPlacementRotation(context, facing))
                .setValue(POWERED, true);
    }

    private Direction getPlacementRotation(BlockItemUseContext context, Direction facing) {
        if (isLoweredEmitterBlock() && facing.getAxis().isHorizontal()) {
            return Direction.NORTH;
        }

        Direction horizontal = context.getHorizontalDirection().getOpposite();
        return horizontal.getAxis().isHorizontal() ? horizontal : Direction.NORTH;
    }


    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getOnePixelMountedShape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getOnePixelMountedShape(state.getValue(FACING));
    }

    @Override
    @Deprecated
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader world, BlockPos pos) {
        return getOnePixelMountedShape(state.getValue(FACING));
    }
}
