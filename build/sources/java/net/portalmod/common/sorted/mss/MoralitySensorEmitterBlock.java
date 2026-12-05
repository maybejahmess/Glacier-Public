package net.portalmod.common.sorted.mss;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.util.ITooltipFlag;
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
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.blocks.PortalableBlock;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/** Stable 1.16.5 Morality Sensitivity Sensor emitter. */
public class MoralitySensorEmitterBlock extends DoubleBlock implements AntlineActivator, PortalableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    public MoralitySensorEmitterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATED, false)
                .setValue(ACTIVE, false)
                .setValue(POWERED, false)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public VoxelShapeGroup getShapeGroup(BlockState state) {
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
                .add(0, 0, 3, 1, 16, 13)
                .addPart("active", VoxelShapes.or(
                        Block.box(1, 0, 5, 3, 16, 11),
                        Block.box(1, 0, 6.5, 4.5, 15, 9.5)))
                .addPart("field", 0, 0, 7, 16, 16, 9)
                .build();

        Direction facing = state.getValue(FACING);
        boolean rotated = state.getValue(ROTATED);
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;

        Mat4 matrix = Mat4.identity();
        matrix.translate(new Vec3(.5));

        if (facing.getAxis() == Direction.Axis.Y) {
            matrix.rotateDeg(Vector3f.ZP, facing == Direction.UP ? 90 : -90);
            if (!rotated) matrix.rotateDeg(Vector3f.XP, facing == Direction.UP ? -90 : 90);
            if (!lower ^ facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) matrix.scale(1, -1, 1);
        } else {
            int angle = facing.get2DDataValue() * -90 - 90;
            matrix.rotateDeg(Vector3f.YP, angle);
            if (rotated) {
                matrix.rotateDeg(Vector3f.XP, -90);
                if (facing.getAxis() == Direction.Axis.X ^ facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
                    matrix.scale(1, -1, 1);
                }
            }
            if (lower) matrix.scale(1, -1, 1);
        }

        matrix.translate(new Vec3(-.5));
        return group.transform(matrix);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return getShapeGroup(state).getVariant(state.getValue(ACTIVE) ? "active" : "");
    }

    public VoxelShape getFieldShape(BlockState state) {
        return getShapeGroup(state).getPart("field");
    }


    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide) return;
        if (!state.getValue(ACTIVE)) return;

        // Keep generous edge coverage along the sensor plane, but do not inflate a full block along its normal.
        if (!getSensorDetectionBox(state, pos).intersects(entity.getBoundingBox())) return;

        MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
        if (controller == null) return;
        if (entity instanceof PlayerEntity) {
            controller.onPlayerInside((PlayerEntity) entity);
        } else {
            controller.onEntityInside(entity);
        }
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
        Direction.Axis axis = state.getValue(FACING).getAxis();
        boolean rotated = state.getValue(ROTATED);
        if (axis == Direction.Axis.Y) return rotated ? Direction.EAST : Direction.SOUTH;
        if (axis == Direction.Axis.X) return rotated ? Direction.SOUTH : Direction.UP;
        return rotated ? Direction.EAST : Direction.UP;
    }

    @Override
    public boolean isPortalableOnFace(BlockState state, Direction face) {
        return false;
    }

    /** Morality Sensors are redstone reset targets, not redstone power sources. */
    @Override
    public boolean isSignalSource(BlockState state) {
        return false;
    }

    @Override
    public int getSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return 0;
    }

    @Override
    public int getDirectSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, IBlockReader world, BlockPos pos, @Nullable Direction side) {
        // Keep the redstone-wire input connection.
        return true;
    }

    @Override
    public boolean isAntlineActive(BlockState state) {
        return state.getValue(ACTIVE) && state.getValue(POWERED);
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        // FACING is the direction pointing away from the support surface toward the matching emitter/field span.
        return state.getValue(FACING).getOpposite();
    }






    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return direction.getAxis() != getHorsedOn(state).getAxis();
    }





    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!WrenchItem.usedWrench(player, hand)) {
            return ActionResultType.PASS;
        }

        MoralitySensorEmitterTileEntity controller = findController(world, pos, state);

        if (controller == null) {
            if (!world.isClientSide) {
                player.displayClientMessage(new TranslationTextComponent("message.glacier.mortality_sensitive_sensor.no_controller"), true);
                WrenchItem.playFailSound(world, hit.getLocation());
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (!world.isClientSide) {
            if (player.isShiftKeyDown()) {
                Boolean powered = controller.togglePoweredByWrench();
                if (powered != null) {
                    player.displayClientMessage(new TranslationTextComponent(powered ? "message.glacier.mortality_sensitive_sensor.power.red" : "message.glacier.mortality_sensitive_sensor.power.green"), true);
                    WrenchItem.playUseSound(world, hit.getLocation());
                } else {
                    player.displayClientMessage(new TranslationTextComponent("message.glacier.mortality_sensitive_sensor.cannot_toggle"), true);
                    WrenchItem.playFailSound(world, hit.getLocation());
                }
            } else {
                MoralitySensorEmitterTileEntity.DetectionMode mode = controller.toggleDetectionModeByWrench();
                player.displayClientMessage(new TranslationTextComponent(mode == MoralitySensorEmitterTileEntity.DetectionMode.PLAYERS ? "message.glacier.mortality_sensitive_sensor.mode.players" : "message.glacier.mortality_sensitive_sensor.mode.entities"), true);
                WrenchItem.playUseSound(world, hit.getLocation());
            }
        }

        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    public MoralitySensorEmitterTileEntity findController(World world, BlockPos pos, BlockState state) {
        // Always resolve the clicked emitter half to its real DoubleBlock main position first.
        MoralitySensorEmitterTileEntity local = tileAtOwnEmitter(world, pos, state);
        if (local != null) return local;

        // Scan from the clicked emitter's main position so upper/lower halves, horizontal placements, floor sensors, wall sensors.
        BlockPos mainPos = getMainPosition(state, pos);
        Direction facing = state.getValue(FACING);

        MoralitySensorEmitterTileEntity found = scanForController(world, mainPos, facing);
        if (found != null) return found;

        return scanForController(world, mainPos, facing.getOpposite());
    }

    private MoralitySensorEmitterTileEntity scanForController(World world, BlockPos start, Direction dir) {
        for (int i = 1; i <= MoralitySensorEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos check = start.relative(dir, i);
            BlockState checkState = world.getBlockState(check);

            if (checkState.getBlock() instanceof MoralitySensorEmitterBlock) {
                MoralitySensorEmitterTileEntity te = ((MoralitySensorEmitterBlock) checkState.getBlock())
                        .tileAtOwnEmitter(world, check, checkState);
                if (te != null) return te;

                // Do not stop here.
                continue;
            }

            if (checkState.getBlock() instanceof MoralitySensorFieldBlock) {
                continue;
            }

            if (checkState.getMaterial().isReplaceable()) {
                continue;
            }

            break;
        }

        return null;
    }

    public MoralitySensorEmitterTileEntity findOwnController(World world, BlockPos pos, BlockState state) {
        return tileAtOwnEmitter(world, pos, state);
    }

    private MoralitySensorEmitterTileEntity tileAtOwnEmitter(World world, BlockPos pos, BlockState state) {
        // DoubleBlock already knows which way the upper half is for every direction/rotation.
        BlockPos mainPos = getMainPosition(state, pos);

        MoralitySensorEmitterTileEntity main = tileAt(world, mainPos);
        if (main != null) return main;

        Direction upperDirection = getUpperDirection(state);
        MoralitySensorEmitterTileEntity upper = tileAt(world, mainPos.relative(upperDirection));
        if (upper != null) return upper;

        return null;
    }

    private MoralitySensorEmitterTileEntity tileAt(World world, BlockPos pos) {
        TileEntity te = world.getBlockEntity(pos);
        return te instanceof MoralitySensorEmitterTileEntity ? (MoralitySensorEmitterTileEntity) te : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockState state = defaultBlockState().setValue(FACING, clickedFace);

        if (clickedFace.getAxis() == Direction.Axis.Y) {
            boolean rotated = context.getHorizontalDirection().getAxis() == Direction.Axis.X;
            Optional<DoubleBlockHalf> half = getPlacementHalf(context, Direction.fromAxisAndDirection(
                    context.getHorizontalDirection().getAxis(), Direction.AxisDirection.POSITIVE));
            if (!half.isPresent()) return null;
            return state.setValue(HALF, half.get()).setValue(ROTATED, rotated);
        }

        PlayerEntity player = context.getPlayer();
        boolean prefersHorizontal = player != null && player.isShiftKeyDown();
        Optional<DoubleBlockHalf> verticalTopHalf = getPlacementHalf(context, Direction.UP);
        Optional<DoubleBlockHalf> horizontalTopHalf = getPlacementHalf(context, Direction.fromAxisAndDirection(
                clickedFace.getClockWise().getAxis(), Direction.AxisDirection.POSITIVE));

        if (!verticalTopHalf.isPresent() && !horizontalTopHalf.isPresent()) return null;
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
    public void playerWillDestroy(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClientSide && state.getValue(ACTIVE)) {
            /* Shut the completed span down while the endpoint controller still exists. */
            MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
            if (controller != null && controller.hasKnownCompletedSpan()) {
                controller.shutDownSensorFromBrokenField();
            }
        }

        super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block, BlockPos neighborPos, boolean b) {
        if (world.isClientSide || !state.getValue(ACTIVE)) return;

        Direction direction = state.getValue(FACING);
        BlockState neighbor = world.getBlockState(pos.relative(direction));

        if (!isValidConnection(state, neighbor)) {
            MoralitySensorEmitterTileEntity controller = findController(world, pos, state);
            if (controller != null) {
                controller.shutDownSensorFromBrokenField();
            } else {
                BlockState off = state.setValue(ACTIVE, false).setValue(POWERED, false);
                world.setBlock(pos, off, 2);
                world.updateNeighborsAt(pos, this);
            }
        }
    }

    public boolean isValidConnection(BlockState state, BlockState neighbor) {
        if (neighbor.getBlock() instanceof MoralitySensorFieldBlock) {
            return neighbor.getValue(MoralitySensorFieldBlock.AXIS) == state.getValue(FACING).getAxis()
                    && neighbor.getValue(MoralitySensorFieldBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(MoralitySensorFieldBlock.HALF) == state.getValue(HALF);
        }
        if (neighbor.getBlock() instanceof MoralitySensorEmitterBlock) {
            return neighbor.getValue(FACING) == state.getValue(FACING).getOpposite()
                    && neighbor.getValue(HALF) == state.getValue(HALF)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(ACTIVE);
        }
        return false;
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(FACING, ROTATED, ACTIVE, POWERED, HALF);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return isMainBlock(state) && state.getValue(FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return hasTileEntity(state) ? MoralitySensorEmitterTileEntity.create() : null;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction upperDirection = getUpperDirection(state);
        Direction facing = state.getValue(FACING);
        if (facing.getAxis().isVertical() && ModUtil.getRotationAmount(rotation) % 2 == 1) state = state.cycle(ROTATED);
        if (upperDirection.getAxisDirection() != rotation.rotate(upperDirection).getAxisDirection()) state = state.cycle(HALF);
        return state.setValue(FACING, rotation.rotate(facing));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Direction upperDirection = getUpperDirection(state);
        Direction facing = state.getValue(FACING);
        if (mirror.mirror(upperDirection) != upperDirection) state = state.cycle(HALF);
        if (mirror.mirror(facing) != facing) state = state.setValue(FACING, facing.getOpposite());
        return state;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        MoralitySensorTooltip.addTooltip(tooltip);
    }

}
