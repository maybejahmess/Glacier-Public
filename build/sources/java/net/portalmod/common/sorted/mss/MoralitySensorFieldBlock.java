package net.portalmod.common.sorted.mss;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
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
import net.portalmod.common.blocks.PortalableBlock;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;

/** Stable 1.16.5 morality sensor field: reports the controller-selected target mode. */
public class MoralitySensorFieldBlock extends DoubleBlock implements AntlineActivator, PortalableBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final BooleanProperty ROOF_MOUNTED = BooleanProperty.create("roof_mounted");
    public static final DirectionProperty MOUNTED_SIDE = DirectionProperty.create("mounted_side", Direction.values());

    public MoralitySensorFieldBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.X)
                .setValue(ROTATED, false)
                .setValue(POWERED, false)
                .setValue(ROOF_MOUNTED, false)
                .setValue(MOUNTED_SIDE, Direction.DOWN)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    public boolean isPortalableOnFace(BlockState state, Direction face) {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(AXIS, ROTATED, HALF, POWERED, ROOF_MOUNTED, MOUNTED_SIDE);
    }


    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return VoxelShapes.empty();
    }

    public VoxelShape getFieldShape(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder().add(7, 0, 0, 9, 16, 16).build();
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

    private AxisAlignedBB getSensorDetectionBox(BlockState state, BlockPos pos) {
        VoxelShape shape = getFieldShape(state);
        if (shape == null || shape.isEmpty()) {
            return new AxisAlignedBB(pos).inflate(0.02D);
        }

        AxisAlignedBB field = shape.bounds().move(pos);
        double sizeX = field.getXsize();
        double sizeY = field.getYsize();
        double sizeZ = field.getZsize();
        double smallest = Math.min(sizeX, Math.min(sizeY, sizeZ));
        double epsilon = 1.0E-5D;
        double inflateX = sizeX <= smallest + epsilon ? 0.02D : 0.35D;
        double inflateY = sizeY <= smallest + epsilon ? 0.02D : 0.35D;
        double inflateZ = sizeZ <= smallest + epsilon ? 0.02D : 0.35D;
        return new AxisAlignedBB(
                field.minX - inflateX, field.minY - inflateY, field.minZ - inflateZ,
                field.maxX + inflateX, field.maxY + inflateY, field.maxZ + inflateZ);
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
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide) return;
        // Expand only along the two in-plane axes.
        AxisAlignedBB entityBox = entity.getBoundingBox();
        if (!getSensorDetectionBox(state, pos).intersects(entityBox)) return;

        MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
        if (controller == null) return;
        if (entity instanceof PlayerEntity) {
            controller.onPlayerInside((PlayerEntity) entity);
        } else {
            controller.onEntityInside(entity);
        }
    }

    public MoralitySensorEmitterTileEntity findController(World world, BlockPos fieldPos, BlockState fieldState) {
        /* Resolve only the controller that owns this exact contiguous field span. */
        BlockPos mainFieldPos = getMainPosition(fieldState, fieldPos);
        Direction.Axis axis = fieldState.getValue(AXIS);
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Direction negative = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);

        MoralitySensorEmitterTileEntity positiveController = scanContiguousSpanForController(
                world, mainFieldPos, fieldState, positive);
        if (positiveController != null) return positiveController;

        return scanContiguousSpanForController(world, mainFieldPos, fieldState, negative);
    }

    private MoralitySensorEmitterTileEntity scanContiguousSpanForController(World world, BlockPos mainFieldPos,
                                                                            BlockState fieldState, Direction dir) {
        Direction expectedUp = getUpperDirection(fieldState);
        boolean expectedRotated = fieldState.getValue(ROTATED);

        for (int dist = 1; dist <= MoralitySensorEmitterTileEntity.MAX_DISTANCE; dist++) {
            BlockPos candidate = mainFieldPos.relative(dir, dist);
            BlockState candidateState = world.getBlockState(candidate);

            if (candidateState.getBlock() instanceof MoralitySensorFieldBlock) {
                if (candidateState.getValue(AXIS) != fieldState.getValue(AXIS)
                        || candidateState.getValue(ROTATED) != expectedRotated
                        || candidateState.getValue(HALF) != DoubleBlockHalf.LOWER) {
                    return null;
                }

                BlockPos upperPos = candidate.relative(expectedUp);
                BlockState upperState = world.getBlockState(upperPos);
                if (!(upperState.getBlock() instanceof MoralitySensorFieldBlock)
                        || upperState.getValue(AXIS) != fieldState.getValue(AXIS)
                        || upperState.getValue(ROTATED) != expectedRotated
                        || upperState.getValue(HALF) != DoubleBlockHalf.UPPER) {
                    return null;
                }
                continue;
            }

            if (candidateState.getBlock() instanceof MoralitySensorEmitterBlock) {
                MoralitySensorEmitterBlock emitterBlock = (MoralitySensorEmitterBlock) candidateState.getBlock();
                boolean exactEndpoint = candidateState.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                        && candidateState.getValue(MoralitySensorEmitterBlock.FACING) == dir.getOpposite()
                        && candidateState.getValue(MoralitySensorEmitterBlock.ROTATED) == expectedRotated
                        && emitterBlock.getUpperDirection(candidateState) == expectedUp;
                if (!exactEndpoint) return null;

                return emitterBlock.findOwnController(world, candidate, candidateState);
            }

            // Air, walls, different fields, and unrelated emitters terminate this span.
            return null;
        }

        return null;
    }

    @Override
    public void playerWillDestroy(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClientSide) {
            MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
            if (controller != null && controller.hasKnownCompletedSpan()) {
                controller.shutDownSensorFromBrokenField();
            }
        }

        super.playerWillDestroy(world, pos, state, player);
    }

    private MoralitySensorEmitterTileEntity tileAt(World world, BlockPos pos) {
        net.minecraft.tileentity.TileEntity te = world.getBlockEntity(pos);
        return te instanceof MoralitySensorEmitterTileEntity ? (MoralitySensorEmitterTileEntity) te : null;
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos neighborPos, boolean b) {
        if (world.isClientSide) return;

        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        BlockState left = world.getBlockState(pos.relative(facing));
        BlockState right = world.getBlockState(pos.relative(facing.getOpposite()));

        if (!isValidConnection(state, left, facing) || !isValidConnection(state, right, facing.getOpposite())) {
            MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
            if (controller != null) {
                controller.shutDownSensorFromBrokenField();
            } else {
                // Fizzler-style fallback: at least remove this double-height field piece, then let neighboring field blocks also receive updates and clean themselves.
                removeSelfAndPair(world, pos, state);
                world.updateNeighborsAt(pos.relative(facing), this);
                world.updateNeighborsAt(pos.relative(facing.getOpposite()), this);
            }
        }
    }

    private void removeSelfAndPair(World world, BlockPos pos, BlockState state) {
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        Direction up = getUpperDirection(state);
        BlockPos pair = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.relative(up) : pos.relative(up.getOpposite());
        if (world.getBlockState(pair).getBlock() instanceof MoralitySensorFieldBlock) {
            world.setBlock(pair, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor, Direction direction) {
        if (neighbor.getBlock() instanceof MoralitySensorFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }
        if (neighbor.getBlock() instanceof MoralitySensorEmitterBlock) {
            return neighbor.getValue(MoralitySensorEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(MoralitySensorEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(MoralitySensorEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(MoralitySensorEmitterBlock.ACTIVE);
        }
        return false;
    }

    @Override
    public boolean isAntlineActive(BlockState state) {
        return state.getValue(POWERED);
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        // Set from the emitter so the field knows which way it faces.
        if (state.hasProperty(MOUNTED_SIDE)) {
            return state.getValue(MOUNTED_SIDE);
        }

        // Backward fallback for older placed fields before MOUNTED_SIDE existed.
        if (state.hasProperty(ROOF_MOUNTED) && state.getValue(ROOF_MOUNTED)) {
            return Direction.UP;
        }

        return Direction.DOWN;
    }









    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return direction.getAxis() != getHorsedOn(state).getAxis();
    }










}
