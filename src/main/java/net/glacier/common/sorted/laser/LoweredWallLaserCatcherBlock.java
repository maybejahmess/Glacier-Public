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
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;

import javax.annotation.Nullable;

/** Protruding/wall lowered catcher. */
public class LoweredWallLaserCatcherBlock extends WallLaserCatcherBlock {
    public static final DirectionProperty ROTATION = LaserEmitterBlock.ROTATION;

    public LoweredWallLaserCatcherBlock(Properties properties) {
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
        Direction facing = context.getClickedFace();
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROTATION, getPlacementRotation(context, facing))
                .setValue(ENABLED, false);
    }

    private Direction getPlacementRotation(BlockItemUseContext context, Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            return Direction.NORTH;
        }

        Direction horizontal = context.getHorizontalDirection().getOpposite();
        return horizontal.getAxis().isHorizontal() ? horizontal : Direction.NORTH;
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
            Direction next = LoweredLaserCatcherBlock.getNextWallLoweredRotation(state.getValue(ROTATION));

            if (!world.isClientSide) {
                world.setBlock(pos, state.setValue(ROTATION, next), 3);
                LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
                player.displayClientMessage(new TranslationTextComponent(LoweredLaserCatcherBlock.getWallLoweredRotationMessage(next)), true);
                WrenchItem.playUseSound(world, hit.getLocation());
            }

            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return ActionResultType.PASS;
    }

    private static VoxelShape getLoweredWallShape(BlockState state) {
        // This is the *protruding/wall* lowered catcher, so its physical footprint must match
        // the protruding/wall lowered emitter rather than the full-block lowered catcher.
        // Both are thin mounted devices; the lowered visual head/rail is render/laser logic,
        // not a full 16x16x17 collision body.
        return WallLaserEmitterBlock.getOnePixelMountedShape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getLoweredWallShape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getLoweredWallShape(state);
    }

    @Override
    @Deprecated
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader world, BlockPos pos) {
        return getLoweredWallShape(state);
    }
}
