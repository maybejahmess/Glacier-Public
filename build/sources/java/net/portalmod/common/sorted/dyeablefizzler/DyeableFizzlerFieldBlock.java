package net.portalmod.common.sorted.dyeablefizzler;

import net.glacier.util.DyedFizzlerContactUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer.Builder;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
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
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;

public class DyeableFizzlerFieldBlock extends DoubleBlock implements Fizzler {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");

    private final String colorName;

    public DyeableFizzlerFieldBlock(String colorName, Properties properties) {
        super(properties);
        this.colorName = colorName;
        this.registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.X)
                .setValue(ROTATED, false)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public String getColorName() {
        return colorName;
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
    public VoxelShape getFieldShape(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
                .add(7, 0, 0, 9, 16, 16)
                .build();

        Direction.Axis axis = state.getValue(AXIS);
        boolean rotated = state.getValue(ROTATED);

        Mat4 matrix = Mat4.identity();
        matrix.translate(new Vec3(.5));

        if (axis == Direction.Axis.X) matrix.rotateDeg(Vector3f.YP, 90);
        if (axis == Direction.Axis.Y) matrix.rotateDeg(Vector3f.XP, 90);
        if (rotated) matrix.rotateDeg(Vector3f.ZP, 90);

        matrix.translate(new Vec3(-.5));
        return group.transform(matrix).getShape();
    }

    @Override
    public Direction getUpperDirection(BlockState state) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean rotated = state.getValue(ROTATED);
        if (axis == Direction.Axis.Y) return rotated ? Direction.EAST : Direction.SOUTH;
        if (axis == Direction.Axis.X) return rotated ? Direction.SOUTH : Direction.UP;
        return rotated ? Direction.EAST : Direction.UP;
    }

    @Override
    public boolean isInsideField(AxisAlignedBB box, BlockPos pos, BlockState state) {
        return this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    @Override
    public boolean isActive(BlockState state) {
        return true;
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        DyedFizzlerContactUtil.handleTestElementInside(state, world, pos, entity);
    }

    public DyeableFizzlerEmitterTileEntity findController(World world, BlockPos pos, BlockState state) {
        Direction axisDirection = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        DyeableFizzlerEmitterTileEntity positive = scanForSharedController(world, pos, axisDirection);
        return positive != null ? positive : scanForSharedController(world, pos, axisDirection.getOpposite());
    }

    private DyeableFizzlerEmitterTileEntity scanForSharedController(World world, BlockPos start, Direction direction) {
        for (int i = 1; i <= DyeableFizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos check = start.relative(direction, i);
            BlockState checkState = world.getBlockState(check);

            if (checkState.getBlock() instanceof DyeableFizzlerEmitterBlock) {
                DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) checkState.getBlock();
                return emitter.getSharedController(world, check, checkState);
            }

            if (checkState.getBlock() instanceof DyeableFizzlerFieldBlock) continue;
            if (checkState.getMaterial().isReplaceable()) continue;
            break;
        }

        return null;
    }

    public boolean hasActiveConnection(World world, BlockPos pos, BlockState state) {
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        BlockState leftBlock = world.getBlockState(pos.relative(facing));
        BlockState rightBlock = world.getBlockState(pos.relative(facing.getOpposite()));
        return this.isValidConnection(state, leftBlock, facing)
                && this.isValidConnection(state, rightBlock, facing.getOpposite());
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos neighborPos, boolean b) {
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        BlockState leftBlock = world.getBlockState(pos.relative(facing));
        BlockState rightBlock = world.getBlockState(pos.relative(facing.getOpposite()));

        if (!this.isValidConnection(state, leftBlock, facing) || !this.isValidConnection(state, rightBlock, facing.getOpposite())) {
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor, Direction direction) {
        if (neighbor.getBlock() instanceof DyeableFizzlerFieldBlock) {
            DyeableFizzlerFieldBlock other = (DyeableFizzlerFieldBlock) neighbor.getBlock();
            return other.getColorName().equals(this.colorName)
                    && neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            DyeableFizzlerEmitterBlock other = (DyeableFizzlerEmitterBlock) neighbor.getBlock();
            return other.getColorName().equals(this.colorName)
                    && neighbor.getValue(DyeableFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(DyeableFizzlerEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(DyeableFizzlerEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(DyeableFizzlerEmitterBlock.ACTIVE);
        }

        return false;
    }
}
