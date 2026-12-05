package net.glacier.common.sorted.laser;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public class LaserRelayBlock extends Block implements net.portalmod.common.sorted.antline.AntlineActivator {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ENABLED = BooleanProperty.create("enabled");

    // Model default is the SOUTH-facing variant: a one-pixel backing plate plus the relay head.
    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.or(
            Block.box(0, 0, 0, 16, 16, 1),
            Block.box(2, 2.75, 1, 13, 13.75, 3),
            Block.box(4.48, 4.48, 2.98, 11.52, 11.52, 11.02));
    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(
            Block.box(0, 0, 15, 16, 16, 16),
            Block.box(3, 2.75, 13, 14, 13.75, 15),
            Block.box(4.48, 4.48, 4.98, 11.52, 11.52, 13.02));
    private static final VoxelShape SHAPE_EAST = VoxelShapes.or(
            Block.box(0, 0, 0, 1, 16, 16),
            Block.box(1, 2.75, 2, 3, 13.75, 13),
            Block.box(2.98, 4.48, 4.48, 11.02, 11.52, 11.52));
    private static final VoxelShape SHAPE_WEST = VoxelShapes.or(
            Block.box(15, 0, 0, 16, 16, 16),
            Block.box(13, 2.75, 3, 15, 13.75, 14),
            Block.box(4.98, 4.48, 4.48, 13.02, 11.52, 11.52));
    private static final VoxelShape SHAPE_UP = VoxelShapes.or(
            Block.box(0, 0, 0, 16, 1, 16),
            Block.box(2, 1, 2.75, 13, 3, 13.75),
            Block.box(4.48, 2.98, 4.48, 11.52, 11.02, 11.52));
    private static final VoxelShape SHAPE_DOWN = VoxelShapes.or(
            Block.box(0, 15, 0, 16, 16, 16),
            Block.box(3, 13, 2.75, 14, 15, 13.75),
            Block.box(4.48, 4.98, 4.48, 11.52, 13.02, 11.52));

    /* Occlusion-only support plate. */
    private static final VoxelShape OCCLUSION_SOUTH = Block.box(0, 0, 0, 16, 16, 1);
    private static final VoxelShape OCCLUSION_NORTH = Block.box(0, 0, 15, 16, 16, 16);
    private static final VoxelShape OCCLUSION_EAST = Block.box(0, 0, 0, 1, 16, 16);
    private static final VoxelShape OCCLUSION_WEST = Block.box(15, 0, 0, 16, 16, 16);
    private static final VoxelShape OCCLUSION_UP = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape OCCLUSION_DOWN = Block.box(0, 15, 0, 16, 16, 16);

    public LaserRelayBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ENABLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENABLED);
    }

    public static VoxelShape wallMountedDirectionalShape(Direction facing) {
        return getDirectionalShape(facing);
    }

    private static VoxelShape getDirectionalShape(Direction facing) {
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

    private static VoxelShape getDirectionalOcclusionShape(Direction facing) {
        switch (facing) {
            case SOUTH: return OCCLUSION_SOUTH;
            case EAST: return OCCLUSION_EAST;
            case WEST: return OCCLUSION_WEST;
            case UP: return OCCLUSION_UP;
            case DOWN: return OCCLUSION_DOWN;
            case NORTH:
            default: return OCCLUSION_NORTH;
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getDirectionalShape(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getDirectionalShape(state.getValue(FACING));
    }
    @Override
    @Deprecated
    public VoxelShape getOcclusionShape(BlockState state, IBlockReader world, BlockPos pos) {
        /* Keep this as a small support-face shape only. */
        return getDirectionalOcclusionShape(state.getValue(FACING));
    }



    /* Resource-pack-style support culling, but in code: the relay only hides the face of the block it is mounted into/onto. */


    /* Keep these helper-style overrides un-annotated where mapping quirks can happen. */


    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        /* Mount by the face the player clicked, not by camera angle. */
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, world, pos, oldState, moving);
        if (!world.isClientSide) {
            LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
        }
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, world, pos, block, fromPos, moving);
        if (!world.isClientSide) {
            LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
        }
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.LASER_RELAY.get().create();
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return false;
    }

    @Override
    public int getSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return 0;
    }

    @Override
    public int getDirectSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, IBlockReader world, BlockPos pos, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean isAntlineActive(BlockState state) {
        return state.getValue(ENABLED);
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return true;
    }
    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader, List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.laser_relay_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_relay_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_relay_3"));
    }

}
