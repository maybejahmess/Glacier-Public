package net.glacier.common.sorted.button;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.IcePickConfig;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.util.EntityPredicates;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.button.ButtonMode;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.init.EntityTagInit;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class CubeSpecificSuperButtonBlock extends SuperButtonBlock {
    private static final double MODEL_QUERY_MARGIN = 8.0D;
    private static final double MODEL_CONTACT_TOLERANCE = 0.025D;

    public CubeSpecificSuperButtonBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        checkFilteredPressed(state, level, pos);
    }

    @Override
    public void entityInside(BlockState state, World level, BlockPos pos, net.minecraft.entity.Entity entity) {
        if (level.isClientSide) return;
        boolean hasScheduledTick = this.getAllPositions(state, pos).stream()
                .anyMatch(part -> level.getBlockTicks().hasScheduledTick(part, this));
        if (!hasScheduledTick) checkFilteredPressed(state, level, pos);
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
        checkFilteredPressed(state, world, pos);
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

        net.minecraft.util.Direction facing = state.getValue(FACING);
        boolean isPowered = getAllPositions(state, pos).stream()
                .filter(part -> level.getBlockState(part).getBlock() == this)
                .anyMatch(part -> level.hasSignal(part.relative(facing.getOpposite()), facing));

        if (isPowered && state.getValue(ACTIVE)) {
            this.setBlockStateValue(ACTIVE, false, state, level, pos);
            this.updateAllNeighbors(level, pos, state);
            this.playPressSound(level, pos, false);
        }

        checkFilteredPressed(state, level, pos);
    }

    private void checkFilteredPressed(BlockState state, World level, BlockPos pos) {
        if (TestElementDisableConfiguration.isDisabled(state)) return;

        List<BlockPos> blocks = this.getAllPositions(state, pos);
        boolean wasPressed = state.getValue(PRESSED);
        boolean wasActive = state.getValue(ACTIVE);
        ButtonMode mode = state.getValue(MODE);

        CubeSpecificSuperButtonTileEntity tile = CubeSpecificSuperButtonConfiguration.findTile(level, pos);
        List<String> allowed = tile == null ? Collections.emptyList() : tile.getAllowedCubeIds();
        Set<String> allowedSet = allowed.isEmpty() ? Collections.emptySet() : new HashSet<>(allowed);
        boolean pressed = blocks.stream().anyMatch(cornerPos -> isFilteredPressedAt(level, cornerPos, allowedSet));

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

    private boolean isFilteredPressedAt(World level, BlockPos pos, Set<String> allowedCubeIds) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != this) return false;
        AxisAlignedBB trigger = this.getTrigger(state, pos);

        List<Cube> cubes = level.getEntitiesOfClass(Cube.class, trigger.inflate(MODEL_QUERY_MARGIN), cube -> {
            if (!isValidPresser(cube)) return false;
            ResourceLocation typeId = ForgeRegistries.ENTITIES.getKey(cube.getType());
            if (!allowedCubeIds.isEmpty() && (typeId == null || !allowedCubeIds.contains(typeId.toString()))) {
                return false;
            }
            return ModelCubeCollisionResolver.isPhysicalBodyTouching(cube, trigger, MODEL_CONTACT_TOLERANCE);
        });
        if (!cubes.isEmpty()) return true;

        if (!allowedCubeIds.isEmpty()) {
            List<Entity> externalCubes = level.getEntities((Entity)null, trigger, entity -> {
                if (entity == null || entity instanceof Cube || !entity.isAlive()) return false;
                ResourceLocation typeId = ForgeRegistries.ENTITIES.getKey(entity.getType());
                if (typeId == null || !allowedCubeIds.contains(typeId.toString())) return false;
                if (!CubeDropperConfiguration.isSupportedCubeEntity(entity)) return false;
                if (entity.getType().is(EntityTagInit.BUTTON_NO_PRESS)) return false;
                if (entity instanceof TestElementEntity && ((TestElementEntity)entity).isFizzling()) return false;
                return !IcePickConfig.ignoresButtons(entity) && entity.getBoundingBox().intersects(trigger);
            });
            return !externalCubes.isEmpty();
        }

        List<LivingEntity> otherLiving = level.getEntitiesOfClass(LivingEntity.class, trigger, entity ->
                !(entity instanceof Cube) && isValidPresser(entity) && entity.getBoundingBox().intersects(trigger));
        return !otherLiving.isEmpty();
    }

    private static boolean isValidPresser(LivingEntity entity) {
        return entity != null
                && EntityPredicates.NO_SPECTATORS.test(entity)
                && !entity.getType().is(EntityTagInit.BUTTON_NO_PRESS)
                && !(entity instanceof TestElementEntity && ((TestElementEntity)entity).isFizzling())
                && !IcePickConfig.ignoresButtons(entity);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return this.isMainBlock(state);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        return this.isMainBlock(state) ? TileEntityTypeInit.CUBE_SPECIFIC_SUPER_BUTTON.get().create() : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        ModUtil.addTooltip("super_button", tooltip);
        tooltip.add(new TranslationTextComponent("tooltip.glacier.cube_specific_super_button_filter"));
    }
}
