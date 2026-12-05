package net.glacier.common.sorted.laser;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;

import javax.annotation.Nullable;

/** Full-block lowered laser catcher. */
public class LoweredLaserCatcherBlock extends LaserCatcherBlock {
    public static final DirectionProperty ROTATION = LaserEmitterBlock.ROTATION;

    public LoweredLaserCatcherBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(ROTATION, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROTATION);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        Direction facing = context.getNearestLookingDirection().getOpposite();
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROTATION, getPlacementRotation(context, facing))
                .setValue(ENABLED, false);
    }

    protected Direction getPlacementRotation(BlockItemUseContext context, Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            /* Match lowered emitters: side placements never pick odd diagonal-looking rotations from player angle. */
            return Direction.NORTH;
        }

        Direction horizontal = context.getHorizontalDirection().getOpposite();
        return horizontal.getAxis().isHorizontal() ? horizontal : Direction.NORTH;
    }

    private static VoxelShape getLoweredHousingShape(Direction facing) {
        switch (facing) {
            case SOUTH: return Block.box(0, 0, 0, 16, 16, 8);
            case WEST: return Block.box(8, 0, 0, 16, 16, 16);
            case EAST: return Block.box(0, 0, 0, 8, 16, 16);
            case DOWN: return Block.box(0, 8, 0, 16, 16, 16);
            case UP: return Block.box(0, 0, 0, 16, 8, 16);
            case NORTH:
            default: return Block.box(0, 0, 8, 16, 16, 16);
        }
    }

    private static VoxelShape getLoweredShape(BlockState state) {
        return LoweredLaserCatcherGeometry.fullShape(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getLoweredShape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        // Match the original Laser Catcher exactly: a full 16x16 block plus one
        // additional pixel on the catching/front face (17 pixels total on that axis).
        return LoweredLaserCatcherGeometry.fullCollisionShape(state);
    }

    @Override
    @Deprecated
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader world, BlockPos pos) {
        return LoweredLaserCatcherGeometry.fullCollisionShape(state);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state
                .setValue(FACING, rotation.rotate(state.getValue(FACING)))
                .setValue(ROTATION, rotation.rotate(state.getValue(ROTATION)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(ROTATION)));
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (WrenchItem.usedWrench(player, hand)
                && player.isShiftKeyDown()
                && state.hasProperty(ROTATION)
                && state.getValue(FACING).getAxis().isHorizontal()) {
            Direction next = getNextWallLoweredRotation(state.getValue(ROTATION));

            if (!world.isClientSide) {
                world.setBlock(pos, state.setValue(ROTATION, next), 3);
                LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
                player.displayClientMessage(new TranslationTextComponent(getWallLoweredRotationMessage(next)), true);
                WrenchItem.playUseSound(world, hit.getLocation());
            }

            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return ActionResultType.PASS;
    }

    protected static Direction getNextWallLoweredRotation(Direction current) {
        switch (current) {
            case NORTH:
                return Direction.EAST;
            case EAST:
                return Direction.SOUTH;
            case SOUTH:
                return Direction.WEST;
            case WEST:
            default:
                return Direction.NORTH;
        }
    }

    protected static String getWallLoweredRotationMessage(Direction rotation) {
        switch (rotation) {
            case EAST:
                return "actionbar.glacier.laser_catcher_lowered.rotated_right";
            case SOUTH:
                return "actionbar.glacier.laser_catcher_lowered.flipped";
            case WEST:
                return "actionbar.glacier.laser_catcher_lowered.rotated_left";
            case NORTH:
            default:
                return "actionbar.glacier.laser_catcher_lowered.normal";
        }
    }
}
