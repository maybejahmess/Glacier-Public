package net.portalmod.common.sorted.mss;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.glacier.init.BlockInit;
import net.glacier.event.FastFieldEntityTickHandler;
import net.glacier.event.FastFieldPlayerTickHandler;
import net.glacier.init.TileEntityTypeInit;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.common.sorted.antline.indicator.TestElementActivator;
import net.portalmod.common.sorted.secondaryinputindicator.SecondaryInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.DualInputIndicatorBlock;
import net.glacier.init.SoundInit;
import net.glacier.util.LocalIndicatorHelper;
import net.glacier.util.LinkageIndicatorHelper;
import net.glacier.util.IcePickConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Stable controller for the Morality Sensitivity Sensor. */
public class MoralitySensorEmitterTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    public static final int MAX_DISTANCE = 16;
    private static final int LINKED_SENSOR_SYNC_DEPTH = 15;
    private static final int RESET_GRACE_TICKS = 6;
    /** Backup scan tolerance for players standing inside the sensor field. */
    private static final double PLAYER_SCAN_INFLATE = 0.35D;
    private static final double PLAYER_SCAN_NORMAL_INFLATE = 0.02D;

    private boolean enabled = true;
    /** Default powered/color state used when the sensor receives an external reset input. */
    private boolean defaultPowered = false;
    private DetectionMode detectionMode = DetectionMode.PLAYERS;
    private boolean sawPlayerThisTick = false;
    private int ticksWithoutPlayer = RESET_GRACE_TICKS;
    private boolean playerEntryArmed = true;
    private int lastKnownDistance = 0;
    private boolean updating = false;
    private long lastSoundGameTime = -1000L;

    private static final double CROSSING_SIDE_EPSILON = 0.08D;
    /** Exact previous-tick samples may establish the entrance side even inside the center dead zone. */
    private static final double TRUSTED_PREVIOUS_SIDE_EPSILON = 1.0E-6D;
    /** The visible sensor sheet is two pixels thick: 7/16 through 9/16. */
    private static final double SENSOR_PLANE_HALF_THICKNESS = 1.0D / 16.0D;
    /** Small separation required after the rotated player hitbox clears the sheet. */
    private static final double FULL_EXIT_MARGIN = 0.01D;
    private final Map<UUID, CrossingState> playerCrossings = new HashMap<>();
    /** Independent crossing state for non-player ENTITIES mode targets. */
    private final Map<UUID, CrossingState> entityCrossings = new HashMap<>();
    private boolean indicatorModeStateKnown = false;
    private boolean lastIndicatorModeState = false;
    /** Indicator color selected while the sensor is disabled; apply when it reopens. */
    private boolean pendingIndicatorModeApply = false;

    private static class CrossingState {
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

        CrossingState(int side) {
            this(side, side != 0);
        }

        CrossingState(int side, boolean trustedStart) {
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

    public enum DetectionMode {
        PLAYERS,
        ENTITIES;

        public DetectionMode next() {
            return this == PLAYERS ? ENTITIES : PLAYERS;
        }

        public String getDisplayName() {
            return this == PLAYERS ? "PLAYERS" : "ENTITIES";
        }
    }

    public MoralitySensorEmitterTileEntity() {
        super(getMSSType());
    }

    private static TileEntityType<?> getMSSType() {
        return TileEntityTypeInit.MORALITY_SENSOR_EMITTER.get();
    }

    public static MoralitySensorEmitterTileEntity create() {
        return new MoralitySensorEmitterTileEntity();
    }

    private IndicatorInfo getActivatorInfo(BlockState state, Direction facing, Direction upDir, int distance) {
        return LocalIndicatorHelper.checkLocalEmitterPair(level, worldPosition, state, facing, distance, this);
    }

    private void resetPlayerTracking() {
        sawPlayerThisTick = false;
        ticksWithoutPlayer = RESET_GRACE_TICKS;
        playerEntryArmed = true;
        playerCrossings.clear();
        entityCrossings.clear();
    }

    @Override
    public void tick() {
        if (level == null || level.isClientSide || updating) return;

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) {
            FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, false);
            return;
        }

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);

        if (distance == 0) {
            FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, false);
            int previousDistance = lastKnownDistance;
            lastKnownDistance = 0;
            if (previousDistance > 0 && (state.getValue(MoralitySensorEmitterBlock.ACTIVE) || state.getValue(MoralitySensorEmitterBlock.POWERED))) {
                // Losing the completed beam is a local structural failure, not an intentional network power command.
                closePreservingPoweredMode(state, previousDistance, facing, upDir, false);
            }
            sawPlayerThisTick = false;
            ticksWithoutPlayer = RESET_GRACE_TICKS;
            playerEntryArmed = true;
            playerCrossings.clear();
            entityCrossings.clear();
            return;
        }

        lastKnownDistance = distance;

        DualIndicatorControl dualControl = readDualIndicatorControl(state, level, worldPosition, facing, upDir, distance);

        // First test for the dual/secondary indicator: bottom/left antline connection controls sensor ON/OFF top/right antline connection.
        /* Once a Dual / Secondary Input Indicator is connected to this sensor, do NOT also treat it as a normal PortalMod indicator. */
        Boolean linkageOutput = LinkageIndicatorHelper.getDirectDesiredActive(level, this);
        boolean effectiveEnabled;
        if (linkageOutput != null) {
            effectiveEnabled = linkageOutput;
        } else if (dualControl.hasPowerControl) {
            effectiveEnabled = dualControl.powerActive;
        } else if (dualControl.hasAnyDualInput()) {
            // A mode-only dual indicator should switch red/green without shutting the sensor off.
            effectiveEnabled = enabled;
        } else {
            IndicatorInfo activatorInfo = getActivatorInfo(state, facing, upDir, distance);
            effectiveEnabled = activatorInfo.hasIndicators ? activatorInfo.allIndicatorsActivated : enabled;
        }

        if (dualControl.hasModeSwitch) {
            boolean wantedPowered = dualControl.modeActive;
            if (!indicatorModeStateKnown || lastIndicatorModeState != wantedPowered) {
                indicatorModeStateKnown = true;
                lastIndicatorModeState = wantedPowered;

                // A Secondary/Dual Input Indicator is a deliberate manual color selection, just like shift+wrench.
                setConfiguredDefaultPowered(wantedPowered, true);
                pendingIndicatorModeApply = true;
            }
        } else {
            indicatorModeStateKnown = false;
            pendingIndicatorModeApply = false;
        }

        if (!effectiveEnabled) {
            FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, false);
            closePreservingPoweredMode(state, distance, facing, upDir);
            resetPlayerTracking();
            return;
        }

        if (dualControl.hasModeSwitch && pendingIndicatorModeApply) {
            forceOpenAndPowered(true, lastIndicatorModeState, distance, facing, upDir);
            state = getBlockState();
            pendingIndicatorModeApply = false;
            resetPlayerTracking();
        }

        // Redstone is now input-only for Morality Sensors.
        boolean resetByExternalInput = isResetByExternalInput(state, level, worldPosition, facing, upDir, distance);
        if (resetByExternalInput) {
            // External redstone input resets the sensor to its wrench/indicator-selected default mode.
            forceOpenAndPowered(true, defaultPowered, distance, facing, upDir);
            FastFieldEntityTickHandler.updateEntitySensorPresence(
                    level, worldPosition, detectionMode == DetectionMode.ENTITIES);
            playerEntryArmed = true;
            sawPlayerThisTick = false;
            ticksWithoutPlayer = RESET_GRACE_TICKS;
            playerCrossings.clear();
            entityCrossings.clear();
            return;
        }

        // Valid and enabled: field should exist and be green/red according to POWERED.
        if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
            forceOpenAndPowered(true, state.getValue(MoralitySensorEmitterBlock.POWERED), distance, facing, upDir);
            state = getBlockState();
        }

        if (detectionMode == DetectionMode.ENTITIES) {
            FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, true);
            handleEntityModeTrigger(state, distance, facing, upDir);
            return;
        }

        FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, false);

        // Backup final-volume detection only: entityInside(...) can miss a target that stops or jitters inside a field cell.
        scanTargetsInsideFieldVolume(distance, facing, upDir);

        if (sawPlayerThisTick) {
            ticksWithoutPlayer = 0;
        } else if (ticksWithoutPlayer < RESET_GRACE_TICKS) {
            ticksWithoutPlayer++;
        }

        // Rearm only after the field has been empty for a short grace period.
        if (ticksWithoutPlayer >= RESET_GRACE_TICKS) {
            playerEntryArmed = true;
        }

        sawPlayerThisTick = false;
        pruneCrossingStates(state, distance, facing, upDir);
    }

    private void handleEntityModeTrigger(BlockState state, int distance, Direction facing, Direction upDir) {
        /* ENTITIES mode now uses the same per-target crossing model as PLAYERS: exact entrance side, opposite-side progress, complete AABB exit. */
        scanTargetsInsideFieldVolume(distance, facing, upDir);
        pruneEntityCrossingStates(state, distance, facing, upDir);

        // Player-mode state is separate from entity-mode state.
        sawPlayerThisTick = false;
        ticksWithoutPlayer = RESET_GRACE_TICKS;
        playerEntryArmed = true;
        playerCrossings.clear();
    }

    private void scanTargetsInsideFieldVolume(int distance, Direction facing, Direction upDir) {
        if (level == null || level.isClientSide || distance <= 0) return;

        AxisAlignedBB box = getWholeSensorDetectionBox(distance, facing, upDir);
        if (box == null) return;

        /*
         * v321 queried the entity spatial index once for every field cell (up to 34 queries for a
         * 16-block sensor) every server tick.  The sensor sheet is one contiguous axis-aligned
         * rectangle, so the four endpoint slices define the exact same continuous detection span.
         * Query that span once and feed each target to the existing crossing state machine.
         */
        if (detectionMode == DetectionMode.PLAYERS) {
            for (PlayerEntity player : level.getEntitiesOfClass(
                    PlayerEntity.class, box,
                    player -> player != null && player.isAlive() && !player.isSpectator())) {
                onPlayerInside(player);
            }
            return;
        }

        for (Entity entity : level.getEntities(
                (Entity)null, box, this::isValidEntityModeTarget)) {
            onEntityInside(entity);
        }
    }

    private AxisAlignedBB getWholeSensorDetectionBox(int distance,
                                                      Direction facing,
                                                      Direction upDir) {
        if (level == null || distance <= 0) return null;

        AxisAlignedBB combined = null;
        combined = includeEmitterAndPairSlices(combined, worldPosition);
        combined = includeEmitterAndPairSlices(
                combined, worldPosition.relative(facing, distance));
        return combined;
    }

    /** Keep the one-query bounds identical to the old endpoint scan for every rotated half. */
    private AxisAlignedBB includeEmitterAndPairSlices(AxisAlignedBB combined, BlockPos emitterPos) {
        BlockState emitterState = level.getBlockState(emitterPos);
        if (!(emitterState.getBlock() instanceof MoralitySensorEmitterBlock)) return combined;

        MoralitySensorEmitterBlock emitter = (MoralitySensorEmitterBlock)emitterState.getBlock();
        Direction pairUp = emitter.getUpperDirection(emitterState);
        BlockPos pair = emitterState.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? emitterPos.relative(pairUp)
                : emitterPos.relative(pairUp.getOpposite());

        combined = includeSensorSlice(combined, emitterPos);
        return includeSensorSlice(combined, pair);
    }

    private AxisAlignedBB includeSensorSlice(AxisAlignedBB combined, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)
                && !(state.getBlock() instanceof MoralitySensorFieldBlock)) {
            return combined;
        }
        AxisAlignedBB slice = sensorDetectionBox(state, pos);
        return combined == null ? slice : combined.minmax(slice);
    }

    private AxisAlignedBB sensorDetectionBox(BlockState state, BlockPos pos) {
        VoxelShape shape = null;
        if (state.getBlock() instanceof MoralitySensorEmitterBlock) {
            shape = ((MoralitySensorEmitterBlock)state.getBlock()).getFieldShape(state);
        } else if (state.getBlock() instanceof MoralitySensorFieldBlock) {
            shape = ((MoralitySensorFieldBlock)state.getBlock()).getFieldShape(state);
        }
        if (shape == null || shape.isEmpty()) {
            return new AxisAlignedBB(pos).inflate(PLAYER_SCAN_NORMAL_INFLATE);
        }

        AxisAlignedBB field = shape.bounds().move(pos);
        double sizeX = field.getXsize();
        double sizeY = field.getYsize();
        double sizeZ = field.getZsize();
        double smallest = Math.min(sizeX, Math.min(sizeY, sizeZ));
        double epsilon = 1.0E-5D;
        double inflateX = sizeX <= smallest + epsilon
                ? PLAYER_SCAN_NORMAL_INFLATE : PLAYER_SCAN_INFLATE;
        double inflateY = sizeY <= smallest + epsilon
                ? PLAYER_SCAN_NORMAL_INFLATE : PLAYER_SCAN_INFLATE;
        double inflateZ = sizeZ <= smallest + epsilon
                ? PLAYER_SCAN_NORMAL_INFLATE : PLAYER_SCAN_INFLATE;
        return new AxisAlignedBB(
                field.minX - inflateX, field.minY - inflateY, field.minZ - inflateZ,
                field.maxX + inflateX, field.maxY + inflateY, field.maxZ + inflateZ);
    }

    private boolean isValidEntityModeTarget(Entity entity) {
        if (entity == null) return false;
        if (!entity.isAlive() || entity.isSpectator()) return false;
        if (entity instanceof PlayerEntity) return false;
        if (IcePickConfig.ignoresSensors(entity)) return false;
        return true;
    }

    private void pruneEntityCrossingStates(BlockState state,
                                           int distance,
                                           Direction facing,
                                           Direction upDir) {
        Iterator<Map.Entry<UUID, CrossingState>> iterator = entityCrossings.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, CrossingState> entry = iterator.next();
            CrossingState crossing = entry.getValue();

            if (FastFieldEntityTickHandler.isPortalSensorGuardActive(level, entry.getKey())) {
                iterator.remove();
                continue;
            }

            boolean touchedThisTick = crossing.touchedThisTick;
            crossing.touchedThisTick = false;

            Entity entity = findTrackedEntity(entry.getKey());
            if (entity == null || !isValidEntityModeTarget(entity)) {
                crossing.missingTicks++;
                if (crossing.missingTicks >= RESET_GRACE_TICKS) {
                    iterator.remove();
                }
                continue;
            }

            double signedDistance = getSignedEntityBeamDistance(entity, facing, upDir);
            double fullExitDistance = getEntityFullExitDistance(entity, facing, upDir);
            long gameTime = level.getGameTime();

            if (crossing.toggledThisPass) {
                tryRearmCompletedCrossing(crossing, signedDistance, fullExitDistance, gameTime);
                continue;
            }

            observeCrossingDistance(crossing, signedDistance);

            if (!crossing.startSideTrusted) {
                crossing.missingTicks = 0;
                if (!touchedThisTick && Math.abs(signedDistance) >= fullExitDistance) {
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

            // Just like player mode, leaving above/below or around an endpoint is an aborted contact, not a delayed crossing through an infinite plane.
            if (!touchedThisTick
                    && !isEntityWithinSensorInPlaneSpan(entity, distance, facing, upDir)) {
                iterator.remove();
                continue;
            }

            if (isCompletedCrossing(crossing, signedDistance, fullExitDistance)) {
                markCrossingCompleted(crossing, gameTime);
                boolean nextPowered = !state.getValue(MoralitySensorEmitterBlock.POWERED);
                setPowered(nextPowered, distance, facing, upDir, true);
                markLinkedStackEntityCrossingCompleted(
                        entry.getKey(), crossing.startSide, gameTime);
                continue;
            }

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
            if (crossing.missingTicks >= RESET_GRACE_TICKS) {
                iterator.remove();
            }
        }
    }

    private Entity findTrackedEntity(UUID entityId) {
        if (!(level instanceof ServerWorld) || entityId == null) return null;
        Entity entity = ((ServerWorld) level).getEntity(entityId);
        return isValidEntityModeTarget(entity) ? entity : null;
    }

    private void pruneCrossingStates(BlockState state, int distance, Direction facing, Direction upDir) {
        Iterator<Map.Entry<UUID, CrossingState>> iterator = playerCrossings.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, CrossingState> entry = iterator.next();
            CrossingState crossing = entry.getValue();
            if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(level, entry.getKey())) {
                iterator.remove();
                continue;
            }

            boolean touchedThisTick = crossing.touchedThisTick;
            crossing.touchedThisTick = false;


            PlayerEntity player = findTrackedPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                crossing.missingTicks++;
                if (crossing.missingTicks >= RESET_GRACE_TICKS) {
                    iterator.remove();
                }
                continue;
            }

            double signedDistance = getSignedPlayerBeamDistance(player, facing, upDir);
            double fullExitDistance = getPlayerFullExitDistance(player, facing, upDir);
            long gameTime = level.getGameTime();

            /* Keep a completed pass as the debounce until at least the next server tick. */
            if (crossing.toggledThisPass) {
                tryRearmCompletedCrossing(
                        crossing, signedDistance, fullExitDistance, gameTime);
                continue;
            }

            observeCrossingDistance(crossing, signedDistance);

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

            /* A valid pass must leave through one of the two faces of the sensor sheet. */
            if (!touchedThisTick
                    && !isPlayerWithinSensorInPlaneSpan(
                    player, distance, facing, upDir)) {
                iterator.remove();
                continue;
            }

            if (isCompletedCrossing(crossing, signedDistance, fullExitDistance)) {
                markCrossingCompleted(crossing, gameTime);
                boolean nextPowered = !state.getValue(MoralitySensorEmitterBlock.POWERED);
                setPowered(nextPowered, distance, facing, upDir, true);
                markLinkedStackPlayerCrossingCompleted(
                        entry.getKey(), crossing.startSide, gameTime);
                playerEntryArmed = true;
                continue;
            }

            // Returning fully to the original side is an aborted pass.
            if (!touchedThisTick
                    && crossing.startSide * signedDistance >= fullExitDistance) {
                iterator.remove();
                continue;
            }

            // Preserve a partial pass while the player's rotated hitbox still occupies the beam-clearance corridor.
            if (Math.abs(signedDistance) < fullExitDistance || touchedThisTick) {
                crossing.missingTicks = 0;
                continue;
            }

            crossing.missingTicks++;
            if (crossing.missingTicks >= RESET_GRACE_TICKS) {
                iterator.remove();
            }
        }
    }

    private PlayerEntity findTrackedPlayer(UUID playerId) {
        if (level == null || playerId == null) return null;
        for (PlayerEntity player : level.players()) {
            if (playerId.equals(player.getUUID())) {
                return player;
            }
        }
        return null;
    }

    /** Called by field blocks when a player is actually intersecting the field plane. */
    public void onPlayerInside(PlayerEntity player) {
        if (level == null || level.isClientSide || updating) return;

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        sawPlayerThisTick = true;
        ticksWithoutPlayer = 0;

        if (!enabled) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance == 0) return;

        if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
            forceOpenAndPowered(true, false, distance, facing, upDir);
            state = getBlockState();
        }

        // Anti-cheese crossing logic: A pass needs a known entrance side and a continuous later observation on the opposite side.
        UUID playerId = player.getUUID();
        FastFieldPlayerTickHandler.rememberSensorController(player, this);
        if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(player)) {
            playerCrossings.remove(playerId);
            return;
        }

        double currentSigned = getSignedPlayerBeamDistance(player, facing, upDir);
        int currentSide = classifyBeamSide(currentSigned);
        Vector3d previousCenter = FastFieldPlayerTickHandler
                .getContinuousPreviousCenter(player);
        double previousSigned = previousCenter == null
                ? Double.NaN
                : getSignedPlayerBeamDistance(previousCenter, facing, upDir);
        int previousSide = classifyTrustedPreviousBeamSide(previousSigned);

        CrossingState crossing = playerCrossings.get(playerId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            if (firstKnownSide == 0) {
                crossing = new CrossingState(0, false);
            } else {
                /* Normal entityInside contact begins while the player's AABB is entering the thin sheet, before their center reaches the plane. */
                crossing = new CrossingState(firstKnownSide, true);
            }
            crossing.createdGameTime = level.getGameTime();
            playerCrossings.put(playerId, crossing);
        }

        long gameTime = level.getGameTime();
        double fullExitDistance = getPlayerFullExitDistance(player, facing, upDir);
        if (crossing.toggledThisPass) {
            double rearmDistance = Double.isNaN(previousSigned) ? currentSigned : previousSigned;
            if (!tryRearmCompletedCrossing(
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
                trustCrossingStart(crossing, previousSide, previousSigned);
                observeCrossingDistance(crossing, previousSigned);
                observeCrossingDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            } else if (crossing.startSideTrusted) {
                // entityInside can run before PlayerTick.END has published the exact previous->current segment.
                observeCrossingDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            }
        }
    }

    /** Continuous player-path fallback used by the server player-tick scanner. */
    public void onPlayerSweptThrough(PlayerEntity player, Vector3d previousCenterPosition) {
        if (player == null || previousCenterPosition == null || level == null || level.isClientSide || updating) return;
        if (!player.isAlive() || player.isSpectator() || detectionMode != DetectionMode.PLAYERS || !enabled) return;

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) return;

        if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
            forceOpenAndPowered(true, state.getValue(MoralitySensorEmitterBlock.POWERED), distance, facing, upDir);
            state = getBlockState();
        }

        FastFieldPlayerTickHandler.rememberSensorController(player, this);
        UUID playerId = player.getUUID();
        if (FastFieldPlayerTickHandler.isPortalSensorGuardActive(player)) {
            playerCrossings.remove(playerId);
            return;
        }

        double previousSigned = getSignedPlayerBeamDistance(previousCenterPosition, facing, upDir);
        double currentSigned = getSignedPlayerBeamDistance(player, facing, upDir);
        int previousSide = classifyTrustedPreviousBeamSide(previousSigned);
        int currentSide = classifyBeamSide(currentSigned);

        sawPlayerThisTick = true;
        ticksWithoutPlayer = 0;

        CrossingState crossing = playerCrossings.get(playerId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            if (firstKnownSide == 0) {
                crossing = new CrossingState(0, false);
            } else {
                crossing = new CrossingState(firstKnownSide, true);
            }
            crossing.createdGameTime = level.getGameTime();
            playerCrossings.put(playerId, crossing);
        }

        long gameTime = level.getGameTime();
        double fullExitDistance = getPlayerFullExitDistance(player, facing, upDir);
        if (crossing.toggledThisPass
                && !tryRearmCompletedCrossing(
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
                    correctCrossingStartFromExactSegment(
                            crossing, previousSide, previousSigned);
                } else {
                    trustCrossingStart(crossing, previousSide, previousSigned);
                }
                observeCrossingDistance(crossing, previousSigned);
            }
            observeCrossingDistance(crossing, currentSigned);
            crossing.lastSweptGameTime = gameTime;
            crossing.lastMovementGameTime = gameTime;
        }

        // Complete high-speed passes immediately from the exact trusted entrance side.
        if (isCompletedCrossing(
                crossing,
                currentSigned,
                fullExitDistance)) {
            markCrossingCompleted(crossing, gameTime);
            boolean nextPowered = !state.getValue(MoralitySensorEmitterBlock.POWERED);
            setPowered(nextPowered, distance, facing, upDir, true);
            markLinkedStackPlayerCrossingCompleted(
                    playerId, crossing.startSide, gameTime);
            playerEntryArmed = true;
        }
    }

    private static int classifyBeamSide(double signedDistance) {
        if (signedDistance > CROSSING_SIDE_EPSILON) return 1;
        if (signedDistance < -CROSSING_SIDE_EPSILON) return -1;
        return 0;
    }

    /** The normal +/-0.08 dead zone prevents ambiguous center contact from becoming both sides of a crossing. */
    private static int classifyTrustedPreviousBeamSide(double signedDistance) {
        if (Double.isNaN(signedDistance)) return 0;
        if (signedDistance > TRUSTED_PREVIOUS_SIDE_EPSILON) return 1;
        if (signedDistance < -TRUSTED_PREVIOUS_SIDE_EPSILON) return -1;
        return 0;
    }

    private static void trustCrossingStart(CrossingState crossing,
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

    private static void correctCrossingStartFromExactSegment(
            CrossingState crossing, int side, double signedDistance) {
        if (crossing == null || crossing.toggledThisPass || side == 0) return;
        crossing.startSide = side;
        crossing.lastSide = side;
        crossing.startSideTrusted = true;
        crossing.cancelledUntilClear = false;
        crossing.reachedOppositeSide = false;
        crossing.maxOppositeProgress = -side * signedDistance;
    }

    private static void markCrossingCompleted(CrossingState crossing, long gameTime) {
        if (crossing == null) return;
        crossing.toggledThisPass = true;
        crossing.completedGameTime = gameTime;
        crossing.lastMovementGameTime = gameTime;
    }

    /** One physical pass through an linked stack is one sensor event. */
    private void markLinkedStackPlayerCrossingCompleted(UUID playerId,
                                                         int startSide,
                                                         long gameTime) {
        if (level == null || playerId == null || startSide == 0) return;

        Set<MoralitySensorEmitterTileEntity> linkedControllers = new HashSet<>();

        // A directly controlled sensor is isolated and does not synchronize its state with the surrounding physical stack.
        if (LinkageIndicatorHelper.getDirectDesiredActive(level, this) != null) {
            linkedControllers.add(this);
        } else {
            collectAlignedStackedSensorControllers(
                    linkedControllers,
                    new HashSet<>(),
                    this,
                    LINKED_SENSOR_SYNC_DEPTH);
        }

        for (MoralitySensorEmitterTileEntity controller : linkedControllers) {
            if (controller == null) continue;
            if (controller != this
                    && LinkageIndicatorHelper.getDirectDesiredActive(level, controller) != null) {
                continue;
            }
            controller.markPlayerCrossingCompletedLocally(
                    playerId, startSide, gameTime);
        }
    }

    private void markPlayerCrossingCompletedLocally(UUID playerId,
                                                     int startSide,
                                                     long gameTime) {
        CrossingState linkedCrossing = playerCrossings.get(playerId);
        if (linkedCrossing == null) {
            linkedCrossing = new CrossingState(startSide, true);
            linkedCrossing.createdGameTime = gameTime;
            playerCrossings.put(playerId, linkedCrossing);
        }

        linkedCrossing.startSide = startSide;
        linkedCrossing.lastSide = -startSide;
        linkedCrossing.startSideTrusted = true;
        linkedCrossing.cancelledUntilClear = false;
        linkedCrossing.toggledThisPass = true;
        linkedCrossing.touchedThisTick = true;
        linkedCrossing.reachedOppositeSide = true;
        linkedCrossing.missingTicks = 0;
        linkedCrossing.maxOppositeProgress = Double.POSITIVE_INFINITY;
        linkedCrossing.lastMovementGameTime = gameTime;
        linkedCrossing.lastSweptGameTime = gameTime;
        linkedCrossing.completedGameTime = gameTime;
    }

    /** Entity-mode equivalent of the linked-stack one-pass debounce. */
    private void markLinkedStackEntityCrossingCompleted(UUID entityId,
                                                         int startSide,
                                                         long gameTime) {
        if (level == null || entityId == null || startSide == 0) return;

        Set<MoralitySensorEmitterTileEntity> linkedControllers = new HashSet<>();
        if (LinkageIndicatorHelper.getDirectDesiredActive(level, this) != null) {
            linkedControllers.add(this);
        } else {
            collectAlignedStackedSensorControllers(
                    linkedControllers,
                    new HashSet<>(),
                    this,
                    LINKED_SENSOR_SYNC_DEPTH);
        }

        for (MoralitySensorEmitterTileEntity controller : linkedControllers) {
            if (controller == null) continue;
            if (controller != this
                    && LinkageIndicatorHelper.getDirectDesiredActive(level, controller) != null) {
                continue;
            }
            controller.markEntityCrossingCompletedLocally(
                    entityId, startSide, gameTime);
        }
    }

    private void markEntityCrossingCompletedLocally(UUID entityId,
                                                     int startSide,
                                                     long gameTime) {
        CrossingState linkedCrossing = entityCrossings.get(entityId);
        if (linkedCrossing == null) {
            linkedCrossing = new CrossingState(startSide, true);
            linkedCrossing.createdGameTime = gameTime;
            entityCrossings.put(entityId, linkedCrossing);
        }

        linkedCrossing.startSide = startSide;
        linkedCrossing.lastSide = -startSide;
        linkedCrossing.startSideTrusted = true;
        linkedCrossing.cancelledUntilClear = false;
        linkedCrossing.toggledThisPass = true;
        linkedCrossing.touchedThisTick = true;
        linkedCrossing.reachedOppositeSide = true;
        linkedCrossing.missingTicks = 0;
        linkedCrossing.maxOppositeProgress = Double.POSITIVE_INFINITY;
        linkedCrossing.lastMovementGameTime = gameTime;
        linkedCrossing.lastSweptGameTime = gameTime;
        linkedCrossing.completedGameTime = gameTime;
    }

    private static boolean tryRearmCompletedCrossing(CrossingState crossing,
                                                      double signedDistance,
                                                      double fullExitDistance,
                                                      long gameTime) {
        if (crossing == null || !crossing.toggledThisPass
                || gameTime <= crossing.completedGameTime
                || crossing.startSide == 0 || Double.isNaN(signedDistance)) {
            return false;
        }

        int exitSide = -crossing.startSide;
        int currentSide = classifyBeamSide(signedDistance);
        if (currentSide != exitSide
                || exitSide * signedDistance < fullExitDistance) {
            return false;
        }

        resetCrossingFromSide(crossing, exitSide, signedDistance, gameTime);
        return true;
    }

    private static void resetCrossingFromSide(CrossingState crossing,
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

    private static void observeCrossingDistance(CrossingState crossing,
                                                double signedDistance) {
        if (crossing == null || crossing.cancelledUntilClear
                || !crossing.startSideTrusted || Double.isNaN(signedDistance)) {
            return;
        }

        int side = classifyBeamSide(signedDistance);
        crossing.lastSide = side;
        double progress = -crossing.startSide * signedDistance;

        if (progress > crossing.maxOppositeProgress) {
            crossing.maxOppositeProgress = progress;
        }
        if (side != 0 && side != crossing.startSide) {
            crossing.reachedOppositeSide = true;
        }
    }

    private static boolean isCompletedCrossing(CrossingState crossing,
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

    /** Distance from the sensor center plane at which the player's current, gravity-rotated AABB is completely clear. */
    private double getPlayerFullExitDistance(PlayerEntity player,
                                             Direction facing,
                                             Direction upDir) {
        return getEntityFullExitDistance(player, facing, upDir);
    }

    /** Tests only the two finite axes inside the sensor sheet. */
    private boolean isPlayerWithinSensorInPlaneSpan(PlayerEntity player,
                                                    int distance,
                                                    Direction facing,
                                                    Direction upDir) {
        return isEntityWithinSensorInPlaneSpan(player, distance, facing, upDir);
    }

    private boolean isEntityWithinSensorInPlaneSpan(Entity entity,
                                                     int distance,
                                                     Direction facing,
                                                     Direction upDir) {
        if (entity == null || distance <= 0) return false;

        BlockPos oppositeEmitter = worldPosition.relative(facing, distance);
        AxisAlignedBB span = new AxisAlignedBB(worldPosition)
                .minmax(new AxisAlignedBB(worldPosition.relative(upDir)))
                .minmax(new AxisAlignedBB(oppositeEmitter))
                .minmax(new AxisAlignedBB(oppositeEmitter.relative(upDir)));
        AxisAlignedBB entityBox = entity.getBoundingBox();
        Vector3i normal = upDir.getNormal().cross(facing.getNormal());
        double tolerance = PLAYER_SCAN_INFLATE;

        if (normal.getX() != 0) {
            return rangesOverlap(entityBox.minY, entityBox.maxY,
                    span.minY - tolerance, span.maxY + tolerance)
                    && rangesOverlap(entityBox.minZ, entityBox.maxZ,
                    span.minZ - tolerance, span.maxZ + tolerance);
        }
        if (normal.getY() != 0) {
            return rangesOverlap(entityBox.minX, entityBox.maxX,
                    span.minX - tolerance, span.maxX + tolerance)
                    && rangesOverlap(entityBox.minZ, entityBox.maxZ,
                    span.minZ - tolerance, span.maxZ + tolerance);
        }
        return rangesOverlap(entityBox.minX, entityBox.maxX,
                span.minX - tolerance, span.maxX + tolerance)
                && rangesOverlap(entityBox.minY, entityBox.maxY,
                span.minY - tolerance, span.maxY + tolerance);
    }

    private static boolean rangesOverlap(double firstMin,
                                         double firstMax,
                                         double secondMin,
                                         double secondMax) {
        return firstMax >= secondMin && firstMin <= secondMax;
    }

    private double getEntityFullExitDistance(Entity entity,
                                             Direction facing,
                                             Direction upDir) {
        if (entity == null) {
            return SENSOR_PLANE_HALF_THICKNESS
                    + PLAYER_SCAN_NORMAL_INFLATE
                    + FULL_EXIT_MARGIN;
        }

        Vector3i normal = upDir.getNormal().cross(facing.getNormal());
        AxisAlignedBB box = entity.getBoundingBox();
        double halfExtent = Math.abs(normal.getX()) * box.getXsize() * 0.5D
                + Math.abs(normal.getY()) * box.getYsize() * 0.5D
                + Math.abs(normal.getZ()) * box.getZsize() * 0.5D;
        return halfExtent
                + SENSOR_PLANE_HALF_THICKNESS
                + PLAYER_SCAN_NORMAL_INFLATE
                + FULL_EXIT_MARGIN;
    }

    private double getSignedPlayerBeamDistance(Vector3d playerCenter, Direction facing, Direction upDir) {
        Vector3i normal = upDir.getNormal().cross(facing.getNormal());
        double dx = playerCenter.x - (worldPosition.getX() + 0.5D);
        double dy = playerCenter.y - (worldPosition.getY() + 0.5D);
        double dz = playerCenter.z - (worldPosition.getZ() + 0.5D);
        return dx * normal.getX() + dy * normal.getY() + dz * normal.getZ();
    }

    private int getPlayerBeamSide(PlayerEntity player, Direction facing, Direction upDir) {
        double signedDistance = getSignedPlayerBeamDistance(player, facing, upDir);
        if (signedDistance > CROSSING_SIDE_EPSILON) return 1;
        if (signedDistance < -CROSSING_SIDE_EPSILON) return -1;
        return 0;
    }

    private double getSignedPlayerBeamDistance(PlayerEntity player, Direction facing, Direction upDir) {
        return getSignedPlayerBeamDistance(player.getBoundingBox().getCenter(), facing, upDir);
    }

    /** Clears only this player's unfinished crossing without resetting retreat handling. */
    public void clearPlayerCrossing(UUID playerId) {
        if (playerId != null) {
            playerCrossings.remove(playerId);
        }
    }

    /** Clears only this non-player entity's unfinished crossing after a portal discontinuity. */
    public void clearEntityCrossing(UUID entityId) {
        if (entityId != null) {
            entityCrossings.remove(entityId);
        }
    }

    public boolean hasKnownCompletedSpan() {
        return lastKnownDistance > 0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Normal-contact path for standalone Morality Sensor ENTITIES mode. */
    public void onEntityInside(Entity entity) {
        if (level == null || level.isClientSide || updating) return;
        if (detectionMode != DetectionMode.ENTITIES || !isValidEntityModeTarget(entity)) return;

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;
        if (!enabled) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) return;

        if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
            forceOpenAndPowered(true, state.getValue(MoralitySensorEmitterBlock.POWERED),
                    distance, facing, upDir);
            state = getBlockState();
        }

        FastFieldEntityTickHandler.rememberSensorController(entity, this);
        UUID entityId = entity.getUUID();
        if (FastFieldEntityTickHandler.isPortalSensorGuardActive(entity)) {
            entityCrossings.remove(entityId);
            return;
        }

        double currentSigned = getSignedEntityBeamDistance(entity, facing, upDir);
        int currentSide = classifyBeamSide(currentSigned);
        Vector3d previousCenter = FastFieldEntityTickHandler
                .getContinuousPreviousCenter(entity);
        double previousSigned = previousCenter == null
                ? Double.NaN
                : getSignedPlayerBeamDistance(previousCenter, facing, upDir);
        int previousSide = classifyTrustedPreviousBeamSide(previousSigned);

        CrossingState crossing = entityCrossings.get(entityId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            crossing = firstKnownSide == 0
                    ? new CrossingState(0, false)
                    : new CrossingState(firstKnownSide, true);
            crossing.createdGameTime = level.getGameTime();
            entityCrossings.put(entityId, crossing);
        }

        long gameTime = level.getGameTime();
        double fullExitDistance = getEntityFullExitDistance(entity, facing, upDir);
        if (crossing.toggledThisPass) {
            double rearmDistance = Double.isNaN(previousSigned)
                    ? currentSigned : previousSigned;
            if (!tryRearmCompletedCrossing(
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
                trustCrossingStart(crossing, previousSide, previousSigned);
                observeCrossingDistance(crossing, previousSigned);
                observeCrossingDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            } else if (crossing.startSideTrusted) {
                observeCrossingDistance(crossing, currentSigned);
                crossing.lastMovementGameTime = gameTime;
            }
        }
    }

    /** Continuous non-player entity-path fallback. */
    public void onEntitySweptThrough(Entity entity, Vector3d previousCenterPosition) {
        if (entity == null || previousCenterPosition == null
                || level == null || level.isClientSide || updating) return;
        if (detectionMode != DetectionMode.ENTITIES
                || !enabled || !isValidEntityModeTarget(entity)) return;

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) return;

        if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
            forceOpenAndPowered(true, state.getValue(MoralitySensorEmitterBlock.POWERED),
                    distance, facing, upDir);
            state = getBlockState();
        }

        FastFieldEntityTickHandler.rememberSensorController(entity, this);
        UUID entityId = entity.getUUID();
        if (FastFieldEntityTickHandler.isPortalSensorGuardActive(entity)) {
            entityCrossings.remove(entityId);
            return;
        }

        double previousSigned = getSignedPlayerBeamDistance(
                previousCenterPosition, facing, upDir);
        double currentSigned = getSignedEntityBeamDistance(entity, facing, upDir);
        int previousSide = classifyTrustedPreviousBeamSide(previousSigned);
        int currentSide = classifyBeamSide(currentSigned);

        CrossingState crossing = entityCrossings.get(entityId);
        if (crossing == null) {
            int firstKnownSide = previousSide != 0 ? previousSide : currentSide;
            crossing = firstKnownSide == 0
                    ? new CrossingState(0, false)
                    : new CrossingState(firstKnownSide, true);
            crossing.createdGameTime = level.getGameTime();
            entityCrossings.put(entityId, crossing);
        }

        long gameTime = level.getGameTime();
        double fullExitDistance = getEntityFullExitDistance(entity, facing, upDir);
        if (crossing.toggledThisPass
                && !tryRearmCompletedCrossing(
                        crossing, previousSigned, fullExitDistance, gameTime)) {
            crossing.touchedThisTick = true;
            crossing.missingTicks = 0;
            return;
        }

        crossing.touchedThisTick = true;
        crossing.missingTicks = 0;
        if (crossing.cancelledUntilClear) return;

        if (crossing.lastSweptGameTime != gameTime) {
            if (previousSide != 0) {
                if (crossing.createdGameTime == gameTime) {
                    correctCrossingStartFromExactSegment(
                            crossing, previousSide, previousSigned);
                } else {
                    trustCrossingStart(crossing, previousSide, previousSigned);
                }
                observeCrossingDistance(crossing, previousSigned);
            }
            observeCrossingDistance(crossing, currentSigned);
            crossing.lastSweptGameTime = gameTime;
            crossing.lastMovementGameTime = gameTime;
        }

        if (isCompletedCrossing(crossing, currentSigned, fullExitDistance)) {
            markCrossingCompleted(crossing, gameTime);
            boolean nextPowered = !state.getValue(MoralitySensorEmitterBlock.POWERED);
            setPowered(nextPowered, distance, facing, upDir, true);
            markLinkedStackEntityCrossingCompleted(
                    entityId, crossing.startSide, gameTime);
        }
    }

    private double getSignedEntityBeamDistance(Entity entity, Direction facing, Direction upDir) {
        return getSignedPlayerBeamDistance(entity.getBoundingBox().getCenter(), facing, upDir);
    }

    public DetectionMode toggleDetectionModeByWrench() {
        detectionMode = detectionMode.next();
        playerEntryArmed = true;
        sawPlayerThisTick = false;
        ticksWithoutPlayer = RESET_GRACE_TICKS;
        playerCrossings.clear();
        entityCrossings.clear();
        setChanged();
        return detectionMode;
    }

    public DetectionMode getDetectionMode() {
        return detectionMode;
    }

    public boolean toggleEnabled() {
        setEnabled(!enabled);
        return enabled;
    }

    /** Shift-right-click wrench shortcut. */
    public Boolean togglePoweredByWrench() {
        if (level == null || level.isClientSide || updating) return null;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return null;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) distance = lastKnownDistance;
        if (distance <= 0) return null;

        boolean nextPowered = !state.getValue(MoralitySensorEmitterBlock.POWERED);

        enabled = true;
        setConfiguredDefaultPowered(nextPowered, true);

        playerEntryArmed = true;
        sawPlayerThisTick = false;
        ticksWithoutPlayer = RESET_GRACE_TICKS;
        playerCrossings.clear();
        entityCrossings.clear();

        forceOpenAndPowered(true, nextPowered, distance, facing, upDir);
        return nextPowered;
    }

    /** Called by field/emitter neighbor checks when a beam segment is broken or the multiblock stops matching. */
    public void shutDownSensorFromBrokenField() {
        if (level == null || level.isClientSide || updating) return;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);

        /* Match the normal PortalMod fizzler rule: any invalid block directly in the beam closes the complete existing span. */
        int completedDistance = lastKnownDistance;
        if (completedDistance > 0) {
            /* A structural break belongs only to this completed span. */
            closePreservingPoweredMode(state, completedDistance, facing, upDir, false);
            lastKnownDistance = 0;
        } else {
            // Recovery fallback for old/reloaded or partially broken spans whose previous completed distance is unavailable.
            boolean preservedPowered = getStoredPoweredMode(state);

            updating = true;
            try {
                clearSensorDirection(worldPosition, facing, upDir, preservedPowered);
                clearSensorDirection(worldPosition, facing.getOpposite(), upDir, preservedPowered);
                clearEmitterAndPair(worldPosition, false, preservedPowered);
            } finally {
                updating = false;
            }
        }

        playerEntryArmed = true;
        sawPlayerThisTick = false;
        ticksWithoutPlayer = RESET_GRACE_TICKS;
        playerCrossings.clear();
        entityCrossings.clear();
        setChanged();
    }

    private void clearSensorDirection(BlockPos origin, Direction dir, Direction upDir, boolean preservedPowered) {
        if (level == null) return;

        for (int i = 1; i <= MAX_DISTANCE; i++) {
            BlockPos lower = origin.relative(dir, i);
            BlockState lowerState = level.getBlockState(lower);

            if (lowerState.getBlock() instanceof MoralitySensorFieldBlock) {
                clearFieldPair(lower, lowerState);
                continue;
            }

            if (lowerState.getBlock() instanceof MoralitySensorEmitterBlock) {
                clearEmitterAndPair(lower, false, preservedPowered);
                return;
            }

            // Also clear upper/side pair if we are scanning from the opposite half.
            BlockPos paired = lower.relative(upDir);
            BlockState pairedState = level.getBlockState(paired);
            if (pairedState.getBlock() instanceof MoralitySensorFieldBlock) {
                clearFieldPair(paired, pairedState);
                continue;
            }
            if (pairedState.getBlock() instanceof MoralitySensorEmitterBlock) {
                clearEmitterAndPair(paired, false, preservedPowered);
                return;
            }

            // Stop on solid blocks, but continue through air/replaceable space because disabled or partially broken sensors may already have holes in the span.
            if (!lowerState.getMaterial().isReplaceable()) return;
        }
    }

    private void clearFieldPair(BlockPos pos, BlockState state) {
        if (level == null) return;

        if (level.getBlockState(pos).getBlock() instanceof MoralitySensorFieldBlock) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }

        Direction up = ((MoralitySensorFieldBlock) state.getBlock()).getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorFieldBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(up)
                : pos.relative(up.getOpposite());

        if (level.getBlockState(pair).getBlock() instanceof MoralitySensorFieldBlock) {
            level.setBlock(pair, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private void clearEmitterAndPair(BlockPos pos, boolean active, boolean powered) {
        if (level == null) return;

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        writeEmitterBlock(pos, state, active, powered);

        MoralitySensorEmitterBlock block = (MoralitySensorEmitterBlock) state.getBlock();
        Direction up = block.getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(up)
                : pos.relative(up.getOpposite());

        BlockState pairState = level.getBlockState(pair);
        if (pairState.getBlock() instanceof MoralitySensorEmitterBlock) {
            writeEmitterBlock(pair, pairState, active, powered);
        }
    }

    public void setEnabled(boolean enabled) {
        if (level == null || level.isClientSide) {
            this.enabled = enabled;
            setChanged();
            return;
        }

        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) {
            this.enabled = enabled;
            setChanged();
            return;
        }

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) distance = lastKnownDistance;

        // Enabling/disabling preserves the current red/green latch but must not redefine the explicit wrench/indicator redstone-reset default.
        boolean preservedPowered = getStoredPoweredMode(state);

        if (this.enabled == enabled) {
            setChanged();
            return;
        }

        this.enabled = enabled;
        setChanged();

        if (distance <= 0) return;

        if (enabled) {
            // Reopen in the color retained on the emitter halves.
            forceOpenAndPowered(true, preservedPowered, distance, facing, upDir);
        } else {
            // Close the beam while retaining the current latch on the emitters.
            forceOpenAndPowered(false, preservedPowered, distance, facing, upDir);
        }
    }

    private boolean isResetByExternalInput(BlockState state, World world, BlockPos pos, Direction facing, Direction upDir, int distance) {
        if (world == null || distance <= 0) return false;

        BlockPos other = pos.relative(facing, distance);

        return hasExternalResetSignal(world, pos, facing, upDir)
                || hasExternalResetSignal(world, other, facing.getOpposite(), upDir);
    }

    private boolean isAntlineResetIgnoredBlock(BlockState sourceState) {
        if (sourceState == null || sourceState.getBlock() == null) return false;

        if (sourceState.getBlock() instanceof TestElementActivator) {
            return true;
        }

        String className = sourceState.getBlock().getClass().getName();
        return className.contains(".sorted.antline.")
                || className.contains(".common.sorted.antline.")
                || className.contains("Antline");
    }

    private boolean hasExternalResetSignal(World world, BlockPos emitterPos, Direction beamDirection, Direction upDir) {
        Set<BlockPos> checked = new HashSet<>();
        addExternalResetSignalPositions(checked, emitterPos, beamDirection, upDir);

        BlockState emitterState = world.getBlockState(emitterPos);
        if (emitterState.getBlock() instanceof MoralitySensorEmitterBlock) {
            Direction pairUp = ((MoralitySensorEmitterBlock) emitterState.getBlock()).getUpperDirection(emitterState);
            BlockPos pair = emitterState.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                    ? emitterPos.relative(pairUp)
                    : emitterPos.relative(pairUp.getOpposite());
            addExternalResetSignalPositions(checked, pair, beamDirection, pairUp);
        }

        for (BlockPos sourcePos : checked) {
            /* World redstone queries pass the direction from the target block toward the neighboring source block. */
            Direction sourceSide = directionFromTo(emitterPos, sourcePos);
            if (sourceSide == null) continue;

            BlockState sourceState = world.getBlockState(sourcePos);

            // Ignore our own sensor pieces.
            if (sourceState.getBlock() instanceof MoralitySensorEmitterBlock) continue;
            if (sourceState.getBlock() instanceof MoralitySensorFieldBlock) continue;
            if (sourceState.getBlock() instanceof TestElementActivator) continue;

            // Antlines/Indicators/TestElementActivators already control ACTIVE/open state through getActivatorInfo(...).
            if (isAntlineResetIgnoredBlock(sourceState)) continue;

            /* Use World#hasSignal rather than only BlockState#getSignal. */
            if (world.hasSignal(sourcePos, sourceSide)) {
                return true;
            }
        }

        return false;
    }

    private void addExternalResetSignalPositions(Set<BlockPos> positions, BlockPos emitterPos, Direction beamDirection, Direction upDir) {
        // Allow reset input from ANY side of the emitter/pair.
        for (Direction dir : Direction.values()) {
            positions.add(emitterPos.relative(dir));
        }
    }

    private Direction directionFromTo(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        int dz = to.getZ() - from.getZ();

        for (Direction dir : Direction.values()) {
            if (dir.getStepX() == dx && dir.getStepY() == dy && dir.getStepZ() == dz) {
                return dir;
            }
        }

        return null;
    }

    private boolean getStoredPoweredMode(BlockState state) {
        if (state != null && state.getBlock() instanceof MoralitySensorEmitterBlock) {
            return state.getValue(MoralitySensorEmitterBlock.POWERED);
        }
        return defaultPowered;
    }

    private void closePreservingPoweredMode(BlockState state, int distance, Direction facing, Direction upDir) {
        closePreservingPoweredMode(state, distance, facing, upDir, true);
    }

    private void closePreservingPoweredMode(BlockState state, int distance, Direction facing, Direction upDir,
                                            boolean syncConnectedSensors) {
        boolean preservedPowered = getStoredPoweredMode(state);
        forceOpenAndPowered(false, preservedPowered, distance, facing, upDir, syncConnectedSensors);
    }

    private boolean isOppositeEmitterAtState(Direction facing, int distance, boolean open, boolean powered) {
        if (level == null || distance <= 0) return false;
        BlockState other = level.getBlockState(worldPosition.relative(facing, distance));
        if (!(other.getBlock() instanceof MoralitySensorEmitterBlock)) return false;
        return other.getValue(MoralitySensorEmitterBlock.ACTIVE) == open
                && other.getValue(MoralitySensorEmitterBlock.POWERED) == powered;
    }

    private void forceOpenAndPowered(boolean open, boolean powered, int distance, Direction facing, Direction upDir) {
        forceOpenAndPowered(open, powered, distance, facing, upDir, true);
    }

    private void forceOpenAndPowered(boolean open, boolean powered, int distance, Direction facing, Direction upDir,
                                     boolean syncConnectedSensors) {
        if (distance <= 0 || level == null || updating) return;

        BlockState before = getBlockState();
        boolean stateChanged = true;
        if (before.getBlock() instanceof MoralitySensorEmitterBlock) {
            stateChanged = before.getValue(MoralitySensorEmitterBlock.ACTIVE) != open
                    || before.getValue(MoralitySensorEmitterBlock.POWERED) != powered;
        }

        if (!stateChanged && isOppositeEmitterAtState(facing, distance, open, powered)) {
            return;
        }

        updating = true;
        try {
            setField(open, powered, distance, facing, upDir);
            setEmitterState(worldPosition, open, powered);
            setEmitterState(worldPosition.relative(facing, distance), open, powered);
            // A directly attached Linkage Indicator isolates this one sensor span.
            if (syncConnectedSensors && LinkageIndicatorHelper.getDirectDesiredActive(level, this) == null) {
                syncConnectedSensorSpans(open, powered, facing, upDir, distance);
            }
            notifyOutputs(facing, distance);
            if (stateChanged) playStateSound(open, powered, distance, facing);
        } finally {
            updating = false;
        }
    }

    private void setPowered(boolean powered, int distance, Direction facing, Direction upDir, boolean playSound) {
        if (distance <= 0 || level == null || updating) return;

        BlockState before = getBlockState();
        boolean stateChanged = true;
        if (before.getBlock() instanceof MoralitySensorEmitterBlock) {
            stateChanged = !before.getValue(MoralitySensorEmitterBlock.ACTIVE)
                    || before.getValue(MoralitySensorEmitterBlock.POWERED) != powered;
        }

        updating = true;
        try {
            setField(true, powered, distance, facing, upDir);
            setEmitterState(worldPosition, true, powered);
            setEmitterState(worldPosition.relative(facing, distance), true, powered);
            // A directly attached Linkage Indicator isolates this one sensor span.
            if (LinkageIndicatorHelper.getDirectDesiredActive(level, this) == null) {
                syncConnectedSensorSpans(true, powered, facing, upDir, distance);
            }
            notifyOutputs(facing, distance);
            if (playSound && stateChanged) playStateSound(true, powered, distance, facing);
        } finally {
            updating = false;
        }
    }

    private void applyLinkedSensorState(boolean open, boolean powered, boolean syncFurther) {
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        Direction facing = state.getValue(MoralitySensorEmitterBlock.FACING);
        Direction upDir = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        int distance = distanceToOtherSide(facing, upDir);
        if (distance <= 0) distance = lastKnownDistance;
        if (distance <= 0) return;

        boolean oldUpdating = updating;
        updating = true;
        try {
            this.enabled = open;
            setField(open, powered, distance, facing, upDir);
            setEmitterState(worldPosition, open, powered);
            setEmitterState(worldPosition.relative(facing, distance), open, powered);
            notifyOutputs(facing, distance);
            if (syncFurther) {
                syncConnectedSensorSpans(open, powered, facing, upDir, distance);
            }
            resetPlayerTracking();
            setChanged();
        } finally {
            updating = oldUpdating;
        }
    }

    /** Stores the deliberate reset color. */
    private void setConfiguredDefaultPowered(boolean powered, boolean syncLinkedSensors) {
        if (defaultPowered != powered) {
            defaultPowered = powered;
            setChanged();
        }

        if (!syncLinkedSensors || level == null || level.isClientSide) return;
        if (LinkageIndicatorHelper.getDirectDesiredActive(level, this) != null) return;

        Set<MoralitySensorEmitterTileEntity> linkedControllers = new HashSet<>();
        Set<BlockPos> visitedControllerPositions = new HashSet<>();
        collectAlignedStackedSensorControllers(linkedControllers, visitedControllerPositions,
                this, LINKED_SENSOR_SYNC_DEPTH);

        for (MoralitySensorEmitterTileEntity controller : linkedControllers) {
            if (controller == null || controller == this) continue;
            if (LinkageIndicatorHelper.getDirectDesiredActive(level, controller) != null) continue;
            controller.setConfiguredDefaultPowered(powered, false);
        }
    }

    private void syncConnectedSensorSpans(boolean open, boolean powered, Direction facing, Direction upDir, int distance) {
        if (level == null || distance <= 0) return;

        Set<MoralitySensorEmitterTileEntity> linkedControllers = new HashSet<>();
        Set<BlockPos> visitedControllerPositions = new HashSet<>();

        /* A linked stack is a stack of complete, equally sized sensor spans. */
        collectAlignedStackedSensorControllers(linkedControllers, visitedControllerPositions,
                this, LINKED_SENSOR_SYNC_DEPTH);

        for (MoralitySensorEmitterTileEntity controller : linkedControllers) {
            if (controller == this) continue;
            // Sensors with their own directly attached Linkage Indicator are isolated from the Morality Sensor network and must keep their individual state.
            if (LinkageIndicatorHelper.getDirectDesiredActive(level, controller) != null) continue;
            if (controller.isAlreadyAtLinkedState(open, powered)) continue;
            controller.applyLinkedSensorState(open, powered, false);
        }
    }

    private void collectAlignedStackedSensorControllers(Set<MoralitySensorEmitterTileEntity> controllers,
                                                         Set<BlockPos> visitedControllerPositions,
                                                         MoralitySensorEmitterTileEntity controller,
                                                         int depthLeft) {
        if (level == null || controller == null || depthLeft < 0) return;

        BlockPos controllerPos = controller.worldPosition;
        if (!visitedControllerPositions.add(controllerPos.immutable())) return;

        BlockState controllerState = level.getBlockState(controllerPos);
        if (!(controllerState.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        MoralitySensorEmitterBlock emitterBlock = (MoralitySensorEmitterBlock) controllerState.getBlock();
        Direction controllerFacing = controllerState.getValue(MoralitySensorEmitterBlock.FACING);
        Direction controllerUp = emitterBlock.getUpperDirection(controllerState);
        int controllerDistance = controller.distanceToOtherSide(controllerFacing, controllerUp);
        if (controllerDistance <= 0) return;

        controllers.add(controller);

        collectAlignedStackedSensorController(controllers, visitedControllerPositions,
                controller, controllerState, controllerFacing, controllerUp,
                controllerDistance, controllerUp, depthLeft);
        collectAlignedStackedSensorController(controllers, visitedControllerPositions,
                controller, controllerState, controllerFacing, controllerUp,
                controllerDistance, controllerUp.getOpposite(), depthLeft);
    }

    /** Finds the next complete sensor span along this sensor's local upper/lower stacking axis. */
    private void collectAlignedStackedSensorController(Set<MoralitySensorEmitterTileEntity> controllers,
                                                       Set<BlockPos> visitedControllerPositions,
                                                       MoralitySensorEmitterTileEntity controller,
                                                       BlockState controllerState,
                                                       Direction controllerFacing,
                                                       Direction controllerUp,
                                                       int controllerDistance,
                                                       Direction stackDirection,
                                                       int depthLeft) {
        if (depthLeft <= 0) return;

        BlockPos sourceControllerPos = controller.worldPosition;
        BlockPos sourceOtherPos = sourceControllerPos.relative(controllerFacing, controllerDistance);
        BlockPos candidateControllerSide = sourceControllerPos.relative(stackDirection, 2);
        BlockPos candidateOtherSide = sourceOtherPos.relative(stackDirection, 2);

        BlockState sourceOtherState = level.getBlockState(sourceOtherPos);
        BlockState candidateControllerState = level.getBlockState(candidateControllerSide);
        BlockState candidateOtherState = level.getBlockState(candidateOtherSide);

        if (!isMatchingStackedMainEmitter(controllerState, candidateControllerState)) return;
        if (!isMatchingStackedMainEmitter(sourceOtherState, candidateOtherState)) return;

        MoralitySensorEmitterTileEntity candidate = exactControllerAtEitherEndpoint(
                candidateControllerSide, candidateOtherSide);
        if (candidate == null) return;

        BlockState candidateState = level.getBlockState(candidate.worldPosition);
        if (!(candidateState.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        MoralitySensorEmitterBlock candidateBlock = (MoralitySensorEmitterBlock) candidateState.getBlock();
        Direction candidateFacing = candidateState.getValue(MoralitySensorEmitterBlock.FACING);
        Direction candidateUp = candidateBlock.getUpperDirection(candidateState);
        int candidateDistance = candidate.distanceToOtherSide(candidateFacing, candidateUp);
        if (candidateDistance != controllerDistance || candidateUp != controllerUp) return;

        BlockPos candidateFarSide = candidate.worldPosition.relative(candidateFacing, candidateDistance);
        boolean ownsExactSpan = (candidate.worldPosition.equals(candidateControllerSide)
                && candidateFarSide.equals(candidateOtherSide))
                || (candidate.worldPosition.equals(candidateOtherSide)
                && candidateFarSide.equals(candidateControllerSide));
        if (!ownsExactSpan) return;

        collectAlignedStackedSensorControllers(controllers, visitedControllerPositions,
                candidate, depthLeft - 1);
    }

    private boolean isMatchingStackedMainEmitter(BlockState sourceState, BlockState candidateState) {
        if (!(sourceState.getBlock() instanceof MoralitySensorEmitterBlock)
                || candidateState.getBlock() != sourceState.getBlock()) {
            return false;
        }

        MoralitySensorEmitterBlock block = (MoralitySensorEmitterBlock) sourceState.getBlock();
        return sourceState.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                && candidateState.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                && candidateState.getValue(MoralitySensorEmitterBlock.FACING)
                == sourceState.getValue(MoralitySensorEmitterBlock.FACING)
                && candidateState.getValue(MoralitySensorEmitterBlock.ROTATED)
                == sourceState.getValue(MoralitySensorEmitterBlock.ROTATED)
                && block.getUpperDirection(candidateState) == block.getUpperDirection(sourceState);
    }

    private MoralitySensorEmitterTileEntity exactControllerAtEitherEndpoint(BlockPos first, BlockPos second) {
        if (level == null) return null;

        TileEntity firstTile = level.getBlockEntity(first);
        if (firstTile instanceof MoralitySensorEmitterTileEntity) {
            return (MoralitySensorEmitterTileEntity) firstTile;
        }

        TileEntity secondTile = level.getBlockEntity(second);
        return secondTile instanceof MoralitySensorEmitterTileEntity
                ? (MoralitySensorEmitterTileEntity) secondTile
                : null;
    }

    private boolean isAlreadyAtLinkedState(boolean open, boolean powered) {
        if (level == null) return false;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return false;
        return state.getValue(MoralitySensorEmitterBlock.ACTIVE) == open
                && state.getValue(MoralitySensorEmitterBlock.POWERED) == powered;
    }

    private void playStateSound(boolean open, boolean powered, int distance, Direction facing) {
        if (level == null || distance <= 0) return;

        long now = level.getGameTime();
        if (now - lastSoundGameTime < 8L) {
            return;
        }
        lastSoundGameTime = now;

        // Use the same bell at two pitches for on and off.
        SoundEvent sound = SoundInit.MORALITY_SENSOR_BELL.get();
        float pitch = (open && powered) ? 1.0F : 0.8F;
        level.playSound(null, worldPosition.relative(facing, distance / 2), sound, SoundCategory.BLOCKS, 1.0F, pitch);
    }
    private void wakeAntlinesAroundSensorPart(BlockPos sensorPartPos, Block changedBlock, boolean fieldRemoved) {
        if (level == null || sensorPartPos == null || changedBlock == null) return;

        Set<BlockPos> visited = new HashSet<>();
        ArrayList<BlockPos> queue = new ArrayList<>();

        collectAntlinesAroundSensorPart(sensorPartPos, queue, visited);

        // Walk the connected antline area, not just the one dot touching the sensor.
        for (int index = 0; index < queue.size() && index < 1024; index++) {
            BlockPos antlinePos = queue.get(index);
            BlockState antlineState = level.getBlockState(antlinePos);
            if (!(antlineState.getBlock() instanceof AntlineBlock)) continue;

            refreshAntlineAndPropagate(antlinePos, antlineState, fieldRemoved);
            collectConnectedAntlineNeighbors(antlinePos, queue, visited);
        }
    }

    private void collectAntlinesAroundSensorPart(BlockPos sensorPartPos, ArrayList<BlockPos> queue, Set<BlockPos> visited) {
        if (level == null || sensorPartPos == null) return;

        // Broad enough to catch floor, wall, and roof/flipped antline faces around either a field block or an emitter block, without touching connection code.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 4) continue;
                    addAntlineIfPresent(sensorPartPos.offset(dx, dy, dz), queue, visited);
                }
            }
        }
    }

    private void collectConnectedAntlineNeighbors(BlockPos antlinePos, ArrayList<BlockPos> queue, Set<BlockPos> visited) {
        if (level == null || antlinePos == null) return;

        // Continue through the visible connected antline network so every linked segment updates, not only the segment touching the sensor.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) continue;
                    addAntlineIfPresent(antlinePos.offset(dx, dy, dz), queue, visited);
                }
            }
        }
    }

    private void addAntlineIfPresent(BlockPos pos, ArrayList<BlockPos> queue, Set<BlockPos> visited) {
        if (level == null || pos == null) return;
        if (!visited.add(pos.immutable())) return;

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AntlineBlock) {
            queue.add(pos.immutable());
        }
    }

    private void refreshAntlineAndPropagate(BlockPos antlinePos, BlockState antlineState, boolean fieldRemoved) {
        if (level == null || antlinePos == null || antlineState == null) return;
        if (!(antlineState.getBlock() instanceof AntlineBlock)) return;
        if (!(level.getBlockEntity(antlinePos) instanceof AntlineTileEntity)) return;

        AntlineBlock antlineBlock = (AntlineBlock) antlineState.getBlock();
        AntlineTileEntity antlineTile = (AntlineTileEntity) level.getBlockEntity(antlinePos);

        // Do NOT use AntlineBlock.neighborChanged here.
        for (AntlineTileEntity.Side side : antlineTile.getSideMap().values()) {
            if (side.isEmpty()) continue;

            // Pull current source state from connected sensor field/emitter elements.
            antlineBlock.sideUpdate(level, side, antlinePos, true, true, null);

            for (Direction connectionDirection : Direction.values()) {
                if (connectionDirection.getAxis() == side.toDirection().getAxis()) continue;
                antlineBlock.sideUpdate(level, side, antlinePos, false, true, connectionDirection);
            }

            // Then force a propagation pass through the connected network.
            boolean propagateActive = !fieldRemoved && side.isActive();
            antlineBlock.recursiveSignalChain(level, side, antlinePos, null, propagateActive, 0);
        }
    }

    private void clearSensorFieldBlock(BlockPos pos) {
        if (level == null || pos == null) return;

        BlockState oldState = level.getBlockState(pos);
        if (!(oldState.getBlock() instanceof MoralitySensorFieldBlock)) return;

        MoralitySensorFieldBlock block = (MoralitySensorFieldBlock) oldState.getBlock();

        block.updateAllNeighbors(level, pos, oldState);
        wakeAntlinesAroundSensorPart(pos, block, true);

        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);

        wakeAntlinesAroundSensorPart(pos, block, true);
    }



    /** Creates/removes the field blocks. */
    /** Creates/removes the field blocks. */
    public void setField(boolean open, boolean powered, int distance, Direction facing, Direction upDir) {
        if (level == null || distance <= 0) return;

        boolean rotated = getBlockState().getValue(MoralitySensorEmitterBlock.ROTATED);
        for (int i = 1; i < distance; i++) {
            BlockPos lower = worldPosition.relative(facing, i);
            BlockPos upper = lower.relative(upDir);

            if (open) {
                BlockState lowerState = BlockInit.MORALITY_SENSOR_FIELD.get().defaultBlockState()
                        .setValue(MoralitySensorFieldBlock.AXIS, facing.getAxis())
                        .setValue(MoralitySensorFieldBlock.ROOF_MOUNTED, facing == Direction.DOWN)
                        .setValue(MoralitySensorFieldBlock.MOUNTED_SIDE, upDir.getOpposite())
                        .setValue(MoralitySensorFieldBlock.ROTATED, rotated)
                        .setValue(MoralitySensorFieldBlock.POWERED, powered)
                        .setValue(MoralitySensorFieldBlock.HALF, DoubleBlockHalf.LOWER);
                BlockState upperState = lowerState.setValue(MoralitySensorFieldBlock.HALF, DoubleBlockHalf.UPPER);
                setBlockIfDifferent(lower, lowerState);
                setBlockIfDifferent(upper, upperState);
            } else {
                clearSensorFieldBlock(lower);
                clearSensorFieldBlock(upper);
            }
        }
    }
    private void setBlockIfDifferent(BlockPos pos, BlockState newState) {
        BlockState old = level.getBlockState(pos);
        if (!old.equals(newState)) {
            if (old.getBlock() instanceof MoralitySensorFieldBlock) {
                wakeAntlinesAroundSensorPart(pos, old.getBlock(), false);
            }

            level.setBlock(pos, newState, 2);

            if (newState.getBlock() instanceof MoralitySensorFieldBlock) {
                MoralitySensorFieldBlock block = (MoralitySensorFieldBlock) newState.getBlock();
                block.updateAllNeighbors(level, pos, newState);
                wakeAntlinesAroundSensorPart(pos, block, false);
            }
        }
    }
    private void setEmitterState(BlockPos pos, boolean active, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        writeEmitterBlock(pos, state, active, powered);

        MoralitySensorEmitterBlock block = (MoralitySensorEmitterBlock) state.getBlock();
        block.updateAllNeighbors(level, pos, state);
        wakeAntlinesAroundSensorPart(pos, block, false);

        Direction up = block.getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER ? pos.relative(up) : pos.relative(up.getOpposite());
        BlockState pairState = level.getBlockState(pair);
        if (pairState.getBlock() instanceof MoralitySensorEmitterBlock) {
            writeEmitterBlock(pair, pairState, active, powered);
            block.updateAllNeighbors(level, pair, pairState);
            wakeAntlinesAroundSensorPart(pair, block, false);
        }
    }



    private void writeEmitterBlock(BlockPos pos, BlockState state, boolean active, boolean powered) {
        BlockState newState = state
                .setValue(MoralitySensorEmitterBlock.ACTIVE, active)
                .setValue(MoralitySensorEmitterBlock.POWERED, powered);
        if (!state.equals(newState)) {
            level.setBlock(pos, newState, 2);
        }
    }

    /** Wake PortalMod antline networks after POWERED changes. */
    private void notifyOutputs(Direction facing, int distance) {
        if (level == null || distance <= 0) return;

        BlockPos first = worldPosition;
        BlockPos second = worldPosition.relative(facing, distance);

        notifyEmitterRedstoneAndAntline(first);
        notifyEmitterRedstoneAndAntline(second);

        // Field blocks can power antlines, so wake antline neighbors along the beam too.
        for (int i = 1; i < distance; i++) {
            BlockPos fieldPos = worldPosition.relative(facing, i);
            notifyFieldOutputs(fieldPos);
        }
    }

    private void notifyEmitterRedstoneAndAntline(BlockPos pos) {
        if (level == null) return;

        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        MoralitySensorEmitterBlock block = (MoralitySensorEmitterBlock) state.getBlock();

        // PortalMod-style multiblock wakeup for antlines.
        block.updateAllNeighbors(level, pos, state);

        // Input-side neighbor wakeup.
        level.updateNeighborsAt(pos, block);
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            level.updateNeighborsAt(neighbor, block);
        }

        // Also notify the paired half of the double block.
        Direction up = block.getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(up)
                : pos.relative(up.getOpposite());
        BlockState pairState = level.getBlockState(pair);
        if (pairState.getBlock() instanceof MoralitySensorEmitterBlock) {
            level.updateNeighborsAt(pair, block);
            for (Direction dir : Direction.values()) {
                level.updateNeighborsAt(pair.relative(dir), block);
            }
        }
    }

    private void notifyFieldOutputs(BlockPos pos) {
        if (level == null) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorFieldBlock)) return;

        MoralitySensorFieldBlock block = (MoralitySensorFieldBlock) state.getBlock();
        block.updateAllNeighbors(level, pos, state);
        level.updateNeighborsAt(pos, block);

        Direction up = block.getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorFieldBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(up)
                : pos.relative(up.getOpposite());
        level.updateNeighborsAt(pair, block);
    }


    private void notifyEmitterOutputs(BlockPos pos) {
        if (level == null) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MoralitySensorEmitterBlock)) return;

        MoralitySensorEmitterBlock block = (MoralitySensorEmitterBlock) state.getBlock();

        // Same style as StandingButtonBlock/SuperButtonBlock: notify every outside neighbor of the multiblock so antline dots recalculate.
        block.updateAllNeighbors(level, pos, state);

        // Also wake input-side neighbors from the lower/main block.
        level.updateNeighborsAt(pos, block);

        Direction up = block.getUpperDirection(state);
        BlockPos pair = state.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.LOWER
                ? pos.relative(up)
                : pos.relative(up.getOpposite());
        level.updateNeighborsAt(pair, block);
    }

    public int distanceToOtherSide(Direction direction, Direction upDirection) {
        if (level == null) return 0;
        for (int i = 1; i <= MAX_DISTANCE; i++) {
            BlockState lower = level.getBlockState(worldPosition.relative(direction, i));
            BlockState upper = level.getBlockState(worldPosition.relative(direction, i).relative(upDirection));

            if (isOtherSide(lower, direction, false) && isOtherSide(upper, direction, true)) return i;
            if (isBlockingField(lower, direction, false) || isBlockingField(upper, direction, true)) return 0;
        }
        return 0;
    }

    private boolean isBlockingField(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof MoralitySensorFieldBlock) {
            return state.getValue(MoralitySensorFieldBlock.AXIS) != direction.getAxis()
                    || upper != (state.getValue(MoralitySensorFieldBlock.HALF) == DoubleBlockHalf.UPPER);
        }
        // Any Mortality Sensor emitter found before the valid opposite lower+upper pair is an obstruction.
        if (state.getBlock() instanceof MoralitySensorEmitterBlock) return true;
        return !state.getMaterial().isReplaceable();
    }

    private boolean isOtherSide(BlockState state, Direction direction, boolean upper) {
        if (state.getBlock() instanceof MoralitySensorEmitterBlock) {
            return state.getValue(MoralitySensorEmitterBlock.FACING) == direction.getOpposite()
                    && upper == (state.getValue(MoralitySensorEmitterBlock.HALF) == DoubleBlockHalf.UPPER);
        }
        return false;
    }

    private DualIndicatorControl readDualIndicatorControl(BlockState state, World world, BlockPos pos, Direction facing, Direction upDir, int distance) {
        DualIndicatorControl control = new DualIndicatorControl();

        List<BlockPos> positions = getDualIndicatorPositions(state, world, pos);
        BlockPos otherEmitterPos = pos.relative(facing, distance);
        BlockState otherState = world.getBlockState(otherEmitterPos);
        if (otherState.getBlock() instanceof MoralitySensorEmitterBlock) {
            positions.addAll(getDualIndicatorPositions(otherState, world, otherEmitterPos));
        }

        for (BlockPos indicatorPos : positions) {
            BlockState indicatorState = world.getBlockState(indicatorPos);
            if (!isSupportedInputIndicator(indicatorState)) {
                continue;
            }

            if (hasModeSwitchConnection(indicatorState, world, indicatorPos)) {
                control.hasModeSwitch = true;
                if (isModeSwitchActive(indicatorState, world, indicatorPos)) {
                    control.modeActive = true;
                }
            }

            if (hasPowerControlConnection(indicatorState, world, indicatorPos)) {
                control.hasPowerControl = true;
                if (isPowerControlActive(indicatorState, world, indicatorPos)) {
                    control.powerActive = true;
                }
            }
        }

        return control;
    }

    private boolean isSupportedInputIndicator(BlockState state) {
        return state != null && (state.getBlock() instanceof SecondaryInputIndicatorBlock
                || state.getBlock() instanceof DualInputIndicatorBlock);
    }

    private boolean hasModeSwitchConnection(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).hasModeSwitchConnection(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).hasModeSwitchConnection(state, world, pos);
        }
        return false;
    }

    private boolean isModeSwitchActive(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).isModeSwitchActive(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).isModeSwitchActive(state, world, pos);
        }
        return false;
    }

    private boolean hasPowerControlConnection(BlockState state, World world, BlockPos pos) {
        if (state.getBlock() instanceof DualInputIndicatorBlock) {
            return ((DualInputIndicatorBlock) state.getBlock()).hasPowerControlConnection(state, world, pos);
        }
        if (state.getBlock() instanceof SecondaryInputIndicatorBlock) {
            return ((SecondaryInputIndicatorBlock) state.getBlock()).hasPowerControlConnection(state, world, pos);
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
        return false;
    }

    private List<BlockPos> getDualIndicatorPositions(BlockState state, World world, BlockPos pos) {
        Direction up = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        Direction backwards = state.getValue(MoralitySensorEmitterBlock.FACING).getOpposite();
        Vector3i perpendicular = up.getNormal().cross(backwards.getNormal());
        Direction side = Direction.fromNormal(perpendicular.getX(), perpendicular.getY(), perpendicular.getZ());

        List<BlockPos> positions = new ArrayList<>();
        addUnique(positions, pos.relative(side));
        addUnique(positions, pos.relative(side).relative(up));
        addUnique(positions, pos.relative(side.getOpposite()));
        addUnique(positions, pos.relative(side.getOpposite()).relative(up));
        addUnique(positions, pos.relative(up));
        addUnique(positions, pos.relative(up.getOpposite()));
        addUnique(positions, pos.relative(backwards));
        addUnique(positions, pos.relative(backwards).relative(side));
        addUnique(positions, pos.relative(backwards).relative(side).relative(up));
        addUnique(positions, pos.relative(backwards).relative(side.getOpposite()));
        addUnique(positions, pos.relative(backwards).relative(side.getOpposite()).relative(up));
        addUnique(positions, pos.relative(backwards).relative(up));
        addUnique(positions, pos.relative(backwards).relative(up.getOpposite()));
        return positions;
    }

    private static void addUnique(List<BlockPos> positions, BlockPos pos) {
        if (!positions.contains(pos)) {
            positions.add(pos);
        }
    }

    private static final class DualIndicatorControl {
        boolean hasModeSwitch = false;
        boolean modeActive = false;
        boolean hasPowerControl = false;
        boolean powerActive = false;

        boolean hasAnyDualInput() {
            return hasModeSwitch || hasPowerControl;
        }
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState state, World world, BlockPos pos) {
        Direction up = ((MoralitySensorEmitterBlock) state.getBlock()).getUpperDirection(state);
        Direction backwards = state.getValue(MoralitySensorEmitterBlock.FACING).getOpposite();
        Vector3i perpendicular = up.getNormal().cross(backwards.getNormal());
        Direction side = Direction.fromNormal(perpendicular.getX(), perpendicular.getY(), perpendicular.getZ());

        return new ArrayList<>(Arrays.asList(
                pos.relative(side),
                pos.relative(side).relative(up),
                pos.relative(side.getOpposite()),
                pos.relative(side.getOpposite()).relative(up),
                pos.relative(backwards).relative(side),
                pos.relative(backwards).relative(side).relative(up),
                pos.relative(backwards).relative(side.getOpposite()),
                pos.relative(backwards).relative(side.getOpposite()).relative(up)
        ));
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            FastFieldEntityTickHandler.updateEntitySensorPresence(level, worldPosition, false);
        }
        super.setRemoved();
    }

    @Override
    public CompoundNBT save(CompoundNBT nbt) {
        nbt.putBoolean("enabled", enabled);
        nbt.putBoolean("defaultPowered", defaultPowered);
        nbt.putString("detectionMode", detectionMode.name());
        return super.save(nbt);
    }

    @Override
    public void load(BlockState state, CompoundNBT nbt) {
        super.load(state, nbt);
        if (nbt.contains("enabled")) enabled = nbt.getBoolean("enabled");
        if (nbt.contains("defaultPowered")) defaultPowered = nbt.getBoolean("defaultPowered");
        if (nbt.contains("detectionMode")) {
            try {
                detectionMode = DetectionMode.valueOf(nbt.getString("detectionMode"));
            } catch (IllegalArgumentException ignored) {
                detectionMode = DetectionMode.PLAYERS;
            }
        }
    }
}
