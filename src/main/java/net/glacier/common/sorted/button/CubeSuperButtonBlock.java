package net.glacier.common.sorted.button;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.EntityPredicates;
import net.minecraft.util.Hand;
import net.minecraft.util.Direction.AxisDirection;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.button.ButtonMode;
import net.portalmod.common.sorted.button.QuadBlockCorner;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.init.EntityTagInit;
import net.portalmod.core.math.BiHashMap;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.math.VoxelShapeGroup;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

public class CubeSuperButtonBlock extends SuperButtonBlock {
    private static final BiHashMap<Direction, QuadBlockCorner, VoxelShapeGroup> CUBE_SHAPES = new BiHashMap<>();
    private static final double QUADRANT_SEAM_OVERLAP = 0.25D;
    private static final double CUBE_QUERY_MARGIN = 8.0D;
    private static final double CUBE_CONTACT_TOLERANCE = 0.025D;

    public CubeSuperButtonBlock(Properties properties) {
        super(properties);
        initCubeShapes();
    }

    private void initCubeShapes() {
        VoxelShape normalTop = VoxelShapes.or(
                modelCollisionBox(9.25D, 2.0D, 7.0D, 16.0D + QUADRANT_SEAM_OVERLAP, 5.0D, 9.25D),
                modelCollisionBox(9.25D, 2.0D, 9.25D, 16.0D + QUADRANT_SEAM_OVERLAP, 3.01D, 16.0D + QUADRANT_SEAM_OVERLAP),
                modelCollisionBox(7.0D, 2.0D, 7.0D, 9.25D, 5.0D, 16.0D + QUADRANT_SEAM_OVERLAP)).optimize();
        VoxelShape pressedTop = VoxelShapes.or(
                modelCollisionBox(9.25D, 1.0D, 7.0D, 16.0D + QUADRANT_SEAM_OVERLAP, 4.0D, 9.25D),
                modelCollisionBox(9.25D, 1.0D, 9.25D, 16.0D + QUADRANT_SEAM_OVERLAP, 2.01D, 16.0D + QUADRANT_SEAM_OVERLAP),
                modelCollisionBox(7.0D, 1.0D, 7.0D, 9.25D, 4.0D, 16.0D + QUADRANT_SEAM_OVERLAP)).optimize();

        VoxelShape fixedBase = VoxelShapes.or(
                modelCollisionBox(4.0D, 0.0D, 4.0D, 9.25D, 3.0D, 16.0D + QUADRANT_SEAM_OVERLAP),
                modelCollisionBox(9.25D, 0.0D, 4.0D, 16.0D + QUADRANT_SEAM_OVERLAP, 3.0D, 9.25D),
                modelCollisionBox(0.0D, 0.0D, 13.5D, 4.0D, 2.0D, 16.0D + QUADRANT_SEAM_OVERLAP),
                modelCollisionBox(13.5D, 0.0D, 0.0D, 16.0D + QUADRANT_SEAM_OVERLAP, 2.0D, 4.0D)).optimize();

        VoxelShapeGroup shape = new VoxelShapeGroup.Builder()
                .add(fixedBase)
                .addPart("normal", normalTop)
                .addPart("pressed", pressedTop)
                .addPart("trigger", modelCollisionBox(9.5D, 3.01D, 9.5D, 16.0D + QUADRANT_SEAM_OVERLAP, 4.0D, 16.0D + QUADRANT_SEAM_OVERLAP))
                .build();

        for (Direction facing : Direction.values()) {
            for (QuadBlockCorner corner : QuadBlockCorner.values()) {
                Mat4 matrix = Mat4.identity();
                matrix.translate(new Vec3(.5D));

                if (facing.getAxisDirection() == AxisDirection.NEGATIVE) {
                    matrix.scale(new Vec3(facing.getNormal()).mul(2).add(1));
                    matrix.rotateDeg(new Vec3(facing.getNormal()).to3f(), corner.getRot() - 90);
                } else {
                    matrix.rotateDeg(new Vec3(facing.getNormal()).to3f(), corner.getRot());
                }

                if (facing.getAxis() == Direction.Axis.X) {
                    matrix.rotateDeg(Vector3f.ZP, -90).rotateDeg(Vector3f.YP, 90);
                }
                if (facing.getAxis() == Direction.Axis.Z) {
                    matrix.rotateDeg(Vector3f.XP, 90);
                }

                matrix.rotateDeg(Vector3f.YP, 90);
                matrix.translate(new Vec3(-.5D));
                CUBE_SHAPES.put(facing, corner, shape.clone().transform(matrix));
            }
        }
    }

