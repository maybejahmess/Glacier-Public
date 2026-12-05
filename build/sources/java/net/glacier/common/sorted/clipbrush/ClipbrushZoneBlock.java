package net.glacier.common.sorted.clipbrush;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.glacier.network.ClipbrushNetwork;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;

/** Physical controller block for a virtual Clipbrush Zone. */
public class ClipbrushZoneBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty ENABLED = BooleanProperty.create("enabled");
    /** True once a boundary has been configured; drives the controller's null/on/off screen texture. */
    public static final BooleanProperty CONFIGURED = BooleanProperty.create("configured");

    public static final VoxelShape SHAPE_BASE = Block.box(1, 0, 1, 15, 5, 15);
    public static final VoxelShape SHAPE_X = VoxelShapes.or(SHAPE_BASE, Block.box(6, 5, 2, 10, 14, 14));
    public static final VoxelShape SHAPE_Z = VoxelShapes.or(SHAPE_BASE, Block.box(2, 5, 6, 14, 14, 10));

    public ClipbrushZoneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(AXIS, Direction.Axis.X)
                .setValue(ENABLED, true)
                .setValue(CONFIGURED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(AXIS, ENABLED, CONFIGURED);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? SHAPE_Z : SHAPE_X;
    }


    /** Wrench quick-edit path mirrors PortalMod's base Trigger: right-clicking the controller immediately enters the two-corner boundary selector. */
    @Override
    public ActionResultType use(BlockState state, net.minecraft.world.World level, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!WrenchItem.usedWrench(player, hand)) return ActionResultType.PASS;
        TileEntity tile = level.getBlockEntity(pos);
        if (!(tile instanceof ClipbrushZoneTileEntity)) return ActionResultType.PASS;

        // Start selection on the server, then open the live two-corner editor on the client.
        if (level.isClientSide) return ActionResultType.PASS;
        if (!(player instanceof ServerPlayerEntity)) return ActionResultType.PASS;

        if (ClipbrushNetwork.startSelection((ServerPlayerEntity)player, (ClipbrushZoneTileEntity)tile)) {
            WrenchItem.playUseSound(level, hit.getLocation());
        } else {
            WrenchItem.playFailSound(level, hit.getLocation());
        }
        return ActionResultType.SUCCESS;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.CLIPBRUSH_ZONE.get().create();
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return ModUtil.getRotationAmount(rotation) % 2 == 1 ? state.cycle(AXIS) : state;
    }

    /** Clipbrush Zones never emit redstone. */
    @Override
    public boolean isSignalSource(BlockState state) {
        return false;
    }
}
