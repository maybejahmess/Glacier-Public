package net.portalmod.common.sorted.combinationfizzler;

import net.glacier.init.BlockInit;
import net.glacier.event.FastFieldPlayerTickHandler;
import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.glacier.util.LinkageIndicatorHelper;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.TestElementDisableConfiguration;
import net.portalmod.common.sorted.secondaryinputindicator.SecondaryInputIndicatorBlock;
import net.portalmod.common.blocks.DoubleBlock;
import net.portalmod.common.sorted.secondaryinputindicator.DualInputIndicatorBlock;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Set;
import java.util.Map;
import java.util.Iterator;
import java.util.HashSet;
import java.util.HashMap;

public class CombinationFizzlerEmitterTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    public static final int MAX_DISTANCE = 16;

    private CombinationFizzlerMode primaryMode = CombinationFizzlerMode.NONE;
    private CombinationFizzlerMode secondaryMode = CombinationFizzlerMode.NONE;
    private boolean modeSwitchActive = false;
    private boolean controlPowerActive = true;
    private boolean sensorStoredPowered = false;
    private CombinationFizzlerMode lastActiveMode = CombinationFizzlerMode.NONE;
    private static final int SENSOR_RESET_GRACE_TICKS = 6;
    private static final double SENSOR_SCAN_INFLATE = 0.35D;
    private static final double SENSOR_SCAN_NORMAL_INFLATE = 0.02D;
    private static final double CROSSING_SIDE_EPSILON = 0.08D;
    /** Exact previous-tick samples may establish the entrance side even inside the center dead zone. */
    private static final double TRUSTED_PREVIOUS_SIDE_EPSILON = 1.0E-6D;
    /** The rendered morality-sensor field is two pixels thick. */
    private static final double SENSOR_PLANE_HALF_THICKNESS = 1.0D / 16.0D;
    /** Small separation required after the rotated player hitbox clears the sheet. */
    private static final double FULL_EXIT_MARGIN = 0.01D;

    private boolean sensorSawPlayerThisTick = false;
    private int sensorTicksWithoutPlayer = SENSOR_RESET_GRACE_TICKS;
    private boolean sensorPlayerEntryArmed = true;
    private long lastSensorSoundGameTime = -1000L;
    private final Map<UUID, SensorCrossingState> sensorPlayerCrossings = new HashMap<>();

    private static final class SensorCrossingState {
        int startSide;
        int lastSide;
        boolean startSideTrusted;
        boolean cancelledUntilClear;
        boolean toggledThisPass;
        boolean touchedThisTick;
        boolean reachedOppositeSide;
        int missingTicks;
        double maxOppositeProgress;
        long lastMovementGameTime;
        long lastSweptGameTime;
        long createdGameTime;
        long completedGameTime;

        SensorCrossingState(int side) {
            this(side, side != 0);
        }

        SensorCrossingState(int side, boolean trustedStart) {
            this.startSide = side;
            this.lastSide = side;
            this.startSideTrusted = trustedStart && side != 0;
            this.cancelledUntilClear = false;
            this.toggledThisPass = false;
            this.touchedThisTick = true;
            this.reachedOppositeSide = false;
            this.missingTicks = 0;
            this.maxOppositeProgress = Double.NEGATIVE_INFINITY;
            this.lastMovementGameTime = Long.MIN_VALUE;
            this.lastSweptGameTime = Long.MIN_VALUE;
            this.createdGameTime = Long.MIN_VALUE;
            this.completedGameTime = Long.MIN_VALUE;
        }
    }

    public CombinationFizzlerEmitterTileEntity() {
        super(TileEntityTypeInit.COMBINATION_FIZZLER_EMITTER.get());
    }

    @Override
    public void tick() {
        if (level == null || level.isClientSide) return;
        handleAntlineActivation();
        handleCombinationMoralitySensorScan();
    }

    private void handleAntlineActivation() {
        World world = this.level;
        BlockState state = this.getBlockState();
        BlockPos pos = this.getBlockPos();

        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) return;

        boolean activated = state.getValue(CombinationFizzlerEmitterBlock.ACTIVE);
        Direction facing = state.getValue(CombinationFizzlerEmitterBlock.FACING);
        Direction upDirection = ((CombinationFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);

        int distance = this.distanceToOtherSide(facing, upDirection);

        if (distance == 0) {
            if (activated) {
                this.setActive(false, 0, facing, upDirection, CombinationFizzlerMode.NONE);
            }
            return;
        }

        BlockPos otherEmitterPos = pos.relative(facing, distance);
        ControlState controls = readDirectionalSecondaryControls(state, world, pos, otherEmitterPos);

        Boolean linkedModeOutput = LinkageIndicatorHelper.getLinkedModeSwitchActive(world, this);
        Boolean directLinkagePowerOutput = LinkageIndicatorHelper.getDirectCustomDesiredActive(world, this);
        Boolean linkedPowerOutput = LinkageIndicatorHelper.getLinkedDesiredActive(world, this);

        boolean hasModeInput = controls.hasModeInput || linkedModeOutput != null;
        boolean modeActive = controls.hasModeInput ? controls.modeSwitchActive : false;
        if (linkedModeOutput != null) {
            modeActive = controls.hasModeInput ? (modeActive && linkedModeOutput) : linkedModeOutput;
        }

        boolean powerActive = controls.powerActive;
        if (directLinkagePowerOutput != null) {
            // Linkage power is another required input, never an override of ordinary
            // indicators.  A powered Linkage Indicator therefore cannot force a
            // Combination Fizzler on while another power indicator is off.
            powerActive = powerActive && directLinkagePowerOutput;
        }
        if (linkedPowerOutput != null) {
            powerActive = powerActive && linkedPowerOutput;
        }

        this.modeSwitchActive = hasModeInput && modeActive;
        this.controlPowerActive = powerActive;

        CombinationFizzlerMode activeMode = getActiveMode();
        boolean shouldBeActive = powerActive && activeMode.isConfigured();

        if (activated != shouldBeActive || lastActiveMode != activeMode) {
            CombinationFizzlerMode previousMode = lastActiveMode;
            lastActiveMode = activeMode;
            this.setActive(shouldBeActive, distance, facing, upDirection, activeMode, previousMode);
            setChanged();
        }
    }

    public void setActive(boolean active, int distance, Direction facing, Direction upDirection, CombinationFizzlerMode activeMode) {
        setActive(active, distance, facing, upDirection, activeMode, lastActiveMode);
    }

    public void setActive(boolean active, int distance, Direction facing, Direction upDirection, CombinationFizzlerMode activeMode, CombinationFizzlerMode previousMode) {
        if (distance <= 0) {
            if (previousMode == CombinationFizzlerMode.MORALITY_SENSOR) {
                notifyCombinationSensorSpanNeighbors(facing, distance, upDirection);
            }
            setEmitterVisualState(this.getBlockPos(), false, activeMode);
            return;
        }

        boolean sensorWasLive = previousMode == CombinationFizzlerMode.MORALITY_SENSOR
                || isCurrentCombinationSensorSpan(facing, distance, upDirection);
        boolean sensorWillBeLive = active && activeMode == CombinationFizzlerMode.MORALITY_SENSOR;

        if (sensorWasLive && !sensorWillBeLive) {
            clearLiveCombinationSensorOutput(facing, distance, upDirection);
        }

        setField(active, distance, facing, upDirection, activeMode);

        BlockPos oppositeEmitterPos = this.getBlockPos().relative(facing, distance);
        BlockState oppositeEmitterState = this.level.getBlockState(oppositeEmitterPos);

        SoundEvent soundEvent = active ? SoundInit.FIZZLER_ACTIVATE.get() : SoundInit.FIZZLER_DEACTIVATE.get();
        float pitch = (ModUtil.randomSoundPitch() + 2) / 3;
        this.level.playSound(null, this.getBlockPos().relative(facing, distance / 2), soundEvent, SoundCategory.BLOCKS, 1, pitch);

        setEmitterVisualState(oppositeEmitterPos, active, activeMode);
        setEmitterVisualState(this.getBlockPos(), active, activeMode);

        BlockState updatedOppositeState = this.level.getBlockState(oppositeEmitterPos);
        BlockState updatedThisState = this.level.getBlockState(this.getBlockPos());
        ((CombinationFizzlerEmitterBlock) updatedOppositeState.getBlock()).updateAllNeighbors(this.level, oppositeEmitterPos, updatedOppositeState);
        ((CombinationFizzlerEmitterBlock) updatedThisState.getBlock()).updateAllNeighbors(this.level, this.getBlockPos(), updatedThisState);

        if (activeMode == CombinationFizzlerMode.MORALITY_SENSOR || sensorWasLive) {
            notifyCombinationSensorSpanNeighbors(facing, distance, upDirection);
        }
    }

    private boolean isCurrentCombinationSensorSpan(Direction facing, int distance, Direction upDirection) {
        if (this.level == null || distance <= 0) {
            return false;
        }

        if (isCombinationSensorPart(this.getBlockPos())) return true;
        if (isCombinationSensorPart(this.getBlockPos().relative(upDirection))) return true;

        BlockPos otherEmitter = this.getBlockPos().relative(facing, distance);
        if (isCombinationSensorPart(otherEmitter)) return true;
        if (isCombinationSensorPart(otherEmitter.relative(upDirection))) return true;

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            if (isCombinationSensorPart(lowerPos) || isCombinationSensorPart(upperPos)) {
                return true;
            }
        }

        return false;
    }

    private boolean isCombinationSensorPart(BlockPos pos) {
        if (pos == null || this.level == null) {
            return false;
        }

        BlockState state = this.level.getBlockState(pos);
        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock) {
            return state.hasProperty(CombinationFizzlerEmitterBlock.MODE)
                    && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.MORALITY_SENSOR;
        }
        if (state.getBlock() instanceof CombinationFizzlerFieldBlock) {
            return state.hasProperty(CombinationFizzlerFieldBlock.MODE)
                    && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.MORALITY_SENSOR;
        }
        return false;
    }

    private void clearLiveCombinationSensorOutput(Direction facing, int distance, Direction upDirection) {
        if (this.level == null || distance <= 0) {
            return;
        }

        // Turn the live blockstate output off before the field is removed or replaced.
        writeMoralityPowered(this.getBlockPos(), false);
        writeMoralityPowered(this.getBlockPos().relative(upDirection), false);

        BlockPos otherEmitter = this.getBlockPos().relative(facing, distance);
        writeMoralityPowered(otherEmitter, false);
        writeMoralityPowered(otherEmitter.relative(upDirection), false);

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            writeMoralityPowered(lowerPos, false);
            writeMoralityPowered(upperPos, false);
        }

        notifyCombinationSensorOutputs(facing, distance, upDirection);
        notifyCombinationSensorSpanNeighbors(facing, distance, upDirection);
    }

    private void setEmitterVisualState(BlockPos pos, boolean active, CombinationFizzlerMode mode) {
        if (this.level == null || pos == null) {
            return;
        }

        BlockState state = this.level.getBlockState(pos);
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) {
            return;
        }

        CombinationFizzlerMode safeMode = mode == null ? CombinationFizzlerMode.NONE : mode;
        CombinationFizzlerEmitterBlock block = (CombinationFizzlerEmitterBlock) state.getBlock();
        BlockPos mainPos = block.getMainPosition(state, pos);
        BlockState mainState = this.level.getBlockState(mainPos);
        if (!(mainState.getBlock() instanceof CombinationFizzlerEmitterBlock)) {
            return;
        }

        Direction up = block.getUpperDirection(mainState);
        BlockPos upperPos = mainPos.relative(up);
        BlockState upperState = this.level.getBlockState(upperPos);

        this.level.setBlock(mainPos, mainState
                .setValue(CombinationFizzlerEmitterBlock.ACTIVE, active)
                .setValue(CombinationFizzlerEmitterBlock.POWERED, safeMode == CombinationFizzlerMode.MORALITY_SENSOR && sensorStoredPowered)
                .setValue(CombinationFizzlerEmitterBlock.MODE, safeMode), 18);

        if (upperState.getBlock() instanceof CombinationFizzlerEmitterBlock) {
            this.level.setBlock(upperPos, upperState
                    .setValue(CombinationFizzlerEmitterBlock.ACTIVE, active)
                    .setValue(CombinationFizzlerEmitterBlock.POWERED, safeMode == CombinationFizzlerMode.MORALITY_SENSOR && sensorStoredPowered)
                    .setValue(CombinationFizzlerEmitterBlock.MODE, safeMode), 18);
        }
    }

    public void setField(boolean active, int distance, Direction facing, Direction upDirection, CombinationFizzlerMode activeMode) {
        boolean rotated = this.getBlockState().getValue(CombinationFizzlerEmitterBlock.ROTATED);
        CombinationFizzlerMode safeMode = activeMode == null ? CombinationFizzlerMode.NONE : activeMode;

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);

            if (active) {
                CombinationFizzlerFieldBlock.Edge edge = CombinationFizzlerFieldBlock.Edge.CENTER;
                if (i == 1) {
                    edge = CombinationFizzlerFieldBlock.Edge.LEFT;
                } else if (i == distance - 1) {
                    edge = CombinationFizzlerFieldBlock.Edge.RIGHT;
                }

                BlockState field = BlockInit.COMBINATION_FIZZLER_FIELD.get().defaultBlockState()
                        .setValue(CombinationFizzlerFieldBlock.ROTATED, rotated)
                        .setValue(CombinationFizzlerFieldBlock.AXIS, facing.getAxis())
                        .setValue(CombinationFizzlerFieldBlock.MODE, safeMode)
                        .setValue(CombinationFizzlerFieldBlock.POWERED, safeMode == CombinationFizzlerMode.MORALITY_SENSOR && sensorStoredPowered)
                        .setValue(CombinationFizzlerFieldBlock.EDGE, edge);

                this.level.setBlock(lowerPos, field.setValue(CombinationFizzlerFieldBlock.HALF, DoubleBlockHalf.LOWER), 18);
                this.level.setBlock(upperPos, field.setValue(CombinationFizzlerFieldBlock.HALF, DoubleBlockHalf.UPPER), 18);
            } else {
                this.level.setBlock(lowerPos, Blocks.AIR.defaultBlockState(), 18);
                this.level.setBlock(upperPos, Blocks.AIR.defaultBlockState(), 18);
            }
        }
    }

    public int distanceToOtherSide(Direction direction, Direction upDirection) {
        for (int i = 1; i <= MAX_DISTANCE; i++) {
            BlockState lowerState = this.level.getBlockState(this.getBlockPos().relative(direction, i));
            BlockState upperState = this.level.getBlockState(this.getBlockPos().relative(direction, i).relative(upDirection));

            if (this.isOtherSide(lowerState, direction, false) && this.isOtherSide(upperState, direction, true)) {
                return i;
            }

            if (this.isBlockingField(lowerState, direction, false) || this.isBlockingField(upperState, direction, true)) {
                return 0;
            }
        }

        return 0;
    }

    public boolean isBlockingField(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof CombinationFizzlerFieldBlock) {
            return state.getValue(CombinationFizzlerFieldBlock.AXIS) != direction.getAxis()
                    || upper != (state.getValue(CombinationFizzlerFieldBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return !state.getMaterial().isReplaceable();
    }

    public boolean isOtherSide(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock) {
            return state.getValue(CombinationFizzlerEmitterBlock.FACING) == direction.getOpposite()
                    && upper == (state.getValue(CombinationFizzlerEmitterBlock.HALF) == DoubleBlockHalf.UPPER);
        }

        return false;
    }

    private ControlState readDirectionalSecondaryControls(BlockState state, World world, BlockPos pos, BlockPos otherEmitterPos) {
        List<BlockPos> positions = getDualIndicatorPositions(state, world, pos);
        positions.addAll(getDualIndicatorPositions(world.getBlockState(otherEmitterPos), world, otherEmitterPos));

        boolean hasModeIndicators = false;
        boolean allModeIndicatorsPowered = true;

        boolean hasPowerIndicators = false;
        boolean allPowerIndicatorsPowered = true;

        for (BlockPos indicatorPos : positions) {
            BlockState indicatorState = world.getBlockState(indicatorPos);
            if (!isSupportedInputIndicator(indicatorState)) {
                continue;
            }
            if (TestElementDisableConfiguration.isDisabled(indicatorState)) {
                continue;
            }
            if (indicatorState.getBlock() instanceof AntlineIndicatorBlock
                    && !AntlineIndicatorOutputConfiguration.allows(
                            world, indicatorPos, AntlineIndicatorOutputConfiguration.Category.FIZZLERS_FIELDS)) {
                continue;
            }

            boolean modeConnection = hasModeSwitchConnection(indicatorState, world, indicatorPos);
            boolean modeActive = modeConnection && isModeSwitchActive(indicatorState, world, indicatorPos);
            boolean powerConnection = hasPowerControlConnection(indicatorState, world, indicatorPos);
            boolean powerActive = powerConnection && isPowerControlActive(indicatorState, world, indicatorPos);

            if (modeConnection) {
                hasModeIndicators = true;
                if (!modeActive) {
                    allModeIndicatorsPowered = false;
                }
            }

            if (powerConnection) {
                hasPowerIndicators = true;
                if (!powerActive) {
                    allPowerIndicatorsPowered = false;
                }
            }

            // Keep both indicator types visually synced to the fizzler mode.
            CombinationFizzlerMode visualMode = CombinationFizzlerMode.NONE;
            if (modeConnection) {
                visualMode = modeActive && secondaryMode.isConfigured() ? secondaryMode : primaryMode;
            } else if (powerConnection) {
                visualMode = getActiveMode();
            }
            setIndicatorVisualMode(indicatorState, world, indicatorPos, visualMode);
        }

        // AP Tardaline devices/cables are power-only inputs, not mode selectors.
        // Their tally includes dark attached cables, so they cannot be treated as absent.
        net.portalmod.common.sorted.antline.indicator.IndicatorInfo apPower =
                net.glacier.util.AperturePropsPowerCompatibility.fold(
                        new net.portalmod.common.sorted.antline.indicator.IndicatorInfo(0, 0),
                        world, positions, state, pos);
        apPower = net.glacier.util.AperturePropsPowerCompatibility.foldCable(
                apPower, world, world.getBlockState(otherEmitterPos), otherEmitterPos);
        if (apPower.hasIndicators) {
            hasPowerIndicators = true;
            if (!apPower.allIndicatorsActivated) allPowerIndicatorsPowered = false;
        }

        boolean mode = hasModeIndicators && allModeIndicatorsPowered;
        boolean power = !hasPowerIndicators || allPowerIndicatorsPowered;
        return new ControlState(mode, power, hasModeIndicators, hasPowerIndicators);
    }

    private boolean isSupportedInputIndicator(BlockState state) {
        if (state == null) return false;
        Block block = state.getBlock();
        return block instanceof SecondaryInputIndicatorBlock
                || block instanceof DualInputIndicatorBlock
                || block instanceof AntlineIndicatorBlock;
    }

    private boolean hasModeSwitchConnection(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).hasModeSwitchConnection(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).hasModeSwitchConnection(state, world, pos);
        }
        // PortalMod's normal Antline Indicator is power-only for combo fizzlers.
        return false;
    }

    private boolean isModeSwitchActive(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).isModeSwitchActive(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).isModeSwitchActive(state, world, pos);
        }
        // PortalMod's normal Antline Indicator is power-only for combo fizzlers.
        return false;
    }

    private boolean hasPowerControlConnection(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).hasPowerControlConnection(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).hasPowerControlConnection(state, world, pos);
        }
        if (state.getBlock() instanceof AntlineIndicatorBlock) {
            return hasNormalIndicatorAntlineConnection(state, world, pos);
        }
        return false;
    }

    private boolean isPowerControlActive(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).isPowerControlActive(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).isPowerControlActive(state, world, pos);
        }
        if (state.getBlock() instanceof AntlineIndicatorBlock) {
            return isNormalIndicatorAntlineActive(state, world, pos);
        }
        return false;
    }

    private boolean hasNormalIndicatorAntlineConnection(BlockState state, World world, BlockPos pos) {
        return checkNormalIndicatorAntline(state, world, pos, false);
    }

    private boolean isNormalIndicatorAntlineActive(BlockState state, World world, BlockPos pos) {
        return checkNormalIndicatorAntline(state, world, pos, true);
    }

    private boolean checkNormalIndicatorAntline(BlockState state, World world, BlockPos pos, boolean requireActive) {
        if (world == null || pos == null || state == null || !(state.getBlock() instanceof AntlineIndicatorBlock)) {
            return false;
        }

        AntlineIndicatorBlock indicator = (AntlineIndicatorBlock) state.getBlock();
        Direction horsedOn = indicator.getHorsedOn(state);
        boolean hasConnection = false;
        boolean rawActive = false;

        for (Direction sideDirection : Direction.values()) {
            if (!indicator.antlineConnectsInDirection(sideDirection, state)) {
                continue;
            }

            BlockPos neighborPos = pos.relative(sideDirection);
            BlockState neighborState = world.getBlockState(neighborPos);
            Block neighborBlock = neighborState.getBlock();

            if (neighborBlock instanceof AntlineActivator
                    && ((AntlineActivator) neighborBlock).antlineConnectsInDirection(sideDirection.getOpposite(), neighborState)
                    && ((AntlineActivator) neighborBlock).getHorsedOn(neighborState) == horsedOn) {
                hasConnection = true;
                if (((AntlineActivator) neighborBlock).isAntlineActive(neighborState)) {
                    rawActive = true;
                }
                continue;
            }

            if (neighborBlock instanceof AntlineBlock) {
                TileEntity tileEntity = world.getBlockEntity(neighborPos);
                if (!(tileEntity instanceof AntlineTileEntity)) {
                    continue;
                }

                AntlineTileEntity tile = (AntlineTileEntity) tileEntity;
                AntlineTileEntity.Side side = tile.getSideMap().get(horsedOn);
                if (side != null && side.hasConnection(sideDirection.getOpposite())) {
                    hasConnection = true;
                    if (side.isActive()) {
                        rawActive = true;
                    }
                }
            }
        }

        if (!requireActive) {
            return hasConnection;
        }

        boolean reversed = state.hasProperty(AntlineIndicatorBlock.REVERSED)
                && state.getValue(AntlineIndicatorBlock.REVERSED);
        return hasConnection && (reversed ? !rawActive : rawActive);
    }

    private void setIndicatorVisualMode(BlockState state, World world, BlockPos pos, CombinationFizzlerMode mode) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            ((DualInputIndicatorBlock) state.getBlock()).setVisualMode(state, world, pos, mode);
            return;
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            ((SecondaryInputIndicatorBlock) state.getBlock()).setVisualMode(state, world, pos, mode);
        }
    }

    public List<BlockPos> getDualIndicatorPositions(BlockState state, World world, BlockPos pos) {
        Direction up = ((CombinationFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        Direction backwards = state.getValue(CombinationFizzlerEmitterBlock.FACING).getOpposite();
        Direction facing = state.getValue(CombinationFizzlerEmitterBlock.FACING);

        List<BlockPos> positions = new ArrayList<>();

        // Search a tight shell around both halves of the emitter.
        BlockPos lower = pos;
        BlockPos upper = pos.relative(up);

        addEmitterShellPositions(positions, lower, facing, up, backwards);
        addEmitterShellPositions(positions, upper, facing, up, backwards);

        return positions;
    }

    private static void addEmitterShellPositions(List<BlockPos> positions, BlockPos origin, Direction facing, Direction up, Direction backwards) {
        Direction side = getPerpendicularSide(facing, up);

        addUnique(positions, origin.relative(up));
        addUnique(positions, origin.relative(up.getOpposite()));
        addUnique(positions, origin.relative(side));
        addUnique(positions, origin.relative(side.getOpposite()));
        addUnique(positions, origin.relative(backwards));
        addUnique(positions, origin.relative(backwards).relative(up));
        addUnique(positions, origin.relative(backwards).relative(up.getOpposite()));
        addUnique(positions, origin.relative(backwards).relative(side));
        addUnique(positions, origin.relative(backwards).relative(side.getOpposite()));
    }

    private static Direction getPerpendicularSide(Direction facing, Direction up) {
        for (Direction direction : Direction.values()) {
            if (direction.getAxis().isVertical() && up.getAxis().isVertical()) {
                continue;
            }

            if (direction.getAxis() == facing.getAxis() || direction.getAxis() == up.getAxis()) {
                continue;
            }

            return direction;
        }

        return facing.getClockWise();
    }

    private static void addUnique(List<BlockPos> positions, BlockPos pos) {
        if (!positions.contains(pos)) {
            positions.add(pos);
        }
    }

    public List<BlockPos> getIndicatorPositions(BlockState state, World world, BlockPos pos) {
        return getDualIndicatorPositions(state, world, pos);
    }

    public void setPrimaryMode(CombinationFizzlerMode mode) {
        this.primaryMode = mode == null ? CombinationFizzlerMode.NONE : mode;
        setChanged();
    }

    public void setSecondaryMode(CombinationFizzlerMode mode) {
        this.secondaryMode = mode == null ? CombinationFizzlerMode.NONE : mode;
        setChanged();
    }

    public CombinationFizzlerMode getPrimaryMode() { return primaryMode; }
    public CombinationFizzlerMode getSecondaryMode() { return secondaryMode; }
    public boolean isModeSwitchActive() { return modeSwitchActive; }
    public boolean isControlPowerActive() { return controlPowerActive; }
    public boolean isSecondaryInputActive() { return modeSwitchActive; }

    public CombinationFizzlerMode getActiveMode() {
        return modeSwitchActive && secondaryMode.isConfigured() ? secondaryMode : primaryMode;
    }

    public boolean isConfigured() {
        return primaryMode.isConfigured() || secondaryMode.isConfigured();
    }

    /** Mirrors the real MoralitySensorEmitterTileEntity player-contact path: touching the beam only updates crossing state. */
    public void onMoralitySensorPlayerInside(PlayerEntity player) {
        if (player == null || this.level == null || this.level.isClientSide) {
            return;
        }

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) {
            return;
        }

        if (!state.getValue(CombinationFizzlerEmitterBlock.ACTIVE)
                || state.getValue(CombinationFizzlerEmitterBlock.MODE) != CombinationFizzlerMode.MORALITY_SENSOR) {
            return;
        }

        sensorSawPlayerThisTick = true;
        sensorTicksWithoutPlayer = 0;

        Direction facing = state.getValue(CombinationFizzlerEmitterBlock.FACING);
        Direction upDirection = ((CombinationFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = this.distanceToOtherSide(facing, upDirection);
        if (distance <= 0) {
            return;
        }

        UUID playerId = player.getUUID();
        FastFieldPlayerTickHandler.rememberSensorController(player, this);
        if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(player)) {
            sensorPlayerCrossings.remove(playerId);
            return;
        }

        double currentSigned = getCombinationSensorSignedPlayerBeamDistance(
                player, facing, upDirection);
        int currentSide = classifyCombinationSensorSide(currentSigned);
        net.minecraft.util.math.vector.Vector3d previousCenter =
                FastFieldPlayerTickHandler.getContinuousPreviousCenter(player);
        double previousSigned = previousCenter == null
                ? Double.NaN
                : getCombinationSensorSignedPlayerBeamDistance(
                        previousCenter, facing, upDirection);
        int previousSide = classifyTrustedPreviousCombinationSensorSide(previousSigned);

        SensorCrossingState crossing = sensorPlayerCrossings.get(playerId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            if (firstKnownSide == 0) {
                crossing = new SensorCrossingState(0, false);
            } else {
                // Normal entityInside contact is already a valid slow-movement entrance.
                crossing = new SensorCrossingState(firstKnownSide, true);
            }
            crossing.createdGameTime = this.level.getGameTime();
            sensorPlayerCrossings.put(playerId, crossing);
        }

        long gameTime = this.level.getGameTime();
        double fullExitDistance = getCombinationSensorPlayerFullExitDistance(
                player, facing, upDirection);
        if (crossing.toggledThisPass) {
            double rearmDistance = Double.isNaN(previousSigned) ? currentSigned : previousSigned;
            if (!tryRearmCompletedCombinationSensorCrossing(
                    crossing, rearmDistance, fullExitDistance, gameTime)) {
                crossing.touchedThisTick = true;
                crossing.missingTicks = 0;
                return;
            }
        }

        crossing.touchedThisTick = true;
        crossing.missingTicks = 0;
        if (crossing.cancelledUntilClear) return;

        if (crossing.lastMovementGameTime != gameTime) {
            if (previousSide != 0) {
                trustCombinationSensorStart(crossing, previousSide, previousSigned);
                observeCombinationSensorDistance(crossing, previousSigned);
                observeCombinationSensorDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            } else if (crossing.startSideTrusted) {
                observeCombinationSensorDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            }
        }
    }

    /** Continuous player-path fallback for the Combination Fizzler's Mortality Sensor mode. */
    public void onMoralitySensorPlayerSweptThrough(PlayerEntity player, net.minecraft.util.math.vector.Vector3d previousCenterPosition) {
        if (player == null || previousCenterPosition == null || this.level == null || this.level.isClientSide) return;
        if (!player.isAlive() || player.isSpectator()) return;

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) return;
        if (!state.getValue(CombinationFizzlerEmitterBlock.ACTIVE)
                || state.getValue(CombinationFizzlerEmitterBlock.MODE) != CombinationFizzlerMode.MORALITY_SENSOR) return;

        Direction facing = state.getValue(CombinationFizzlerEmitterBlock.FACING);
        Direction upDirection = ((CombinationFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = this.distanceToOtherSide(facing, upDirection);
        if (distance <= 0) return;

        FastFieldPlayerTickHandler.rememberSensorController(player, this);
        UUID playerId = player.getUUID();
        if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(player)) {
            sensorPlayerCrossings.remove(playerId);
            return;
        }

        double previousSigned = getCombinationSensorSignedPlayerBeamDistance(previousCenterPosition, facing, upDirection);
        double currentSigned = getCombinationSensorSignedPlayerBeamDistance(player, facing, upDirection);
        int previousSide = classifyTrustedPreviousCombinationSensorSide(previousSigned);
        int currentSide = classifyCombinationSensorSide(currentSigned);

        sensorSawPlayerThisTick = true;
        sensorTicksWithoutPlayer = 0;

        SensorCrossingState crossing = sensorPlayerCrossings.get(playerId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            if (firstKnownSide == 0) {
                crossing = new SensorCrossingState(0, false);
            } else {
                crossing = new SensorCrossingState(firstKnownSide, true);
            }
            crossing.createdGameTime = this.level.getGameTime();
            sensorPlayerCrossings.put(playerId, crossing);
        }

        long gameTime = this.level.getGameTime();
        double fullExitDistance = getCombinationSensorPlayerFullExitDistance(
                player, facing, upDirection);
        if (crossing.toggledThisPass
                && !tryRearmCompletedCombinationSensorCrossing(
                        crossing, previousSigned, fullExitDistance, gameTime)) {
            crossing.touchedThisTick = true;
            crossing.missingTicks = 0;
            return;
        }

        crossing.touchedThisTick = true;
        crossing.missingTicks = 0;
        if (crossing.cancelledUntilClear) {
            return;
        }

        if (crossing.lastSweptGameTime != gameTime) {
            if (previousSide != 0) {
                if (crossing.createdGameTime == gameTime) {
                    correctCombinationSensorStartFromExactSegment(
                            crossing, previousSide, previousSigned);
                } else {
                    trustCombinationSensorStart(crossing, previousSide, previousSigned);
                }
                observeCombinationSensorDistance(crossing, previousSigned);
            }
            observeCombinationSensorDistance(crossing, currentSigned);
            crossing.lastSweptGameTime = gameTime;
            crossing.lastMovementGameTime = gameTime;
        }

        if (sensorPlayerEntryArmed
                && isCompletedCombinationSensorCrossing(
                        crossing,
                        currentSigned,
                        fullExitDistance)) {
            markCombinationSensorCrossingCompleted(crossing, gameTime);
            boolean nextPowered = !state.getValue(CombinationFizzlerEmitterBlock.POWERED);
            setMoralitySensorPowered(nextPowered, distance, facing, upDirection, true);
            sensorPlayerEntryArmed = true;
        }
    }

    private static int classifyCombinationSensorSide(double signedDistance) {
        if (signedDistance > CROSSING_SIDE_EPSILON) return 1;
        if (signedDistance < -CROSSING_SIDE_EPSILON) return -1;
        return 0;
    }

    /** See the standalone Morality Sensor: only the continuous previous sample uses raw sign. */
    private static int classifyTrustedPreviousCombinationSensorSide(double signedDistance) {
        if (Double.isNaN(signedDistance)) return 0;
        if (signedDistance > TRUSTED_PREVIOUS_SIDE_EPSILON) return 1;
        if (signedDistance < -TRUSTED_PREVIOUS_SIDE_EPSILON) return -1;
        return 0;
    }

    private static void trustCombinationSensorStart(SensorCrossingState crossing,
                                                    int side,
                                                    double signedDistance) {
        if (crossing == null || crossing.cancelledUntilClear
                || crossing.startSideTrusted || side == 0) {
            return;
        }
        crossing.startSide = side;
        crossing.lastSide = side;
        crossing.startSideTrusted = true;
        crossing.reachedOppositeSide = false;
        crossing.maxOppositeProgress = -side * signedDistance;
    }

    private static void correctCombinationSensorStartFromExactSegment(
            SensorCrossingState crossing, int side, double signedDistance) {
        if (crossing == null || crossing.toggledThisPass || side == 0) return;
        crossing.startSide = side;
        crossing.lastSide = side;
        crossing.startSideTrusted = true;
        crossing.cancelledUntilClear = false;
        crossing.reachedOppositeSide = false;
        crossing.maxOppositeProgress = -side * signedDistance;
    }

    private static void markCombinationSensorCrossingCompleted(
            SensorCrossingState crossing, long gameTime) {
        if (crossing == null) return;
        crossing.toggledThisPass = true;
        crossing.completedGameTime = gameTime;
        crossing.lastMovementGameTime = gameTime;
    }

    private static boolean tryRearmCompletedCombinationSensorCrossing(
            SensorCrossingState crossing,
            double signedDistance,
            double fullExitDistance,
            long gameTime) {
        if (crossing == null || !crossing.toggledThisPass
                || gameTime <= crossing.completedGameTime
                || crossing.startSide == 0 || Double.isNaN(signedDistance)) {
            return false;
        }

        int exitSide = -crossing.startSide;
        int currentSide = classifyCombinationSensorSide(signedDistance);
        if (currentSide != exitSide
                || exitSide * signedDistance < fullExitDistance) {
            return false;
        }

        resetCombinationSensorCrossingFromSide(crossing, exitSide, signedDistance, gameTime);
        return true;
    }

    private static void resetCombinationSensorCrossingFromSide(
            SensorCrossingState crossing,
            int side,
            double signedDistance,
            long gameTime) {
        crossing.startSide = side;
        crossing.lastSide = side;
        crossing.startSideTrusted = side != 0;
        crossing.cancelledUntilClear = false;
        crossing.toggledThisPass = false;
        crossing.touchedThisTick = false;
        crossing.reachedOppositeSide = false;
        crossing.missingTicks = 0;
        crossing.maxOppositeProgress = side == 0
                ? Double.NEGATIVE_INFINITY
                : -side * signedDistance;
        crossing.lastMovementGameTime = Long.MIN_VALUE;
        crossing.lastSweptGameTime = Long.MIN_VALUE;
        crossing.createdGameTime = gameTime;
        crossing.completedGameTime = Long.MIN_VALUE;
    }

    private static void observeCombinationSensorDistance(SensorCrossingState crossing,
                                                         double signedDistance) {
        if (crossing == null || crossing.cancelledUntilClear
                || !crossing.startSideTrusted || Double.isNaN(signedDistance)) {
            return;
        }

        int side = classifyCombinationSensorSide(signedDistance);
        crossing.lastSide = side;
        double progress = -crossing.startSide * signedDistance;
        if (progress > crossing.maxOppositeProgress) {
            crossing.maxOppositeProgress = progress;
        }
        if (side != 0 && side != crossing.startSide) {
            crossing.reachedOppositeSide = true;
        }
    }

    private static boolean isCompletedCombinationSensorCrossing(
            SensorCrossingState crossing,
            double signedDistance,
            double fullExitDistance) {
        if (crossing == null || !crossing.startSideTrusted
                || crossing.cancelledUntilClear || crossing.toggledThisPass) {
            return false;
        }
        double progress = -crossing.startSide * signedDistance;
        return crossing.reachedOppositeSide
                && progress >= fullExitDistance;
    }

    /** Exact center-plane distance needed for the current rotated AABB to clear. */
    private double getCombinationSensorPlayerFullExitDistance(PlayerEntity player,
                                                               Direction facing,
                                                               Direction upDirection) {
        if (player == null) {
            return SENSOR_PLANE_HALF_THICKNESS
                    + SENSOR_SCAN_NORMAL_INFLATE
                    + FULL_EXIT_MARGIN;
        }

        Vector3i normal = upDirection.getNormal().cross(facing.getNormal());
        AxisAlignedBB box = player.getBoundingBox();
        double halfExtent = Math.abs(normal.getX()) * box.getXsize() * 0.5D
                + Math.abs(normal.getY()) * box.getYsize() * 0.5D
                + Math.abs(normal.getZ()) * box.getZsize() * 0.5D;
        return halfExtent
                + SENSOR_PLANE_HALF_THICKNESS
                + SENSOR_SCAN_NORMAL_INFLATE
                + FULL_EXIT_MARGIN;
    }

    private boolean isPlayerWithinCombinationSensorInPlaneSpan(
            PlayerEntity player,
            int distance,
            Direction facing,
            Direction upDirection) {
        if (player == null || distance <= 0) return false;

        BlockPos origin = this.getBlockPos();
        BlockPos oppositeEmitter = origin.relative(facing, distance);
        AxisAlignedBB span = new AxisAlignedBB(origin)
                .minmax(new AxisAlignedBB(origin.relative(upDirection)))
                .minmax(new AxisAlignedBB(oppositeEmitter))
                .minmax(new AxisAlignedBB(oppositeEmitter.relative(upDirection)));
        AxisAlignedBB playerBox = player.getBoundingBox();
        Vector3i normal = upDirection.getNormal().cross(facing.getNormal());
        double tolerance = SENSOR_SCAN_INFLATE;

        if (normal.getX() != 0) {
            return combinationSensorRangesOverlap(playerBox.minY, playerBox.maxY,
                    span.minY - tolerance, span.maxY + tolerance)
                    && combinationSensorRangesOverlap(playerBox.minZ, playerBox.maxZ,
                    span.minZ - tolerance, span.maxZ + tolerance);
        }
        if (normal.getY() != 0) {
            return combinationSensorRangesOverlap(playerBox.minX, playerBox.maxX,
                    span.minX - tolerance, span.maxX + tolerance)
                    && combinationSensorRangesOverlap(playerBox.minZ, playerBox.maxZ,
                    span.minZ - tolerance, span.maxZ + tolerance);
        }
        return combinationSensorRangesOverlap(playerBox.minX, playerBox.maxX,
                span.minX - tolerance, span.maxX + tolerance)
                && combinationSensorRangesOverlap(playerBox.minY, playerBox.maxY,
                span.minY - tolerance, span.maxY + tolerance);
    }

    private static boolean combinationSensorRangesOverlap(
            double firstMin,
            double firstMax,
            double secondMin,
            double secondMax) {
        return firstMax >= secondMin && firstMin <= secondMax;
    }

    private double getCombinationSensorSignedPlayerBeamDistance(net.minecraft.util.math.vector.Vector3d playerCenter,
                                                                  Direction facing,
                                                                  Direction upDirection) {
        Vector3i normal = upDirection.getNormal().cross(facing.getNormal());
        double dx = playerCenter.x - (this.getBlockPos().getX() + 0.5D);
        double dy = playerCenter.y - (this.getBlockPos().getY() + 0.5D);
        double dz = playerCenter.z - (this.getBlockPos().getZ() + 0.5D);
        return dx * normal.getX() + dy * normal.getY() + dz * normal.getZ();
    }

    private void handleCombinationMoralitySensorScan() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) {
            return;
        }

        if (!state.getValue(CombinationFizzlerEmitterBlock.ACTIVE)
                || state.getValue(CombinationFizzlerEmitterBlock.MODE) != CombinationFizzlerMode.MORALITY_SENSOR) {
            resetCombinationSensorTracking();
            return;
        }

        Direction facing = state.getValue(CombinationFizzlerEmitterBlock.FACING);
        Direction upDirection = ((CombinationFizzlerEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = this.distanceToOtherSide(facing, upDirection);
        if (distance <= 0) {
            resetCombinationSensorTracking();
            return;
        }

        scanCombinationSensorPlayers(distance, facing, upDirection);

        if (sensorSawPlayerThisTick) {
            sensorTicksWithoutPlayer = 0;
        } else if (sensorTicksWithoutPlayer < SENSOR_RESET_GRACE_TICKS) {
            sensorTicksWithoutPlayer++;
        }

        if (sensorTicksWithoutPlayer >= SENSOR_RESET_GRACE_TICKS) {
            sensorPlayerEntryArmed = true;
        }

        sensorSawPlayerThisTick = false;
        pruneCombinationSensorCrossings(state, distance, facing, upDirection);
    }

    private void resetCombinationSensorTracking() {
        sensorSawPlayerThisTick = false;
        sensorTicksWithoutPlayer = SENSOR_RESET_GRACE_TICKS;
        sensorPlayerEntryArmed = true;
        sensorPlayerCrossings.clear();
    }

    private void scanCombinationSensorPlayers(int distance, Direction facing, Direction upDirection) {
        Set<UUID> scannedTargets = new HashSet<>();

        scanCombinationSensorPlayersInCell(this.getBlockPos(), scannedTargets);
        scanCombinationSensorPlayersInCell(this.getBlockPos().relative(upDirection), scannedTargets);

        BlockPos otherEmitter = this.getBlockPos().relative(facing, distance);
        scanCombinationSensorPlayersInCell(otherEmitter, scannedTargets);
        scanCombinationSensorPlayersInCell(otherEmitter.relative(upDirection), scannedTargets);

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            scanCombinationSensorPlayersInCell(lowerPos, scannedTargets);
            scanCombinationSensorPlayersInCell(upperPos, scannedTargets);
        }
    }

    private void scanCombinationSensorPlayersInCell(BlockPos pos, Set<UUID> scannedTargets) {
        if (this.level == null || pos == null) return;

        AxisAlignedBB box = getCombinationSensorDetectionBox(pos);
        for (PlayerEntity player : this.level.getEntitiesOfClass(PlayerEntity.class, box)) {
            if (player == null || !player.isAlive() || player.isSpectator()) continue;
            UUID playerId = player.getUUID();
            if (!scannedTargets.add(playerId)) continue;
            onMoralitySensorPlayerInside(player);
        }
    }

    private AxisAlignedBB getCombinationSensorDetectionBox(BlockPos pos) {
        if (this.level == null) return new AxisAlignedBB(pos);
        BlockState state = this.level.getBlockState(pos);
        VoxelShape shape = null;
        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock) {
            shape = ((CombinationFizzlerEmitterBlock)state.getBlock()).getFieldShape(state);
        } else if (state.getBlock() instanceof CombinationFizzlerFieldBlock) {
            shape = ((CombinationFizzlerFieldBlock)state.getBlock()).getFieldShape(state);
        }
        if (shape == null || shape.isEmpty()) {
            return new AxisAlignedBB(pos).inflate(SENSOR_SCAN_NORMAL_INFLATE);
        }

        AxisAlignedBB field = shape.bounds().move(pos);
        double sizeX = field.getXsize();
        double sizeY = field.getYsize();
        double sizeZ = field.getZsize();
        double smallest = Math.min(sizeX, Math.min(sizeY, sizeZ));
        double epsilon = 1.0E-5D;
        double inflateX = sizeX <= smallest + epsilon
                ? SENSOR_SCAN_NORMAL_INFLATE : SENSOR_SCAN_INFLATE;
        double inflateY = sizeY <= smallest + epsilon
                ? SENSOR_SCAN_NORMAL_INFLATE : SENSOR_SCAN_INFLATE;
        double inflateZ = sizeZ <= smallest + epsilon
                ? SENSOR_SCAN_NORMAL_INFLATE : SENSOR_SCAN_INFLATE;
        return new AxisAlignedBB(
                field.minX - inflateX, field.minY - inflateY, field.minZ - inflateZ,
                field.maxX + inflateX, field.maxY + inflateY, field.maxZ + inflateZ);
    }

    private void pruneCombinationSensorCrossings(BlockState state, int distance, Direction facing, Direction upDirection) {
        Iterator<Map.Entry<UUID, SensorCrossingState>> iterator = sensorPlayerCrossings.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, SensorCrossingState> entry = iterator.next();
            SensorCrossingState crossing = entry.getValue();

            if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(this.level, entry.getKey())) {
                iterator.remove();
                continue;
            }

            boolean touchedThisTick = crossing.touchedThisTick;
            crossing.touchedThisTick = false;

            PlayerEntity player = findCombinationSensorPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                crossing.missingTicks++;
                if (crossing.missingTicks >= SENSOR_RESET_GRACE_TICKS) {
                    iterator.remove();
                }
                continue;
            }

            double signedDistance = getCombinationSensorSignedPlayerBeamDistance(
                    player, facing, upDirection);
            double fullExitDistance = getCombinationSensorPlayerFullExitDistance(
                    player, facing, upDirection);
            long gameTime = this.level.getGameTime();

            if (crossing.toggledThisPass) {
                tryRearmCompletedCombinationSensorCrossing(
                        crossing, signedDistance, fullExitDistance, gameTime);
                continue;
            }

            observeCombinationSensorDistance(crossing, signedDistance);

            if (!crossing.startSideTrusted) {
                crossing.missingTicks = 0;
                if (!touchedThisTick
                        && Math.abs(signedDistance) >= fullExitDistance) {
                    iterator.remove();
                }
                continue;
            }

            if (crossing.cancelledUntilClear) {
                crossing.missingTicks = 0;
                if (!touchedThisTick
                        && crossing.startSide * signedDistance >= fullExitDistance) {
                    iterator.remove();
                }
                continue;
            }

            // A partial pass that leaves above, below, or around the finite sensor rectangle is aborted.
            if (!touchedThisTick
                    && !isPlayerWithinCombinationSensorInPlaneSpan(
                    player, distance, facing, upDirection)) {
                iterator.remove();
                continue;
            }

            if (isCompletedCombinationSensorCrossing(
                    crossing, signedDistance, fullExitDistance)) {
                markCombinationSensorCrossingCompleted(crossing, gameTime);
                boolean nextPowered = !state.getValue(CombinationFizzlerEmitterBlock.POWERED);
                setMoralitySensorPowered(nextPowered, distance, facing, upDirection, true);
                sensorPlayerEntryArmed = true;
                continue;
            }

            // A full return to the entrance side is an aborted pass, not a crossing.
            if (!touchedThisTick
                    && crossing.startSide * signedDistance >= fullExitDistance) {
                iterator.remove();
                continue;
            }

            if (Math.abs(signedDistance) < fullExitDistance || touchedThisTick) {
                crossing.missingTicks = 0;
                continue;
            }

            crossing.missingTicks++;
            if (crossing.missingTicks >= SENSOR_RESET_GRACE_TICKS) {
                iterator.remove();
            }
        }
    }

    private PlayerEntity findCombinationSensorPlayer(UUID playerId) {
        if (this.level == null || playerId == null) return null;
        for (PlayerEntity player : this.level.players()) {
            if (playerId.equals(player.getUUID())) {
                return player;
            }
        }
        return null;
    }

    private boolean hasCombinationSensorPlayerFullyExitedOppositeSide(UUID targetId, SensorCrossingState crossing, Direction facing, Direction upDirection) {
        if (this.level == null) return false;

        for (PlayerEntity player : this.level.players()) {
            if (!player.getUUID().equals(targetId)) continue;
            double signedDistance = getCombinationSensorSignedPlayerBeamDistance(player, facing, upDirection);
            int side = signedDistance > CROSSING_SIDE_EPSILON ? 1 : (signedDistance < -CROSSING_SIDE_EPSILON ? -1 : 0);
            return crossing.reachedOppositeSide
                    && side != 0
                    && crossing.startSide != 0
                    && side != crossing.startSide
                    && Math.abs(signedDistance) >= getCombinationSensorPlayerFullExitDistance(
                            player, facing, upDirection);
        }

        return false;
    }

    private int getCombinationSensorPlayerBeamSide(PlayerEntity player, Direction facing, Direction upDirection) {
        double signedDistance = getCombinationSensorSignedPlayerBeamDistance(player, facing, upDirection);
        if (signedDistance > CROSSING_SIDE_EPSILON) return 1;
        if (signedDistance < -CROSSING_SIDE_EPSILON) return -1;
        return 0;
    }

    private double getCombinationSensorSignedPlayerBeamDistance(PlayerEntity player, Direction facing, Direction upDirection) {
        return getCombinationSensorSignedPlayerBeamDistance(player.getBoundingBox().getCenter(), facing, upDirection);
    }

    /** Clears only this player's unfinished crossing without resetting retreat handling. */
    public void clearPlayerCrossing(UUID playerId) {
        if (playerId != null) {
            sensorPlayerCrossings.remove(playerId);
        }
    }

    public boolean isMoralitySensorPowered() {
        return sensorStoredPowered;
    }

    private void setMoralitySensorPowered(boolean powered, int distance, Direction facing, Direction upDirection, boolean playSound) {
        if (this.level == null || distance <= 0) {
            return;
        }

        this.sensorStoredPowered = powered;

        writeMoralityPowered(this.getBlockPos(), powered);
        writeMoralityPowered(this.getBlockPos().relative(upDirection), powered);

        BlockPos otherEmitter = this.getBlockPos().relative(facing, distance);
        writeMoralityPowered(otherEmitter, powered);
        writeMoralityPowered(otherEmitter.relative(upDirection), powered);

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            writeMoralityPowered(lowerPos, powered);
            writeMoralityPowered(upperPos, powered);
        }

        notifyCombinationSensorOutputs(facing, distance, upDirection);
        if (playSound) {
            playCombinationMoralitySensorStateSound(powered, distance, facing);
        }
        setChanged();
    }

    private void writeMoralityPowered(BlockPos pos, boolean powered) {
        if (pos == null || this.level == null) {
            return;
        }

        BlockState state = this.level.getBlockState(pos);
        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock
                && state.hasProperty(CombinationFizzlerEmitterBlock.POWERED)
                && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.MORALITY_SENSOR) {
            BlockState updated = state.setValue(CombinationFizzlerEmitterBlock.POWERED, powered);
            if (!state.equals(updated)) {
                this.level.setBlock(pos, updated, 18);
            }
            return;
        }

        if (state.getBlock() instanceof CombinationFizzlerFieldBlock
                && state.hasProperty(CombinationFizzlerFieldBlock.POWERED)
                && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.MORALITY_SENSOR) {
            BlockState updated = state.setValue(CombinationFizzlerFieldBlock.POWERED, powered);
            if (!state.equals(updated)) {
                this.level.setBlock(pos, updated, 18);
            }
        }
    }

    private void playCombinationMoralitySensorStateSound(boolean powered, int distance, Direction facing) {
        if (this.level == null || distance <= 0) return;

        long now = this.level.getGameTime();
        if (now - lastSensorSoundGameTime < 8L) {
            return;
        }
        lastSensorSoundGameTime = now;

        float pitch = powered ? 1.0F : 0.8F;
        this.level.playSound(null, this.getBlockPos().relative(facing, distance / 2),
                net.glacier.init.SoundInit.MORALITY_SENSOR_BELL.get(), SoundCategory.BLOCKS, 1.0F, pitch);
    }

    private void notifyCombinationSensorOutputs(Direction facing, int distance, Direction upDirection) {
        if (this.level == null || distance <= 0) {
            return;
        }

        notifyCombinationPart(this.getBlockPos());
        notifyCombinationPart(this.getBlockPos().relative(upDirection));

        BlockPos otherEmitter = this.getBlockPos().relative(facing, distance);
        notifyCombinationPart(otherEmitter);
        notifyCombinationPart(otherEmitter.relative(upDirection));

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = this.getBlockPos().relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            notifyCombinationPart(lowerPos);
            notifyCombinationPart(upperPos);
        }
    }

    private void notifyCombinationSensorSpanNeighbors(Direction facing, int distance, Direction upDirection) {
        if (this.level == null || distance <= 0) {
            return;
        }

        BlockPos start = this.getBlockPos();
        BlockPos otherEmitter = start.relative(facing, distance);
        Block sourceEmitter = BlockInit.COMBINATION_FIZZLER_EMITTER.get();
        Block sourceField = BlockInit.COMBINATION_FIZZLER_FIELD.get();

        notifyCombinationSpanPosition(start, sourceEmitter);
        notifyCombinationSpanPosition(start.relative(upDirection), sourceEmitter);
        notifyCombinationSpanPosition(otherEmitter, sourceEmitter);
        notifyCombinationSpanPosition(otherEmitter.relative(upDirection), sourceEmitter);

        for (int i = 1; i < distance; i++) {
            BlockPos lowerPos = start.relative(facing, i);
            BlockPos upperPos = lowerPos.relative(upDirection);
            notifyCombinationSpanPosition(lowerPos, sourceField);
            notifyCombinationSpanPosition(upperPos, sourceField);
        }
    }

    private void notifyCombinationSpanPosition(BlockPos pos, Block sourceBlock) {
        if (this.level == null || pos == null || sourceBlock == null) {
            return;
        }

        this.level.updateNeighborsAt(pos, sourceBlock);
        for (Direction direction : Direction.values()) {
            this.level.updateNeighborsAt(pos.relative(direction), sourceBlock);
        }
    }

    private void notifyCombinationPart(BlockPos pos) {
        if (pos == null || this.level == null) {
            return;
        }

        BlockState state = this.level.getBlockState(pos);
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)
                && !(state.getBlock() instanceof CombinationFizzlerFieldBlock)) {
            return;
        }

        if (state.getBlock() instanceof DoubleBlock) {
            ((DoubleBlock) state.getBlock()).updateAllNeighbors(this.level, pos, state);
        }
        this.level.updateNeighborsAt(pos, state.getBlock());

        for (Direction direction : Direction.values()) {
            this.level.updateNeighborsAt(pos.relative(direction), state.getBlock());
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("PrimaryMode", primaryMode.getId());
        tag.putString("SecondaryMode", secondaryMode.getId());
        tag.putBoolean("ModeSwitchActive", modeSwitchActive);
        tag.putBoolean("ControlPowerActive", controlPowerActive);
        tag.putBoolean("SensorStoredPowered", sensorStoredPowered);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        primaryMode = CombinationFizzlerMode.byId(tag.getString("PrimaryMode"));
        secondaryMode = CombinationFizzlerMode.byId(tag.getString("SecondaryMode"));
        modeSwitchActive = tag.contains("ModeSwitchActive") ? tag.getBoolean("ModeSwitchActive") : tag.getBoolean("SecondaryInputActive");
        controlPowerActive = !tag.contains("ControlPowerActive") || tag.getBoolean("ControlPowerActive");
        sensorStoredPowered = tag.contains("SensorStoredPowered") && tag.getBoolean("SensorStoredPowered");
        lastActiveMode = getActiveMode();
        resetCombinationSensorTracking();
    }

    private static final class ControlState {
        final boolean modeSwitchActive;
        final boolean powerActive;
        final boolean hasModeInput;
        final boolean hasPowerInput;

        ControlState(boolean modeSwitchActive, boolean powerActive) {
            this(modeSwitchActive, powerActive, false, false);
        }

        ControlState(boolean modeSwitchActive, boolean powerActive, boolean hasModeInput, boolean hasPowerInput) {
            this.modeSwitchActive = modeSwitchActive;
            this.powerActive = powerActive;
            this.hasModeInput = hasModeInput;
            this.hasPowerInput = hasPowerInput;
        }

        boolean hasAnyDualInput() {
            return hasModeInput || hasPowerInput;
        }
    }
}
