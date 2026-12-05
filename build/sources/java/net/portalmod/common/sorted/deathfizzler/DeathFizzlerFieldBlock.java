package net.portalmod.common.sorted.deathfizzler;

import net.glacier.util.IcePickConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer.Builder;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.glacier.util.GlacierDamageSources;
import net.minecraft.util.ResourceLocation;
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
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;

public class DeathFizzlerFieldBlock extends DoubleBlock implements Fizzler {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");

    public DeathFizzlerFieldBlock(Properties properties) {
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
        if (world.isClientSide) return;
        if (!hasActiveConnection(world, pos, state)) return;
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
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        BlockState leftBlock = world.getBlockState(pos.relative(facing));
        BlockState rightBlock = world.getBlockState(pos.relative(facing.getOpposite()));

        if (!this.isValidConnection(state, leftBlock, facing) || !(this.isValidConnection(state, rightBlock, facing.getOpposite()))) {
            world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor, Direction direction) {
        if (neighbor.getBlock() instanceof DeathFizzlerFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof DeathFizzlerEmitterBlock) {
            return neighbor.getValue(DeathFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(DeathFizzlerEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(DeathFizzlerEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(DeathFizzlerEmitterBlock.ACTIVE);
        }

        return false;
    }
}