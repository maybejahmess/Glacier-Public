package net.portalmod.common.sorted.physicsrepulsionfield;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer.Builder;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.util.Direction;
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
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

public class PhysicsRepulsionFieldFieldBlock extends DoubleBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");

    public PhysicsRepulsionFieldFieldBlock(Properties properties) {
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

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        // Physics Repulsion blocks physics/test elements, but players pass through.
        Entity entity = context.getEntity();
        if (entity instanceof PlayerEntity) {
            return VoxelShapes.empty();
        }

        if (!(level instanceof World) || !hasActiveConnection((World) level, pos, state)) {
            return VoxelShapes.empty();
        }

        return this.getFieldShape(state);
    }

    public VoxelShape getFieldShape(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
                .add(7, 0, 0, 9, 16, 16)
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
        if (neighbor.getBlock() instanceof PhysicsRepulsionFieldFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof PhysicsRepulsionFieldEmitterBlock) {
            return neighbor.getValue(PhysicsRepulsionFieldEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(PhysicsRepulsionFieldEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(PhysicsRepulsionFieldEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(PhysicsRepulsionFieldEmitterBlock.ACTIVE);
        }

        return false;
    }
}