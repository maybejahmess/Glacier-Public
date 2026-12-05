package net.portalmod.common.sorted.lettering;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.DyeColor;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class LetteringBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final double THICKNESS = 1.0D;

    private final String letterId;

    public LetteringBlock(String letterId, Properties properties) {
        super(properties);
        this.letterId = letterId;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public String getLetterId() {
        return letterId;
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        // Is placed in the air space beside the clicked block.
        return this.defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }
    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        // CD4017BE_lib is optional for Glacier to load, but required for advanced lettering.
        int scale = 16;
        int offsetX = 0;
        int offsetY = 0;

        if (LetteringCD4017BECompat.allowMicroPlacement()) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof LetteringTileEntity) {
                LetteringTileEntity lettering = (LetteringTileEntity) te;
                scale = clampShape(lettering.getScale(), 1, 16);
                offsetX = clampShape(lettering.getOffsetX(), 0, 16 - scale);
                offsetY = clampShape(lettering.getOffsetY(), 0, 16 - scale);
            }
        }

        return shapeForFace(state.getValue(FACING), offsetX, offsetY, scale);
    }



    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        // Decorative lettering should not block players, cubes, or portal behavior.
        return VoxelShapes.empty();
    }

    private static VoxelShape shapeForFace(Direction facing, int offsetX, int offsetY, int scale) {
        double minA = offsetX;
        double maxA = offsetX + scale;
        double minB = offsetY;
        double maxB = offsetY + scale;

        switch (facing) {
            case SOUTH:
                return Block.box(minA, minB, 16.0D - THICKNESS, maxA, maxB, 16.0D);
            case EAST:
                return Block.box(16.0D - THICKNESS, minB, minA, 16.0D, maxB, maxA);
            case WEST:
                return Block.box(0.0D, minB, minA, THICKNESS, maxB, maxA);
            case UP:
                return Block.box(minA, 16.0D - THICKNESS, minB, maxA, 16.0D, maxB);
            case DOWN:
                return Block.box(minA, 0.0D, minB, maxA, THICKNESS, maxB);
            case NORTH:
            default:
                return Block.box(minA, minB, 0.0D, maxA, maxB, THICKNESS);
        }
    }

    private static int clampShape(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return TileEntityTypeInit.LETTERING.get().create();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        TileEntity te = world.getBlockEntity(pos);
        if (te instanceof LetteringTileEntity) {
            int scale = LetteringCD4017BECompat.allowMicroPlacement() ? LetteringBlockItem.getScale(stack) : 16;
            ((LetteringTileEntity) te).setup(this.letterId, scale, 0, 0);
        }
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        TileEntity te = world.getBlockEntity(pos);
        if (!(te instanceof LetteringTileEntity)) {
            return ActionResultType.PASS;
        }

        LetteringTileEntity lettering = (LetteringTileEntity) te;

        if (stack.getItem() instanceof DyeItem) {
            DyeColor color = DyedFizzlerUtil.getDyeColor(stack);
            if (!world.isClientSide) {
                lettering.setColor(color);
                if (!player.isCreative()) stack.shrink(1);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (stack.getItem() == Items.GLOWSTONE_DUST) {
            if (!world.isClientSide) {
                boolean wasGlowing = lettering.isGlowing();
                lettering.toggleGlowing();
                if (!wasGlowing && !player.isCreative()) stack.shrink(1);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return ActionResultType.PASS;
    }
}
