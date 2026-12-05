package net.portalmod.common.sorted.combinationfizzler;

import net.glacier.util.IcePickConfig;
import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import net.glacier.util.GlacierDamageSources;
import net.portalmod.common.sorted.cube.fizzleproof.FizzleProofCube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.entities.TestElementEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer;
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
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

public class CombinationFizzlerEmitterBlock extends DoubleBlock implements Fizzler, AntlineActivator {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final EnumProperty<CombinationFizzlerMode> MODE = EnumProperty.create("mode", CombinationFizzlerMode.class);

    public CombinationFizzlerEmitterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATED, false)
                .setValue(ACTIVE, false)
                .setValue(POWERED, false)
                .setValue(MODE, CombinationFizzlerMode.NONE)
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
    public VoxelShape getCollisionShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        if (!state.getValue(ACTIVE) || !usesPhysicalCollision(state.getValue(MODE))) {
            return VoxelShapes.empty();
        }

        if (state.getValue(MODE) == CombinationFizzlerMode.COMPRESSED_SMOKE
                && !(context.getEntity() instanceof PlayerEntity)) {
            return VoxelShapes.empty();
        }

        if (state.getValue(MODE) == CombinationFizzlerMode.PHYSICS_REPULSION
                && context.getEntity() instanceof PlayerEntity) {
            return VoxelShapes.empty();
        }

        return this.getFieldShape(state);
    }

    private static boolean usesPhysicalCollision(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.COMPRESSED_SMOKE
                || mode == CombinationFizzlerMode.FORCE_DEFLECTION
                || mode == CombinationFizzlerMode.PHYSICS_REPULSION
                || mode == CombinationFizzlerMode.CLOSED_SOLID;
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
        return state.getValue(ACTIVE)
                && usesFizzlerScan(state.getValue(MODE))
                && this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    private static boolean usesFizzlerScan(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.COPY_CUBE_RESET
                || mode == CombinationFizzlerMode.BASE_PORTALMOD_FIZZLER
                || mode == CombinationFizzlerMode.DARK_FIZZLER
                || mode == CombinationFizzlerMode.DEATH_FIZZLER
                || mode == CombinationFizzlerMode.FIZZLE_PROOF_CUBE;
    }

    @Override
    public boolean isActive(BlockState state) {
        return state.getValue(ACTIVE) && usesFizzlerScan(state.getValue(MODE));
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return isAntlineActive(state) ? 15 : 0;
    }

    @Override
    public int getDirectSignal(BlockState state, IBlockReader level, BlockPos pos, Direction side) {
        return isAntlineActive(state) ? 15 : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, IBlockReader world, BlockPos pos, @Nullable Direction side) {
        return true;
    }

    @Override
    public boolean isAntlineActive(BlockState state) {
        return state.getValue(ACTIVE)
                && state.getValue(MODE) == CombinationFizzlerMode.MORALITY_SENSOR
                && state.getValue(POWERED);
    }

    @Override
    public Direction getHorsedOn(BlockState state) {
        return getUpperDirection(state).getOpposite();
    }

    @Override
    public boolean antlineConnectsInDirection(Direction direction, BlockState state) {
        return direction.getAxis() != getHorsedOn(state).getAxis();
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClientSide || entity == null) return;
        if (!state.getValue(ACTIVE)) return;
        if (!this.getFieldShape(state).bounds().move(pos).intersects(entity.getBoundingBox())) return;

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
                // Actual Morality Sensor field/emitter entityInside does not toggle instantly.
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
        if (neighbor.getBlock() instanceof CombinationFizzlerFieldBlock) {
            return neighbor.getValue(CombinationFizzlerFieldBlock.AXIS) == state.getValue(FACING).getAxis()
                    && neighbor.getValue(CombinationFizzlerFieldBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(CombinationFizzlerFieldBlock.HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof CombinationFizzlerEmitterBlock) {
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
        Optional<DoubleBlockHalf> horizontalTopHalf = getPlacementHalf(context, Direction.fromAxisAndDirection(clickedFace.getClockWise().getAxis(), Direction.AxisDirection.POSITIVE));

        if (!verticalTopHalf.isPresent() && !horizontalTopHalf.isPresent()) return null;
        boolean willBeHorizontal = prefersHorizontal && horizontalTopHalf.isPresent() || !verticalTopHalf.isPresent();
        return state.setValue(HALF, willBeHorizontal ? horizontalTopHalf.get() : verticalTopHalf.get()).setValue(ROTATED, willBeHorizontal);
    }

    @Override
    public boolean lookDirectionInfluencesLocation() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROTATED, ACTIVE, POWERED, HALF, MODE);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return this.isMainBlock(state) && state.getValue(FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return this.hasTileEntity(state) ? TileEntityTypeInit.COMBINATION_FIZZLER_EMITTER.get().create() : null;
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        CombinationFizzlerMode mode = CombinationFizzlerMode.fromStack(player.getItemInHand(hand));

        if (mode != CombinationFizzlerMode.NONE) {
            return configureModeFromStack(state, world, pos, player, hand, player.isShiftKeyDown());
        }

        if (!WrenchItem.usedWrench(player, hand)) {
            return ActionResultType.PASS;
        }

        CombinationFizzlerEmitterTileEntity controller = getController(world, pos, state);
        if (!world.isClientSide && controller != null) {
            player.displayClientMessage(new StringTextComponent("Combination Fizzler: Primary="
                    + controller.getPrimaryMode().getDisplayName()
                    + ", Secondary=" + controller.getSecondaryMode().getDisplayName()
                    + ", Active=" + controller.getActiveMode().getDisplayName()
                    + ", Power=" + (controller.isControlPowerActive() ? "ON" : "OFF")
                    + ", ModeSwitch=" + (controller.isModeSwitchActive() ? "SECONDARY" : "PRIMARY")), true);
        }

        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    public ActionResultType configureModeFromStack(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, boolean setSecondary) {
        CombinationFizzlerMode mode = CombinationFizzlerMode.fromStack(player.getItemInHand(hand));
        if (mode == CombinationFizzlerMode.NONE) {
            return ActionResultType.PASS;
        }

        CombinationFizzlerEmitterTileEntity controller = getController(world, pos, state);
        if (controller == null) {
            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        if (!world.isClientSide) {
            if (setSecondary) {
                controller.setSecondaryMode(mode);
                player.displayClientMessage(new StringTextComponent("Combination Fizzler secondary set to " + mode.getDisplayName()), true);
            } else {
                controller.setPrimaryMode(mode);
                player.displayClientMessage(new StringTextComponent("Combination Fizzler primary set to " + mode.getDisplayName()), true);
            }
        }

        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    @Nullable
    public CombinationFizzlerEmitterTileEntity getController(World world, BlockPos pos, BlockState state) {
        CombinationFizzlerEmitterTileEntity local = getControllerAtMainPosition(world, this.getMainPosition(state, pos));
        if (local != null) {
            return local;
        }

        // PortalMod stores the TE only on the positive-facing main emitter.
        Direction clickedFacing = state.getValue(FACING);
        Direction upDirection = this.getUpperDirection(state);
        BlockPos mainPos = this.getMainPosition(state, pos);

        CombinationFizzlerEmitterTileEntity found = scanForController(world, mainPos, clickedFacing, upDirection);
        if (found != null) {
            return found;
        }

        return scanForController(world, mainPos, clickedFacing.getOpposite(), upDirection);
    }

    @Nullable
    private CombinationFizzlerEmitterTileEntity scanForController(World world, BlockPos mainPos, Direction scanDirection, Direction upDirection) {
        for (int i = 1; i <= CombinationFizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos lowerPos = mainPos.relative(scanDirection, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            BlockState lowerState = world.getBlockState(lowerPos);
            BlockState upperState = world.getBlockState(upperPos);

            if (lowerState.getBlock() == this && upperState.getBlock() == this
                    && lowerState.getValue(FACING).getAxis() == scanDirection.getAxis()
                    && upperState.getValue(FACING).getAxis() == scanDirection.getAxis()) {
                CombinationFizzlerEmitterTileEntity controller = getControllerAtMainPosition(world, this.getMainPosition(lowerState, lowerPos));
                if (controller != null) {
                    return controller;
                }
            }

            if (!(lowerState.getBlock() instanceof CombinationFizzlerFieldBlock) && lowerState.getBlock() != this && !lowerState.getMaterial().isReplaceable()) {
                break;
            }
        }

        return null;
    }

    @Nullable
    private CombinationFizzlerEmitterTileEntity getControllerAtMainPosition(World world, BlockPos mainPos) {
        BlockState mainState = world.getBlockState(mainPos);
        if (mainState.getBlock() != this || !hasTileEntity(mainState)) {
            return null;
        }

        TileEntity te = world.getBlockEntity(mainPos);
        return te instanceof CombinationFizzlerEmitterTileEntity ? (CombinationFizzlerEmitterTileEntity) te : null;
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
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader reader, List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_5"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_6"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_7"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_8"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.combination_fizzler_9"));
    }
}
