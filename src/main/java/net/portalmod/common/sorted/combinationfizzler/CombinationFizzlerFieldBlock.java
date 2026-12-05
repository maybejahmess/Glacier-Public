package net.portalmod.common.sorted.combinationfizzler;

import net.glacier.util.IcePickConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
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
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.fizzleproof.FizzleProofCube;
import net.glacier.util.GlacierDamageSources;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;

public class CombinationFizzlerFieldBlock extends DoubleBlock implements Fizzler, AntlineActivator {
    public enum Edge implements IStringSerializable {
        LEFT("left"),
        CENTER("center"),
        RIGHT("right");

        private final String name;

        Edge(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final EnumProperty<CombinationFizzlerMode> MODE = EnumProperty.create("mode", CombinationFizzlerMode.class);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final EnumProperty<Edge> EDGE = EnumProperty.create("edge", Edge.class);

    public CombinationFizzlerFieldBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.X)
                .setValue(ROTATED, false)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(MODE, CombinationFizzlerMode.NONE)
                .setValue(POWERED, false)
                .setValue(EDGE, Edge.CENTER));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(AXIS, ROTATED, HALF, MODE, POWERED, EDGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        // Field blocks never intercept block targeting; laser collision is handled separately below.
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        CombinationFizzlerMode mode = state.getValue(MODE);

        if (usesLaserInteractionShape(mode)) {
            /* Match the standalone Light Disruption / Refractive fields. */
            return context.getEntity() == null ? this.getLaserFieldShape(state) : VoxelShapes.empty();
        }

        if (!usesPhysicalCollision(mode)) {
            return VoxelShapes.empty();
        }

        /* Match the real compressed smoke field behavior: the smoke field blocks are player barriers, not cube barriers. */
        if (mode == CombinationFizzlerMode.COMPRESSED_SMOKE
                && context.getEntity() != null
                && !(context.getEntity() instanceof PlayerEntity)) {
            return VoxelShapes.empty();
        }

        if (mode == CombinationFizzlerMode.PHYSICS_REPULSION
                && context.getEntity() instanceof PlayerEntity) {
            return VoxelShapes.empty();
        }

        return this.getFieldShape(state);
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
        CombinationFizzlerMode mode = state.getValue(MODE);
        if (!usesFizzlerScan(mode)) {
            return false;
        }
        return this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    @Override
    public boolean isActive(BlockState state) {
        return usesFizzlerScan(state.getValue(MODE));
    }

    @Override
    public boolean isAntlineActive(BlockState state) {
        return state.getValue(MODE) == CombinationFizzlerMode.MORALITY_SENSOR && state.getValue(POWERED);
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        return getUpperDirection(state).getOpposite();
    }

    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return direction.getAxis() != getHorsedOn(state).getAxis();
    }

    private static boolean usesPhysicalCollision(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.COMPRESSED_SMOKE
                || mode == CombinationFizzlerMode.FORCE_DEFLECTION
                || mode == CombinationFizzlerMode.PHYSICS_REPULSION
                || mode == CombinationFizzlerMode.CLOSED_SOLID;
    }

    private static boolean usesFizzlerScan(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.COPY_CUBE_RESET
                || mode == CombinationFizzlerMode.BASE_PORTALMOD_FIZZLER
                || mode == CombinationFizzlerMode.DARK_FIZZLER
                || mode == CombinationFizzlerMode.DEATH_FIZZLER
                || mode == CombinationFizzlerMode.FIZZLE_PROOF_CUBE;
    }

    private static boolean usesLaserInteractionShape(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.LIGHT_DISRUPTION_FIELD
                || mode == CombinationFizzlerMode.REFRACTIVE_SMOKESCREEN_FIELD;
    }