    private static VoxelShape modelCollisionBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return VoxelShapes.box((16.0D - maxX) / 16.0D, minY / 16.0D, (16.0D - maxZ) / 16.0D,
                (16.0D - minX) / 16.0D, maxY / 16.0D, (16.0D - minZ) / 16.0D);
    }

    private VoxelShapeGroup getCubeShapeGroup(BlockState state) {
        return CUBE_SHAPES.get(state.getValue(FACING), state.getValue(CORNER));
    }

    private VoxelShape getCubeShape(BlockState state) {
        VoxelShapeGroup group = getCubeShapeGroup(state);
        if (group == null) return VoxelShapes.empty();
        VoxelShape shape = group.getVariant(state.getValue(PRESSED) ? "pressed" : "normal");
        return shape != null ? shape.optimize() : VoxelShapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getCubeShape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return getCubeShape(state);
    }

    @Override
    public net.minecraft.util.math.AxisAlignedBB getTrigger(BlockState state, BlockPos pos) {
        VoxelShapeGroup group = getCubeShapeGroup(state);
        return group == null ? new net.minecraft.util.math.AxisAlignedBB(pos) : group.getPart("trigger").bounds().move(pos);
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        checkCubePressed(state, level, pos);
    }

    @Override
    public void entityInside(BlockState state, World level, BlockPos pos, Entity entity) {
        if (level.isClientSide) return;
        boolean hasScheduledTick = this.getAllPositions(state, pos).stream()
                .anyMatch(part -> level.getBlockTicks().hasScheduledTick(part, this));
        if (!hasScheduledTick) checkCubePressed(state, level, pos);
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                Hand hand, BlockRayTraceResult hit) {
        if (!(player.getItemInHand(hand).getItem() instanceof WrenchItem)) {
            return ActionResultType.PASS;
        }

        boolean shouldCycle = state.getValue(MODE) == ButtonMode.NORMAL || !state.getValue(ACTIVE);
        if (shouldCycle) {
            ButtonMode newMode = this.cycleMode(state, world, pos);
            player.displayClientMessage(new TranslationTextComponent(
                    "actionbar.portalmod.button_mode." + newMode.getSerializedName()), true);
        }

        this.setBlockStateValue(ACTIVE, false, state, world, pos);
        checkCubePressed(state, world, pos);
        WrenchItem.playUseSound(world, hit.getLocation());
        this.updateAllNeighbors(world, pos, state);
        return ActionResultType.sidedSuccess(world.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, World level, BlockPos pos, Block block,
                                BlockPos neighborPos, boolean moving) {
        if (level.isClientSide) return;

        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true, null, 0);
        }

        Direction facing = state.getValue(FACING);
        boolean isPowered = getAllPositions(state, pos).stream()
                .filter(part -> level.getBlockState(part).getBlock() == this)
                .anyMatch(part -> level.hasSignal(part.relative(facing.getOpposite()), facing));

        if (isPowered && state.getValue(ACTIVE)) {
            this.setBlockStateValue(ACTIVE, false, state, level, pos);
            this.updateAllNeighbors(level, pos, state);
            this.playPressSound(level, pos, false);
        }

        checkCubePressed(state, level, pos);
    }

    private void checkCubePressed(BlockState state, World level, BlockPos pos) {
        List<BlockPos> blocks = this.getAllPositions(state, pos);
        boolean wasPressed = state.getValue(PRESSED);
        boolean wasActive = state.getValue(ACTIVE);
        ButtonMode mode = state.getValue(MODE);

        boolean pressed = blocks.stream().anyMatch(cornerPos -> isCubePressingAt(level, cornerPos));
        if (pressed) level.getBlockTicks().scheduleTick(pos, this, 10);

        if (wasPressed == pressed) return;

        this.setBlockStateValue(PRESSED, pressed, state, level, pos);
        this.playPressSound(level, pos, pressed);

        if (mode == ButtonMode.NORMAL) {
            this.setBlockStateValue(ACTIVE, pressed, state, level, pos);
            this.playActivationSound(level, pos, pressed);
        } else if (mode == ButtonMode.PERSISTENT && !wasActive) {
            this.setBlockStateValue(ACTIVE, true, state, level, pos);
            this.playActivationSound(level, pos, true);
        } else if (mode == ButtonMode.TOGGLE && pressed) {
            this.setBlockStateValue(ACTIVE, !wasActive, state, level, pos);
            this.playActivationSound(level, pos, !wasActive);
        }

        this.updateAllNeighbors(level, pos, state);
    }

    private boolean isCubePressingAt(World level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != this) return false;

        AxisAlignedBB trigger = this.getTrigger(state, pos);
        List<Cube> cubes = level.getEntitiesOfClass(Cube.class, trigger.inflate(CUBE_QUERY_MARGIN), cube ->
                isValidCubePresser(cube)
                        && ModelCubeCollisionResolver.isPhysicalBodyTouching(
                        cube, trigger, CUBE_CONTACT_TOLERANCE));
        return !cubes.isEmpty();
    }

    private static boolean isValidCubePresser(Cube cube) {
        return cube != null
                && cube.isAlive()
                && EntityPredicates.NO_SPECTATORS.test(cube)
                && !cube.getType().is(EntityTagInit.BUTTON_NO_PRESS)
                && !(cube instanceof TestElementEntity && ((TestElementEntity) cube).isFizzling())
                && !IcePickConfig.ignoresButtons(cube);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        ModUtil.addTooltip("super_button", tooltip);
    }
}
