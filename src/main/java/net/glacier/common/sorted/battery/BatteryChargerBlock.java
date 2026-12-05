package net.glacier.common.sorted.battery;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.AntlineActivated;
import net.portalmod.common.sorted.antline.AntlineConnector;

import javax.annotation.Nullable;
import java.util.List;

/** Battery Cube charger. */
public class BatteryChargerBlock extends Block implements AntlineConnector, AntlineActivated {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final DirectionProperty ROTATION = DirectionProperty.create("rotation", Direction.Plane.HORIZONTAL);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final IntegerProperty CHARGE_STAGE = IntegerProperty.create("charge", 0, 3);

    /* Structural collision/selection shapes for the charger model. */
    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(
            Block.box(1, 0, -1, 15, 1, 16),      // Floor.
            Block.box(15, 0, -1, 16, 15, 16),    // Right wall.
            Block.box(0, 0, -1, 1, 15, 16),      // Left wall.
            Block.box(1, 1, 13, 15, 15, 16),     // Back.
            Block.box(0, 15, -1, 16, 16, 16),    // Ceiling.
            Block.box(-1, -1, -1, 0, 19, 0),     // Front frame left.
            Block.box(16, -1, -1, 17, 19, 0),    // Front frame right.
            Block.box(-1, 16, -1, 17, 19, 0),    // Front frame top.
            Block.box(-1, -1, -1, 17, 0, 0));    // Front frame bottom.

    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.or(
            Block.box(1, 0, 0, 15, 1, 17),
            Block.box(15, 0, 0, 16, 15, 17),
            Block.box(0, 0, 0, 1, 15, 17),
            Block.box(1, 1, 0, 15, 15, 3),
            Block.box(0, 15, 0, 16, 16, 17),
            Block.box(-1, -1, 16, 0, 19, 17),
            Block.box(16, -1, 16, 17, 19, 17),
            Block.box(-1, 16, 16, 17, 19, 17),
            Block.box(-1, -1, 16, 17, 0, 17));

    private static final VoxelShape SHAPE_WEST = VoxelShapes.or(
            Block.box(-1, 0, 1, 16, 1, 15),
            Block.box(-1, 0, 15, 16, 15, 16),
            Block.box(-1, 0, 0, 16, 15, 1),
            Block.box(13, 1, 1, 16, 15, 15),
            Block.box(-1, 15, 0, 16, 16, 16),
            Block.box(-1, -1, -1, 0, 19, 0),
            Block.box(-1, -1, 16, 0, 19, 17),
            Block.box(-1, 16, -1, 0, 19, 17),
            Block.box(-1, -1, -1, 0, 0, 17));

    private static final VoxelShape SHAPE_EAST = VoxelShapes.or(
            Block.box(0, 0, 1, 17, 1, 15),
            Block.box(0, 0, 15, 17, 15, 16),
            Block.box(0, 0, 0, 17, 15, 1),
            Block.box(0, 1, 1, 3, 15, 15),
            Block.box(0, 15, 0, 17, 16, 16),
            Block.box(16, -1, -1, 17, 19, 0),
            Block.box(16, -1, 16, 17, 19, 17),
            Block.box(16, 16, -1, 17, 19, 17),
            Block.box(16, -1, -1, 17, 0, 17));

    private static final VoxelShape SHAPE_UP = VoxelShapes.or(
            Block.box(1, 0, 1, 15, 1, 15),      // Bottom/floor of upward-facing bay.
            Block.box(0, 0, 0, 1, 16, 16),      // West wall.
            Block.box(15, 0, 0, 16, 16, 16),    // East wall.
            Block.box(0, 0, 0, 16, 16, 1),      // North wall.
            Block.box(0, 0, 15, 16, 16, 16));   // South wall; top stays open.

    private static final VoxelShape SHAPE_DOWN = VoxelShapes.or(
            Block.box(1, 15, 1, 15, 16, 15),    // Top/ceiling of downward-facing bay.
            Block.box(0, 0, 0, 1, 16, 16),      // West wall.
            Block.box(15, 0, 0, 16, 16, 16),    // East wall.
            Block.box(0, 0, 0, 16, 16, 1),      // North wall.
            Block.box(0, 0, 15, 16, 16, 16));   // South wall; bottom stays open.

    public BatteryChargerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATION, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(CHARGE_STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROTATION, POWERED, CHARGE_STAGE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        Direction facing = context.getNearestLookingDirection().getOpposite();
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROTATION, getPlacementRotation(context, facing))
                .setValue(POWERED, false)
                .setValue(CHARGE_STAGE, 0);
    }

    private static Direction getPlacementRotation(BlockItemUseContext context, Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            return Direction.NORTH;
        }

        Direction horizontal = context.getHorizontalDirection().getOpposite();
        return horizontal.getAxis().isHorizontal() ? horizontal : Direction.NORTH;
    }

    private static VoxelShape getDirectionalShape(Direction facing) {
        switch (facing) {
            case SOUTH:
                return SHAPE_SOUTH;
            case WEST:
                return SHAPE_WEST;
            case EAST:
                return SHAPE_EAST;
            case DOWN:
                return SHAPE_DOWN;
            case UP:
                return SHAPE_UP;
            case NORTH:
            default:
                return SHAPE_NORTH;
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
        return VoxelShapes.empty();
    }

    public static AxisAlignedBB getChargeBox(BlockPos pos, BlockState state) {
        /* Strict internal bay only. */
        return new AxisAlignedBB(
                pos.getX() + 0.08D,
                pos.getY() + 0.08D,
                pos.getZ() + 0.08D,
                pos.getX() + 0.92D,
                pos.getY() + 0.92D,
                pos.getZ() + 0.92D);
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
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.BATTERY_CHARGER.get().create();
    }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, world, pos, oldState, moving);
        if (!world.isClientSide) {
            world.updateNeighborsAt(pos, this);
            this.updateAntlineActivation(state, world, pos);
        }
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, world, pos, block, fromPos, moving);
        if (!world.isClientSide) {
            this.updateAntlineActivation(state, world, pos);
        }
    }

    @Override
    public void onAntlineActivation(boolean active, BlockState state, World world, BlockPos pos) {
        if (world == null || world.isClientSide) {
            return;
        }

        BlockState current = world.getBlockState(pos);
        if (current.getBlock() != this || !current.hasProperty(POWERED)) {
            return;
        }

        if (current.getValue(POWERED) != active) {
            world.setBlock(pos, current.setValue(POWERED, active), 3);
        }
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        /* Match Glacier's full-block laser emitter antline behavior. */
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader reader,
                                List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.battery_charger_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.battery_charger_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.battery_charger_3"));
    }
}
