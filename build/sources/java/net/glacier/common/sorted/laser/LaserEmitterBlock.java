package net.glacier.common.sorted.laser;

import net.glacier.init.SoundInit;
import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.antline.AntlineActivated;
import net.portalmod.common.sorted.antline.AntlineConnector;

import javax.annotation.Nullable;
import java.util.List;

public class LaserEmitterBlock extends Block implements AntlineConnector, AntlineActivated {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /* 4-way roll around the mounted face. */
    public static final DirectionProperty ROTATION = DirectionProperty.create("rotation", Direction.Plane.HORIZONTAL);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, -1, 16, 16, 0));
    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, 16, 16, 16, 17));
    private static final VoxelShape SHAPE_WEST = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(-1, 0, 0, 0, 16, 16));
    private static final VoxelShape SHAPE_EAST = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(16, 0, 0, 17, 16, 16));
    private static final VoxelShape SHAPE_DOWN = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, -1, 0, 16, 0, 16));
    private static final VoxelShape SHAPE_UP = VoxelShapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 16, 0, 16, 17, 16));

    public LaserEmitterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATION, Direction.NORTH)
                .setValue(POWERED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, ROTATION);
    }

    private static VoxelShape getDirectionalShape(Direction facing) {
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
        /* Emitters place by player look direction again, not by the clicked block face. */
        Direction facing = context.getNearestLookingDirection().getOpposite();

        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROTATION, getPlacementRotation(context, facing))
                .setValue(POWERED, true);
    }

    private Direction getPlacementRotation(BlockItemUseContext context, Direction facing) {
        if (isLoweredEmitterBlock() && facing.getAxis().isHorizontal()) {
            /* Side/wall lowered emitters now place in the normal orientation only. */
            return Direction.NORTH;
        }

        Direction horizontal = context.getHorizontalDirection().getOpposite();
        return horizontal.getAxis().isHorizontal() ? horizontal : Direction.NORTH;
    }

    protected boolean isLoweredEmitterBlock() {
        ResourceLocation id = this.getRegistryName();
        return id != null && id.getPath().contains("lowered");
    }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, world, pos, oldState, moving);
        if (!world.isClientSide) {
            // Forge calls onPlace again when this same laser emitter changes only its POWERED blockstate.
            TileEntity tile = world.getBlockEntity(pos);
            boolean newEmitterBlock = oldState.getBlock() != state.getBlock();
            if (newEmitterBlock && tile instanceof LaserEmitterTileEntity) {
                ((LaserEmitterTileEntity) tile).syncPowerStateFromWorld();
            }
            this.updateAntlineActivation(state, world, pos);
            LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
            if (newEmitterBlock && world.getBlockState(pos).getValue(POWERED)) {
                world.playSound((PlayerEntity) null, pos, SoundInit.LASER_EMITTER_ACTIVATE.get(), SoundCategory.BLOCKS, 0.3F, 1.0F);
            }
        }
    }

    @Override
    public void onRemove(BlockState state, World world, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            TileEntity tile = world.getBlockEntity(pos);
            if (tile instanceof LaserEmitterTileEntity) {
                ((LaserEmitterTileEntity) tile).clearTargets();
            }
            if (!world.isClientSide) {
                LaserAntlineUtil.removeAntlinesMountedOnLaserBlock(world, pos);
            }
        }
        super.onRemove(state, world, pos, newState, moving);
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
        return TileEntityTypeInit.LASER_EMITTER.get().create();
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (WrenchItem.usedWrench(player, hand)
                && player.isShiftKeyDown()
                && isLoweredEmitterBlock()
                && state.getValue(FACING).getAxis().isHorizontal()) {
            Direction current = state.getValue(ROTATION);
            Direction next = getNextWallLoweredRotation(current);

            if (!world.isClientSide) {
                world.setBlock(pos, state.setValue(ROTATION, next), 3);

                TileEntity tile = world.getBlockEntity(pos);
                if (tile instanceof LaserEmitterTileEntity) {
                    ((LaserEmitterTileEntity) tile).refreshNow();
                }

                player.displayClientMessage(new TranslationTextComponent(getWallLoweredRotationMessage(next)), true);
                WrenchItem.playUseSound(world, hit.getLocation());
            }

            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (WrenchItem.usedWrench(player, hand)) {
            TileEntity tile = world.getBlockEntity(pos);
            if (tile instanceof LaserEmitterTileEntity) {
                boolean enabled = ((LaserEmitterTileEntity) tile).toggleManualEnabled();
                if (!world.isClientSide) {
                    player.displayClientMessage(new TranslationTextComponent(enabled
                            ? "actionbar.glacier.laser_emitter.enabled"
                            : "actionbar.glacier.laser_emitter.disabled"), true);
                    WrenchItem.playUseSound(world, hit.getLocation());
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
        }

        return ActionResultType.PASS;
    }

    private static Direction getNextWallLoweredRotation(Direction current) {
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

    private static String getWallLoweredRotationMessage(Direction rotation) {
        switch (rotation) {
            case EAST:
                return "actionbar.glacier.laser_emitter_lowered.rotated_right";
            case SOUTH:
                return "actionbar.glacier.laser_emitter_lowered.flipped";
            case WEST:
                return "actionbar.glacier.laser_emitter_lowered.rotated_left";
            case NORTH:
            default:
                return "actionbar.glacier.laser_emitter_lowered.normal";
        }
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        /* Match LaserCatcherBlock/LaserRelayBlock: let the base block run its normal neighbor handling first, then refresh Glacier's antline bridge. */
        super.neighborChanged(state, world, pos, block, fromPos, moving);

        TileEntity tile = world.getBlockEntity(pos);
        if (tile instanceof LaserEmitterTileEntity) {
            ((LaserEmitterTileEntity) tile).refreshPowerControlsNow();
            ((LaserEmitterTileEntity) tile).refreshNow();
        }
        if (!world.isClientSide) {
            this.updateAntlineActivation(state, world, pos);
            LaserAntlineUtil.updateAntlineNeighbors(world, pos, state.getBlock());
        }
    }

    @Override
    public void onAntlineActivation(boolean active, BlockState state, World world, BlockPos pos) {
        TileEntity tile = world.getBlockEntity(pos);
        if (tile instanceof LaserEmitterTileEntity) {
            ((LaserEmitterTileEntity) tile).setDirectAntlinePowerOff(active);
        }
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
    public boolean ignoreAntlineActivationFromBlock(BlockState state) {
        return LaserAntlineUtil.isLaserElement(state);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader, List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_3"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_4"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_5"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_6"));
        if (isLoweredEmitterBlock()) {
            list.add(new TranslationTextComponent("tooltip.glacier.lowered_laser_wrench_rotation"));
        }
    }
}
