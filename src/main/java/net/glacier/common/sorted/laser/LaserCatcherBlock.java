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
import net.minecraft.util.ResourceLocation;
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

public class LaserCatcherBlock extends Block implements net.portalmod.common.sorted.antline.AntlineActivator {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ENABLED = BooleanProperty.create("enabled");

    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, -1, 16, 16, 0));
    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, 16, 16, 16, 17));
    private static final VoxelShape SHAPE_WEST = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(-1, 0, 0, 0, 16, 16));
    private static final VoxelShape SHAPE_EAST = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(16, 0, 0, 17, 16, 16));
    private static final VoxelShape SHAPE_DOWN = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, -1, 0, 16, 0, 16));
    private static final VoxelShape SHAPE_UP = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 16, 0, 16, 17, 16));

    public LaserCatcherBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ENABLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENABLED);
    }

    static VoxelShape getDirectionalShape(Direction facing) {
        switch (facing) {
            case SOUTH: return SHAPE_SOUTH;
            case WEST: return SHAPE_WEST;
            case EAST: return SHAPE_EAST;
            case DOWN: return SHAPE_DOWN;
            case UP: return SHAPE_UP;
            case NORTH:
            default: return SHAPE_NORTH;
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

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        /* Catchers place by player look direction again, not by the clicked block face. */
        return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public void onRemove(BlockState state, World world, BlockPos pos, BlockState newState, boolean moving) {
        if (!world.isClientSide && state.getBlock() != newState.getBlock()) {
            LaserAntlineUtil.removeAntlinesMountedOnLaserBlock(world, pos);
        }
        super.onRemove(state, world, pos, newState, moving);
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
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.LASER_CATCHER.get().create();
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

        list.add(new TranslationTextComponent("tooltip.glacier.laser_catcher_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_catcher_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_catcher_3"));
        if (isLoweredCatcherBlock()) {
            list.add(new TranslationTextComponent("tooltip.glacier.lowered_laser_wrench_rotation"));
        }
    }

    protected boolean isLoweredCatcherBlock() {
        ResourceLocation id = this.getRegistryName();
        return id != null && id.getPath().contains("lowered");
    }

}