    private VoxelShape getLaserFieldShape(BlockState state) {
        /* Light Disruption keeps the broad blocking pane for reliable stopping. */
        boolean refractive = state.getValue(MODE) == CombinationFizzlerMode.REFRACTIVE_SMOKESCREEN_FIELD;
        double min = refractive ? 7.875D : 6.0D;
        double max = refractive ? 8.125D : 10.0D;
        VoxelShapeGroup group = new VoxelShapeGroup.Builder()
                .add(min, 0, 0, max, 16, 16)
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

    private boolean isInsideEffectArea(AxisAlignedBB box, BlockPos pos, BlockState state) {
        CombinationFizzlerMode mode = state.getValue(MODE);

        // Only the Morality Sensor uses the wider controller-style crossing volume.
        if (mode == CombinationFizzlerMode.MORALITY_SENSOR) {
            return new AxisAlignedBB(pos).inflate(0.35D).intersects(box);
        }

        return this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    public CombinationFizzlerEmitterTileEntity findController(World world, BlockPos fieldPos, BlockState fieldState) {
        BlockPos mainFieldPos = fieldState.getValue(HALF) == DoubleBlockHalf.LOWER
                ? fieldPos
                : fieldPos.relative(getUpperDirection(fieldState).getOpposite());
        Direction positive = Direction.fromAxisAndDirection(fieldState.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        CombinationFizzlerEmitterTileEntity controller = scanForController(world, mainFieldPos, fieldState, positive);
        if (controller != null) return controller;
        return scanForController(world, mainFieldPos, fieldState, positive.getOpposite());
    }

    private CombinationFizzlerEmitterTileEntity scanForController(World world, BlockPos mainFieldPos,
                                                                    BlockState fieldState, Direction direction) {
        for (int distance = 1; distance <= CombinationFizzlerEmitterTileEntity.MAX_DISTANCE; distance++) {
            BlockPos candidatePos = mainFieldPos.relative(direction, distance);
            BlockState candidate = world.getBlockState(candidatePos);

            if (candidate.getBlock() instanceof CombinationFizzlerEmitterBlock) {
                if (candidate.getValue(CombinationFizzlerEmitterBlock.FACING).getAxis() == fieldState.getValue(AXIS)
                        && candidate.getValue(CombinationFizzlerEmitterBlock.ROTATED) == fieldState.getValue(ROTATED)
                        && candidate.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.MORALITY_SENSOR
                        && candidate.getValue(CombinationFizzlerEmitterBlock.ACTIVE)) {
                    return ((CombinationFizzlerEmitterBlock) candidate.getBlock()).getController(world, candidatePos, candidate);
                }
                return null;
            }

            if (!(candidate.getBlock() instanceof CombinationFizzlerFieldBlock)) return null;
            if (candidate.getValue(AXIS) != fieldState.getValue(AXIS)
                    || candidate.getValue(ROTATED) != fieldState.getValue(ROTATED)) return null;
        }
        return null;
    }

    private boolean hasActiveConnection(World world, BlockPos pos, BlockState state) {
        Direction facing = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE);
        return isValidConnection(state, world.getBlockState(pos.relative(facing)), facing)
                && isValidConnection(state, world.getBlockState(pos.relative(facing.getOpposite())), facing.getOpposite());
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide || entity == null) return;
        if (!hasActiveConnection(world, pos, state)) return;
        if (!this.isInsideEffectArea(entity.getBoundingBox(), pos, state)) return;

        CombinationFizzlerMode mode = state.getValue(MODE);
        switch (mode) {
            case COPY_CUBE_RESET:
                // Matches CopyCubeReset: only copy cubes reset their copied state.
                if (entity instanceof CopyCubeBase) {
                    CopyCubeBase copy = (CopyCubeBase)entity;
                    if (IcePickConfig.ignoresCopyReset(copy)) {
                        if (!copy.isFizzling()) copy.onTouchingFizzler();
                    } else {
                        copy.resetCopiedState();
                    }
                }
                break;

            case MATTER_INQUISITION:
                // Matches Matter Inquisition Field: fizzles test elements/cubes, but not players and not fizzle-proof cube profiles.
                if (entity instanceof TestElementEntity && !IcePickConfig.ignoresFizzlers(entity) && !isFizzleProofEntity(entity)) {
                    ((TestElementEntity) entity).onTouchingFizzler();
                }
                break;

            case DEATH_FIZZLER:
                // Matches Death Fizzler: kills non-creative players and fizzles non-fizzle-proof test elements.
                if (entity instanceof PlayerEntity) {
                    PlayerEntity player = (PlayerEntity) entity;
                    if (!player.isCreative()) {
                        player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
                    }
                } else if (entity instanceof TestElementEntity && !IcePickConfig.ignoresFizzlers(entity) && !isFizzleProofEntity(entity)) {
                    ((TestElementEntity) entity).onTouchingFizzler();
                }
                break;

            case BASE_PORTALMOD_FIZZLER:
            case DARK_FIZZLER:
                // Matches the base PortalMod/Dark Fizzler behavior: it fizzles regular test elements/cubes, but not fizzle-proof cube profiles.
                if (entity instanceof TestElementEntity && !IcePickConfig.ignoresFizzlers(entity) && !isFizzleProofEntity(entity)) {
                    ((TestElementEntity) entity).onTouchingFizzler();
                }
                break;

            case FIZZLE_PROOF_CUBE:
                // Matches the special Fizzle-Proof Cube Fizzler: it only fizzles fizzle-proof cube entities/profiles, not regular cubes.
                if (entity instanceof TestElementEntity && !IcePickConfig.ignoresFizzlers(entity) && isFizzleProofEntity(entity)) {
                    ((TestElementEntity) entity).onTouchingFizzler();
                }
                break;

            case LASER_FIELD:
                // Matches Laser Field: it only hurts players.
                if (entity instanceof PlayerEntity) {
                    PlayerEntity player = (PlayerEntity) entity;
                    if (!player.isCreative()) {
                        player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
                    }
                }
                break;

            case MORALITY_SENSOR:
                // Actual Morality Sensor field/emitter entityInside only feeds the controller crossing tracker.
                break;

            default:
                break;
        }
    }


    private static boolean isFizzleProofEntity(Entity entity) {
        if (IcePickConfig.isFunctionalityDisabled(entity)) {
            return false;
        }
        if (entity instanceof FizzleProofCube) {
            return true;
        }

        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedFizzleProofProfile()) {
            return true;
        }

        ResourceLocation id = ForgeRegistries.ENTITIES.getKey(entity.getType());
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
        if (neighbor.getBlock() instanceof CombinationFizzlerFieldBlock) {
            return neighbor.getValue(AXIS) == state.getValue(AXIS)
                    && neighbor.getValue(ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof CombinationFizzlerEmitterBlock) {
            return neighbor.getValue(CombinationFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && neighbor.getValue(CombinationFizzlerEmitterBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(CombinationFizzlerEmitterBlock.HALF) == state.getValue(HALF)
                    && neighbor.getValue(CombinationFizzlerEmitterBlock.ACTIVE);
        }

        return false;
    }
}
