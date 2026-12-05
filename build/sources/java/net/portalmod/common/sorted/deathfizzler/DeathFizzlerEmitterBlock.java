package net.portalmod.common.sorted.deathfizzler;

import net.glacier.util.IcePickConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer.Builder;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.glacier.util.GlacierDamageSources;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.entities.TestElementEntity;
import net.glacier.init.TileEntityTypeInit;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

public class DeathFizzlerEmitterBlock extends DoubleBlock implements Fizzler {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public DeathFizzlerEmitterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATED, false)
                .setValue(ACTIVE, false)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public VoxelShapeGroup getShapeGroup(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
            .add(0, 0, 3, 1, 16, 13)
            .addPart("active", VoxelShapes.or(
                    Block.box(1, 0, 5, 3, 16, 11),
                    Block.box(1, 0, 6.5, 4.5, 15, 9.5)))
            .addPart("field", 0,0,7,16,16,9)
            .build();

        Direction facing = state.getValue(FACING);
        boolean rotated = state.getValue(ROTATED);
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;

        Mat4 matrix = Mat4.identity();
        matrix.translate(new Vec3(.5));

        if (facing.getAxis() == Direction.Axis.Y) {
            matrix.rotateDeg(Vector3f.ZP, facing == Direction.UP ? 90 : -90);

            if (!rotated) {
                matrix.rotateDeg(Vector3f.XP, facing == Direction.UP ? -90 : 90);
            }

            if (!lower ^ facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
                matrix.scale(1, -1, 1);
            }
        } else {
            int angle = facing.get2DDataValue() * -90 - 90;
            matrix.rotateDeg(Vector3f.YP, angle);

            if (rotated) {
                matrix.rotateDeg(Vector3f.XP, -90);

                if (facing.getAxis() == Direction.Axis.X ^ facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
                    matrix.scale(1, -1, 1);
                }
            }

            if (lower) {
                matrix.scale(1, -1, 1);
            }
        }

        matrix.translate(new Vec3(-.5));

        return group.transform(matrix);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return this.getShapeGroup(state).getVariant(state.getValue(ACTIVE) ? "active" : "");
    }

    @Override
    public VoxelShape getFieldShape(BlockState state) {
        return this.getShapeGroup(state).getPart("field");
    }

    @Override
    public Direction getUpperDirection(BlockState state) {
        Direction.Axis axis = state.getValue(FACING).getAxis();
        boolean rotated = state.getValue(ROTATED);

        if (axis == Direction.Axis.Y) {
            return rotated ? Direction.EAST : Direction.SOUTH;
        }

        if (axis == Direction.Axis.X) {
            return rotated ? Direction.SOUTH : Direction.UP;
        }

        return rotated ? Direction.EAST : Direction.UP;
    }

    @Override
    public boolean isInsideField(AxisAlignedBB box, BlockPos pos, BlockState state) {
        return state.getValue(DeathFizzlerEmitterBlock.ACTIVE) && this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    @Override
    public boolean isActive(BlockState state) {
        return state.getValue(ACTIVE);
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide) return;
        if (!this.isInsideField(entity.getBoundingBox(), pos, state)) return;

        if (entity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) entity;
            if (!player.isCreative()) {
                player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
            }
            return;
        }

        if (entity instanceof TestElementEntity && !IcePickConfig.ignoresFizzlers(entity) && !isFizzleProofCube(entity)) {
            ((TestElementEntity) entity).onTouchingFizzler();
        }
    }

    private boolean isFizzleProofCube(Entity entity) {
        ResourceLocation id = entity.getType().getRegistryName();
        return id != null && id.getPath().contains("fizzle_proof_cube");
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos neighborPos, boolean b) {
        if (state.getValue(ACTIVE)) {
            Direction direction = state.getValue(FACING);
            BlockState neighbor = world.getBlockState(pos.relative(direction));
            if (!this.isValidConnection(state, neighbor)) {
                this.setBlockStateValue(ACTIVE, false, state, world, pos);
                this.updateAllNeighbors(world, pos, state);
            }
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor) {
        if (neighbor.getBlock() instanceof DeathFizzlerFieldBlock) {
            return neighbor.getValue(DeathFizzlerFieldBlock.AXIS) == state.getValue(FACING).getAxis()
                    && neighbor.getValue(DeathFizzlerFieldBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(DeathFizzlerFieldBlock.HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof DeathFizzlerEmitterBlock) {
            return neighbor.getValue(FACING) == state.getValue(FACING).getOpposite()
                    && neighbor.getValue(HALF) == state.getValue(HALF)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(ACTIVE);
        }

        return false;
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockState state = this.defaultBlockState().setValue(FACING, clickedFace);

        // Floor / ceiling.
        if (clickedFace.getAxis() == Direction.Axis.Y) {
            boolean rotated = context.getHorizontalDirection().getAxis() == Direction.Axis.X;
            Optional<DoubleBlockHalf> half = getPlacementHalf(context, Direction.fromAxisAndDirection(
                    context.getHorizontalDirection().getAxis(), Direction.AxisDirection.POSITIVE));

            if (!half.isPresent()) return null;

            return state
                    .setValue(HALF, half.get())
                    .setValue(ROTATED, rotated);
        }

        // Wall.

        PlayerEntity player = context.getPlayer();
        boolean prefersHorizontal = player != null && player.isShiftKeyDown();

        // Check what placements are possible.
        Optional<DoubleBlockHalf> verticalTopHalf = getPlacementHalf(context, Direction.UP);
        Optional<DoubleBlockHalf> horizontalTopHalf = getPlacementHalf(context, Direction.fromAxisAndDirection(clickedFace.getClockWise().getAxis(), Direction.AxisDirection.POSITIVE));

        if (!verticalTopHalf.isPresent() && !horizontalTopHalf.isPresent()) {
            // Neither is possible.
            return null;
        }

        boolean willBeHorizontal = prefersHorizontal && horizontalTopHalf.isPresent() || !verticalTopHalf.isPresent();

        return state
                .setValue(HALF, willBeHorizontal ? horizontalTopHalf.get() : verticalTopHalf.get())
                .setValue(ROTATED, willBeHorizontal);
    }

    @Override
    public boolean lookDirectionInfluencesLocation() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, ROTATED, ACTIVE, HALF);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        // Exists only on ONE side of the fizzler duo, handling both sides.
        return this.isMainBlock(state) && state.getValue(FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return this.hasTileEntity(state) ? TileEntityTypeInit.DEATH_FIZZLER_EMITTER.get().create() : null;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction upperDirection = getUpperDirection(state);
        Direction facing = state.getValue(FACING);

        if (facing.getAxis().isVertical() && ModUtil.getRotationAmount(rotation) % 2 == 1) {
            state = state.cycle(ROTATED);
        }

        if (upperDirection.getAxisDirection() != rotation.rotate(upperDirection).getAxisDirection()) {
            state = state.cycle(HALF);
        }

        return state.setValue(FACING, rotation.rotate(facing));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction upperDirection = getUpperDirection(state);
        Direction facing = state.getValue(FACING);

        if (mirror.mirror(upperDirection) != upperDirection) {
            state = state.cycle(HALF);
        }

        if (mirror.mirror(facing) != facing) {
            state = state.setValue(FACING, facing.getOpposite());
        }

        return state;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader, List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_3"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_4"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_5"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_6"));
        list.add(new TranslationTextComponent("tooltip.glacier.death_fizzler_emitter_7"));
    }
}
