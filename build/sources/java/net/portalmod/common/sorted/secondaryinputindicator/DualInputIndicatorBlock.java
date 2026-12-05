package net.portalmod.common.sorted.secondaryinputindicator;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.AttachFace;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.items.WrenchItem;
import net.glacier.util.AperturePropsPowerCompatibility;
import net.portalmod.common.sorted.antline.AntlineActivated;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;

import javax.annotation.Nullable;
import java.util.List;

/** Glacier Dual Input Indicator. */
public class DualInputIndicatorBlock extends AntlineIndicatorBlock {
    public static final EnumProperty<CombinationFizzlerMode> MODE = EnumProperty.create("mode", CombinationFizzlerMode.class);
    public static final BooleanProperty VERTICAL_MODE_SWITCH = BooleanProperty.create("vertical_mode_switch");

    public DualInputIndicatorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(MODE, CombinationFizzlerMode.NONE)
                .setValue(VERTICAL_MODE_SWITCH, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE, VERTICAL_MODE_SWITCH);
    }

    public void setVisualMode(BlockState state, World world, BlockPos pos, CombinationFizzlerMode mode) {
        if (world == null || world.isClientSide || state == null || !state.hasProperty(MODE)) {
            return;
        }

        CombinationFizzlerMode safeMode = mode == null ? CombinationFizzlerMode.NONE : mode;
        if (state.getValue(MODE) != safeMode) {
            world.setBlock(pos, state.setValue(MODE, safeMode), 2);
        }
    }

    @Override
    public void onAntlineActivation(boolean active, BlockState state, World world, BlockPos pos) {
        // PortalMod AntlineIndicatorBlock behavior copied, with side-aware active recalculation so the normal ACTIVATED property still reflects.
        boolean anyActive = isAnyRawDualInputActive(state, world, pos)
                || AperturePropsPowerCompatibility.isExternalIndicatorPowered(world, pos, state);
        BlockState current = world.getBlockState(pos);

        if (current.getValue(ACTIVATED) == anyActive) {
            return;
        }

        world.setBlockAndUpdate(pos, current.setValue(ACTIVATED, anyActive));
        this.playActivationSound(anyActive != current.getValue(REVERSED), world, pos);
    }

    @Override
    public void playActivationSound(boolean active, World world, BlockPos pos) {
        world.playSound(null, pos,
                (active ? SoundInit.ANTLINE_INDICATOR_ACTIVATE : SoundInit.ANTLINE_INDICATOR_DEACTIVATE).get(),
                SoundCategory.BLOCKS,
                3,
                ModUtil.randomSlightSoundPitch());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader reader, List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_5"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.dual_input_indicator_6"));
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (WrenchItem.usedWrench(player, hand) && player.isShiftKeyDown()) {
            boolean verticalModeSwitch = !state.getValue(VERTICAL_MODE_SWITCH);

            if (!world.isClientSide) {
                world.setBlockAndUpdate(pos, state.setValue(VERTICAL_MODE_SWITCH, verticalModeSwitch));
                WrenchItem.playUseSound(world, hit.getLocation());
                player.displayClientMessage(new StringTextComponent(verticalModeSwitch
                        ? "Dual Input Indicator: top/bottom switch modes, left/right control power"
                        : "Dual Input Indicator: top/right switch modes, bottom/left control power"), true);
            }

            return ActionResultType.sidedSuccess(world.isClientSide);
        }

        return super.use(state, world, pos, player, hand, hit);
    }

    public boolean hasModeSwitchConnection(BlockState state, World world, BlockPos pos) {
        if (isVerticalModeSwitch(state)) {
            return hasDualInputConnection(state, world, pos, getLocalTopDirection(state))
                    || hasDualInputConnection(state, world, pos, getLocalBottomDirection(state));
        }

        return hasDualInputConnection(state, world, pos, getLocalTopDirection(state))
                || hasDualInputConnection(state, world, pos, getLocalRightDirection(state));
    }

    public boolean isModeSwitchActive(BlockState state, World world, BlockPos pos) {
        // Combine the raw mode inputs first and invert the final result once.
        boolean anyRawPowered;
        if (isVerticalModeSwitch(state)) {
            anyRawPowered = isRawSideActive(state, world, pos, getLocalTopDirection(state))
                    || isRawSideActive(state, world, pos, getLocalBottomDirection(state));
        } else {
            anyRawPowered = isRawSideActive(state, world, pos, getLocalTopDirection(state))
                    || isRawSideActive(state, world, pos, getLocalRightDirection(state));
        }

        return isReversed(state) ? !anyRawPowered : anyRawPowered;
    }

    public boolean hasPowerControlConnection(BlockState state, World world, BlockPos pos) {
        if (AperturePropsPowerCompatibility.isExternalIndicatorConnected(world, pos, state)) return true;
        if (isVerticalModeSwitch(state)) {
            return hasDualInputConnection(state, world, pos, getLocalLeftDirection(state))
                    || hasDualInputConnection(state, world, pos, getLocalRightDirection(state));
        }

        return hasDualInputConnection(state, world, pos, getLocalBottomDirection(state))
                || hasDualInputConnection(state, world, pos, getLocalLeftDirection(state));
    }

    public boolean isPowerControlActive(BlockState state, World world, BlockPos pos) {
        // AP drives the undirected power side; never override the mode-switch selection.
        if (AperturePropsPowerCompatibility.isExternalIndicatorPowered(world, pos, state)) {
            return !isReversed(state);
        }
        // Same rule as mode switching: aggregate raw inputs, then invert once.
        boolean anyRawPowered;
        if (isVerticalModeSwitch(state)) {
            anyRawPowered = isRawSideActive(state, world, pos, getLocalLeftDirection(state))
                    || isRawSideActive(state, world, pos, getLocalRightDirection(state));
        } else {
            anyRawPowered = isRawSideActive(state, world, pos, getLocalBottomDirection(state))
                    || isRawSideActive(state, world, pos, getLocalLeftDirection(state));
        }

        return isReversed(state) ? !anyRawPowered : anyRawPowered;
    }

    private boolean isModeSwitchSideActive(BlockState state, World world, BlockPos pos, Direction sideDirection) {
        if (!hasDualInputConnection(state, world, pos, sideDirection)) {
            return false;
        }

        boolean powered = isDualInputSideActive(state, world, pos, sideDirection);
        return isReversed(state) ? !powered : powered;
    }

    private boolean isPowerControlSideActive(BlockState state, World world, BlockPos pos, Direction sideDirection) {
        if (!hasDualInputConnection(state, world, pos, sideDirection)) {
            return false;
        }

        boolean powered = isDualInputSideActive(state, world, pos, sideDirection);
        return isReversed(state) ? !powered : powered;
    }

    private boolean isReversed(BlockState state) {
        return state != null && state.hasProperty(REVERSED) && state.getValue(REVERSED);
    }

    private boolean isVerticalModeSwitch(BlockState state) {
        return state != null && state.hasProperty(VERTICAL_MODE_SWITCH) && state.getValue(VERTICAL_MODE_SWITCH);
    }


    private boolean isAnyRawDualInputActive(BlockState state, World world, BlockPos pos) {
        return isRawSideActive(state, world, pos, getLocalTopDirection(state))
                || isRawSideActive(state, world, pos, getLocalRightDirection(state))
                || isRawSideActive(state, world, pos, getLocalBottomDirection(state))
                || isRawSideActive(state, world, pos, getLocalLeftDirection(state));
    }

    private boolean isRawSideActive(BlockState state, World world, BlockPos pos, Direction sideDirection) {
        return hasDualInputConnection(state, world, pos, sideDirection)
                && isDualInputSideActive(state, world, pos, sideDirection);
    }

    public boolean isAnyDualInputActive(BlockState state, World world, BlockPos pos) {
        return isModeSwitchActive(state, world, pos) || isPowerControlActive(state, world, pos);
    }

    private boolean hasDualInputConnection(BlockState state, World world, BlockPos pos, Direction sideDirection) {
        return checkDualInputSide(state, world, pos, sideDirection, false);
    }

    private boolean isDualInputSideActive(BlockState state, World world, BlockPos pos, Direction sideDirection) {
        return checkDualInputSide(state, world, pos, sideDirection, true);
    }

    private boolean checkDualInputSide(BlockState state, World world, BlockPos pos, Direction sideDirection, boolean requireActive) {
        if (world == null || pos == null || state == null || sideDirection == null) {
            return false;
        }

        if (!this.antlineConnectsInDirection(sideDirection, state)) {
            return false;
        }

        Direction horsedOn = this.getHorsedOn(state);
        BlockPos neighborPos = pos.relative(sideDirection);
        BlockState neighborState = world.getBlockState(neighborPos);
        Block neighborBlock = neighborState.getBlock();

        // Same activation-source handling as PortalMod AntlineActivated, but for one specific connected side.
        if (neighborBlock instanceof AntlineActivator
                && ((AntlineActivator) neighborBlock).antlineConnectsInDirection(sideDirection.getOpposite(), neighborState)
                && ((AntlineActivator) neighborBlock).getHorsedOn(neighborState) == horsedOn
                && !ignoreAntlineActivationFromBlock(neighborState)) {
            return !requireActive || ((AntlineActivator) neighborBlock).isAntlineActive(neighborState);
        }

        if (neighborBlock instanceof AntlineBlock && !ignoreAntlineActivationFromBlock(neighborState)) {
            if (!(world.getBlockEntity(neighborPos) instanceof AntlineTileEntity)) {
                return false;
            }

            AntlineTileEntity tile = (AntlineTileEntity) world.getBlockEntity(neighborPos);
            AntlineTileEntity.Side side = tile.getSideMap().get(horsedOn);

            if (side == null || !side.hasConnection(sideDirection.getOpposite())) {
                return false;
            }

            return !requireActive || side.isActive();
        }

        return false;
    }

    /** Visible local top direction for the indicator face. */
    private Direction getLocalTopDirection(BlockState state) {
        AttachFace attachFace = state.getValue(FACE);
        Direction facing = state.getValue(FACING);

        if (attachFace == AttachFace.WALL) {
            return Direction.UP;
        }

        if (attachFace == AttachFace.CEILING) {
            return facing.getOpposite();
        }

        return facing;
    }

    private Direction getLocalBottomDirection(BlockState state) {
        return getLocalTopDirection(state).getOpposite();
    }

    /** Visible local right direction for the indicator face. */
    private Direction getLocalRightDirection(BlockState state) {
        AttachFace attachFace = state.getValue(FACE);
        Direction facing = state.getValue(FACING);

        if (attachFace == AttachFace.WALL) {
            return facing.getClockWise();
        }

        if (attachFace == AttachFace.CEILING) {
            return facing.getCounterClockWise();
        }

        return facing.getClockWise();
    }

    private Direction getLocalLeftDirection(BlockState state) {
        return getLocalRightDirection(state).getOpposite();
    }
}
