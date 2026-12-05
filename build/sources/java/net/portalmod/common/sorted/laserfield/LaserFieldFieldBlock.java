package net.portalmod.common.sorted.laserfield;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer.Builder;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.glacier.util.GlacierDamageSources;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;

public class LaserFieldFieldBlock extends DoubleBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");

    public LaserFieldFieldBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.X)
                .setValue(ROTATED, false)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(AXIS, ROTATED, HALF);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return VoxelShapes.empty();
    }

    public VoxelShape getFieldShape(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
                .add(6, 0, 0, 10, 16, 16)
                .build();

        Direction.Axis axis = state.getValue(AXIS);
        boolean rotated = state.getValue(ROTATED);

        Mat4 matrix = Mat4.identity();
        matrix.translate(new Vec3(.5));

        if (axis == Direction.Axis.X) {
            matrix.rotateDeg(Vector3f.YP, 90);
        }

        if (axis == Direction.Axis.Y) {
            matrix.rotateDeg(Vector3f.XP, 90);
        }

        if (rotated) {
            matrix.rotateDeg(Vector3f.ZP, 90);
        }

        matrix.translate(new Vec3(-.5));

        return group.transform(matrix).getShape();
    }


    private boolean hasActiveConnection(World world, BlockPos pos, BlockState state) {
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        return isValidConnection(state, world.getBlockState(pos.relative(facing)), facing)
                && isValidConnection(state, world.getBlockState(pos.relative(facing.getOpposite())), facing.getOpposite());
    }

    @Override
    public Direction getUpperDirection(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean rotated = state.getValue(ROTATED);

        if (axis == Direction.Axis.Y) {
            return rotated ? Direction.EAST : Direction.SOUTH;
        }

        if (axis == Direction.Axis.X) {
            return rotated ? Direction.SOUTH : Direction.UP;
        }

        return rotated ? Direction.EAST : Direction.UP;
    }

    public boolean isInsideField(AxisAlignedBB box, BlockPos pos, BlockState state) {
        return this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    public boolean isActive(BlockState state) {
        return true;
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide) return;
        if (!(entity instanceof PlayerEntity)) return;
        if (!hasActiveConnection(world, pos, state)) return;
        if (!this.isInsideField(entity.getBoundingBox(), pos, state)) return;

        PlayerEntity player = (PlayerEntity) entity;
        if (!player.isCreative()) {
            player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
        }
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos neighborPos, boolean b) {
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        BlockState leftBlock = world.getBlockState(pos.relative(facing));
        BlockState rightBlock = world.getBlockState(pos.relative(facing.getOpposite()));

        if (!this.isValidConnection(state, leftBlock, facing) || !(this.isValidConnection(state, rightBlock, facing.getOpposite()))) {
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor, Direction direction) {
        if (neighbor.getBlock() instanceof LaserFieldFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof LaserFieldEmitterBlock) {
            return neighbor.getValue(LaserFieldEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(LaserFieldEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(LaserFieldEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(LaserFieldEmitterBlock.ACTIVE);
        }

        return false;
    }
}