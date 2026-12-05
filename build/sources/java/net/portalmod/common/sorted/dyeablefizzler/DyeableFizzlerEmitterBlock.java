package net.portalmod.common.sorted.dyeablefizzler;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.DyedFizzlerUtil;
import net.glacier.util.DyedFizzlerContactUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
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
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class DyeableFizzlerEmitterBlock extends DoubleBlock implements Fizzler {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final String colorName;
    private final Supplier<Block> fieldBlockSupplier;

    public DyeableFizzlerEmitterBlock(String colorName, Supplier<Block> fieldBlockSupplier, Properties properties) {
        super(properties);
        this.colorName = colorName;
        this.fieldBlockSupplier = fieldBlockSupplier;
        this.registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATED, false)
                .setValue(ACTIVE, false)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public String getColorName() {
        return colorName;
    }

    public Block getFieldBlock() {
        return fieldBlockSupplier.get();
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
        if (axis == Direction.Axis.Y) return rotated ? Direction.EAST : Direction.SOUTH;
        if (axis == Direction.Axis.X) return rotated ? Direction.SOUTH : Direction.UP;
        return rotated ? Direction.EAST : Direction.UP;
    }

    @Override
    public boolean isInsideField(AxisAlignedBB box, BlockPos pos, BlockState state) {
        return state.getValue(ACTIVE) && this.getFieldShape(state).bounds().move(pos).intersects(box);
    }

    @Override
    public boolean isActive(BlockState state) {
        return state.getValue(ACTIVE);
    }

    @Override
    public void entityInside(BlockState state, World world, BlockPos pos, Entity entity) {
        // The emitter contains the same fizzler plane as the generated field.
        // Keep it live so cubes cannot bypass the dyed fizzler by crossing at an endpoint.
        DyedFizzlerContactUtil.handleTestElementInside(state, world, pos, entity);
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
        if (neighbor.getBlock() instanceof DyeableFizzlerFieldBlock) {
            DyeableFizzlerFieldBlock other = (DyeableFizzlerFieldBlock) neighbor.getBlock();
            return other.getColorName().equals(this.colorName)
                    && neighbor.getValue(DyeableFizzlerFieldBlock.AXIS) == state.getValue(FACING).getAxis()
                    && neighbor.getValue(DyeableFizzlerFieldBlock.ROTATED) == state.getValue(ROTATED)
                    && neighbor.getValue(DyeableFizzlerFieldBlock.HALF) == state.getValue(HALF);
        }

        if (neighbor.getBlock() instanceof DyeableFizzlerEmitterBlock) {
            DyeableFizzlerEmitterBlock other = (DyeableFizzlerEmitterBlock) neighbor.getBlock();
            return other.getColorName().equals(this.colorName)
                    && neighbor.getValue(FACING) == state.getValue(FACING).getOpposite()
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
        return state.setValue(HALF, willBeHorizontal ? horizontalTopHalf.get() : verticalTopHalf.get())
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
        return this.isMainBlock(state) && state.getValue(FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return this.hasTileEntity(state) ? TileEntityTypeInit.DYEABLE_FIZZLER_EMITTER.get().create() : null;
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
    @SuppressWarnings("deprecation")
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (WrenchItem.usedWrench(player, hand)) {
            DyeableFizzlerEmitterTileEntity controller = getSharedController(world, pos, state);
            if (controller == null) {
                if (!world.isClientSide) {
                    player.displayClientMessage(new StringTextComponent("Dyed Fizzler: NO CONTROLLER"), true);
                    WrenchItem.playFailSound(world, hit.getLocation());
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }

            if (!world.isClientSide) {
                boolean mode = controller.toggleFizzleModeByWrench();
                player.displayClientMessage(new StringTextComponent("Dyed Fizzler: " + DyedFizzlerUtil.modeName(mode)), true);
                WrenchItem.playUseSound(world, hit.getLocation());
            }

            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        // Existing dyed fizzlers are not recolored directly.
        return super.use(state, world, pos, player, hand, hit);
    }

    /** Resolves the one shared mode controller for the complete dyed fizzler. */
    @Nullable
    public DyeableFizzlerEmitterTileEntity getSharedController(World world, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof DyeableFizzlerEmitterBlock)) return null;

        BlockPos mainPos = this.getMainPosition(state, pos);
        BlockState mainState = world.getBlockState(mainPos);
        if (!(mainState.getBlock() instanceof DyeableFizzlerEmitterBlock)) return null;

        DyeableFizzlerEmitterBlock mainEmitter = (DyeableFizzlerEmitterBlock) mainState.getBlock();
        DyeableFizzlerEmitterTileEntity localCanonical = mainEmitter.getCanonicalControllerAt(world, mainPos, mainState);
        if (localCanonical != null) return localCanonical;

        Direction facing = mainState.getValue(FACING);
        DyeableFizzlerEmitterTileEntity found = scanForCanonicalController(world, mainPos, mainState, facing);
        if (found != null) return found;

        found = scanForCanonicalController(world, mainPos, mainState, facing.getOpposite());
        if (found != null) return found;

        // Broken/incomplete old-world structures may have only a legacy local controller.
        return getLegacyControllerAt(world, mainPos, mainState);
    }

    @Nullable
    private DyeableFizzlerEmitterTileEntity scanForCanonicalController(World world, BlockPos start,
                                                                        BlockState sourceState, Direction direction) {
        DyeableFizzlerEmitterBlock sourceEmitter = (DyeableFizzlerEmitterBlock) sourceState.getBlock();

        for (int i = 1; i <= DyeableFizzlerEmitterTileEntity.MAX_DISTANCE; i++) {
            BlockPos check = start.relative(direction, i);
            BlockState checkState = world.getBlockState(check);

            if (checkState.getBlock() instanceof DyeableFizzlerFieldBlock) continue;
            if (checkState.getMaterial().isReplaceable()) continue;

            if (checkState.getBlock() instanceof DyeableFizzlerEmitterBlock) {
                DyeableFizzlerEmitterBlock other = (DyeableFizzlerEmitterBlock) checkState.getBlock();
                if (!other.getColorName().equals(sourceEmitter.getColorName())
                        || checkState.getValue(ROTATED) != sourceState.getValue(ROTATED)) {
                    return null;
                }

                BlockPos otherMainPos = other.getMainPosition(checkState, check);
                BlockState otherMainState = world.getBlockState(otherMainPos);
                return other.getCanonicalControllerAt(world, otherMainPos, otherMainState);
            }

            return null;
        }

        return null;
    }

    @Nullable
    private DyeableFizzlerEmitterTileEntity getCanonicalControllerAt(World world, BlockPos mainPos, BlockState mainState) {
        if (!(mainState.getBlock() instanceof DyeableFizzlerEmitterBlock)) return null;

        DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) mainState.getBlock();
        if (!emitter.getColorName().equals(this.colorName)
                || mainState.getValue(HALF) != DoubleBlockHalf.LOWER
                || mainState.getValue(FACING).getAxisDirection() != Direction.AxisDirection.POSITIVE) {
            return null;
        }

        TileEntity tileEntity = world.getBlockEntity(mainPos);
        return tileEntity instanceof DyeableFizzlerEmitterTileEntity
                ? (DyeableFizzlerEmitterTileEntity) tileEntity
                : null;
    }

    @Nullable
    private DyeableFizzlerEmitterTileEntity getLegacyControllerAt(World world, BlockPos mainPos, BlockState mainState) {
        TileEntity direct = world.getBlockEntity(mainPos);
        if (direct instanceof DyeableFizzlerEmitterTileEntity) {
            return (DyeableFizzlerEmitterTileEntity) direct;
        }

        if (!(mainState.getBlock() instanceof DyeableFizzlerEmitterBlock)) return null;
        Direction up = ((DyeableFizzlerEmitterBlock) mainState.getBlock()).getUpperDirection(mainState);
        TileEntity upper = world.getBlockEntity(mainPos.relative(up));
        return upper instanceof DyeableFizzlerEmitterTileEntity
                ? (DyeableFizzlerEmitterTileEntity) upper
                : null;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader, List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        DyeText dye = getDyeText();
        list.add(new StringTextComponent("§7Dyed Fizzlers can be configured with a §6Wrench§7."));
        list.add(new StringTextComponent("§7- Same-color mode: fizzles ")
                .append(new StringTextComponent(dye.displayName + " Cubes").withStyle(dye.formatting))
                .append(new StringTextComponent("§7 and lets other dyed colors pass.")));
        list.add(new StringTextComponent("§7- Other-colors mode: lets ")
                .append(new StringTextComponent(dye.displayName + " Cubes").withStyle(dye.formatting))
                .append(new StringTextComponent("§7 pass and fizzles all other dyed colors.")));
    }
    private DyeText getDyeText() {
        if ("white".equals(this.colorName)) return new DyeText("White", TextFormatting.WHITE);
        if ("orange".equals(this.colorName)) return new DyeText("Orange", TextFormatting.GOLD);
        if ("magenta".equals(this.colorName)) return new DyeText("Magenta", TextFormatting.LIGHT_PURPLE);
        if ("light_blue".equals(this.colorName)) return new DyeText("Light Blue", TextFormatting.AQUA);
        if ("yellow".equals(this.colorName)) return new DyeText("Yellow", TextFormatting.YELLOW);
        if ("lime".equals(this.colorName)) return new DyeText("Lime", TextFormatting.GREEN);
        if ("pink".equals(this.colorName)) return new DyeText("Pink", TextFormatting.LIGHT_PURPLE);
        if ("gray".equals(this.colorName)) return new DyeText("Gray", TextFormatting.DARK_GRAY);
        if ("light_gray".equals(this.colorName)) return new DyeText("Light Gray", TextFormatting.GRAY);
        if ("cyan".equals(this.colorName)) return new DyeText("Cyan", TextFormatting.DARK_AQUA);
        if ("purple".equals(this.colorName)) return new DyeText("Purple", TextFormatting.DARK_PURPLE);
        if ("blue".equals(this.colorName)) return new DyeText("Blue", TextFormatting.BLUE);
        if ("brown".equals(this.colorName)) return new DyeText("Brown", TextFormatting.GOLD);
        if ("green".equals(this.colorName)) return new DyeText("Green", TextFormatting.DARK_GREEN);
        if ("red".equals(this.colorName)) return new DyeText("Red", TextFormatting.RED);
        if ("black".equals(this.colorName)) return new DyeText("Black", TextFormatting.BLACK);
        return new DyeText(this.colorName, TextFormatting.GRAY);
    }

    private static final class DyeText {
        private final String displayName;
        private final TextFormatting formatting;

        private DyeText(String displayName, TextFormatting formatting) {
            this.displayName = displayName;
            this.formatting = formatting;
        }
    }


}
