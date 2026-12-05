package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.util.GlacierDamageSources;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.Property;
import net.minecraft.util.Direction;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Per-server-tick continuous collision fallback for player-sensitive fields. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FastFieldPlayerTickHandler {
    private static final double MAX_CONTINUOUS_SCAN_DISTANCE_SQR = 16.0D * 16.0D;
    /** Creative flight is continuous movement even at extreme modded speeds. */
    private static final double MAX_CREATIVE_FLIGHT_SCAN_DISTANCE_SQR = 1024.0D * 1024.0D;
    /** High portal-exit momentum is accepted only when the observed displacement agrees with real velocity. */
    private static final double MAX_MOMENTUM_SCAN_DISTANCE_SQR = 1024.0D * 1024.0D;
    private static final double MAX_SWEEP_SEGMENT_AXIS_LENGTH = 4.0D;
    private static final long MAX_SCANNED_BLOCKS = 131072L;
    private static final double SENSOR_CELL_INFLATE = 0.35D;
    private static final double SENSOR_NORMAL_INFLATE = 0.02D;
    private static final long PORTAL_SENSOR_GUARD_TICKS = 6L;

    private static final String MORTALITY_EMITTER = "mortality_sensitive_sensor_emitter";
    private static final String MORTALITY_FIELD = "morality_sensitivity_sensor_field";
    private static final String DEATH_EMITTER = "death_fizzler_emitter";
    private static final String DEATH_FIELD = "death_fizzler_field";
    private static final String LASER_EMITTER = "laser_field_emitter";
    private static final String LASER_FIELD = "laser_field_field";
    private static final String COMBINATION_EMITTER = "combination_fizzler_emitter";
    private static final String COMBINATION_FIELD = "combination_fizzler_field";

    private static final Map<UUID, PreviousPlayerState> PREVIOUS_POSITIONS = new ConcurrentHashMap<>();
    /** The exact previous->current non-portal segment observed during the current server tick. */
    private static final Map<UUID, ContinuousPlayerSegment> CONTINUOUS_SEGMENTS = new ConcurrentHashMap<>();
    private static final Map<UUID, PortalDiscontinuity> PORTAL_DISCONTINUITIES = new ConcurrentHashMap<>();
    private static final Map<UUID, PortalSensorGuard> PORTAL_SENSOR_GUARDS = new ConcurrentHashMap<>();
    /** Sensor controllers touched by each player. */
    private static final Map<UUID, Map<BlockPos, WeakReference<Object>>> SENSOR_CONTROLLERS =
            new ConcurrentHashMap<>();

    private FastFieldPlayerTickHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        PlayerEntity player = event.player;
        if (player == null || player.level == null || player.level.isClientSide) return;

        Vector3d currentPosition = player.position();
        AxisAlignedBB currentBox = player.getBoundingBox();
        PreviousPlayerState previousState = PREVIOUS_POSITIONS.get(player.getUUID());
        Vector3d observedPreviousPosition = currentPosition;
        AxisAlignedBB previousBox = currentBox;
        boolean continuousMovement = false;

        if (previousState != null && previousState.world == player.level) {
            observedPreviousPosition = previousState.position;
            if (isContinuousMovement(player, previousState.position, currentPosition)) {
                previousBox = previousState.boundingBox;
                continuousMovement = true;
            }
        }

        PREVIOUS_POSITIONS.put(player.getUUID(), new PreviousPlayerState(player.level, currentPosition, currentBox));

        /* PortalMod teleports are discontinuous transforms, not movement through every world-space block between the entrance and exit. */
        if (consumePortalDiscontinuity(player, observedPreviousPosition, currentPosition)) {
            CONTINUOUS_SEGMENTS.remove(player.getUUID());
            return;
        }

        if (!player.isAlive() || player.isSpectator() || !continuousMovement) {
            CONTINUOUS_SEGMENTS.remove(player.getUUID());
            return;
        }

        CONTINUOUS_SEGMENTS.put(player.getUUID(),
                new ContinuousPlayerSegment(
                        player.level,
                        player.level.getGameTime(),
                        previousBox,
                        currentBox));
        scanSweptPath(player, previousBox, currentBox);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() != null) {
            UUID playerId = event.getPlayer().getUUID();
            PREVIOUS_POSITIONS.remove(playerId);
            CONTINUOUS_SEGMENTS.remove(playerId);
            PORTAL_DISCONTINUITIES.remove(playerId);
            PORTAL_SENSOR_GUARDS.remove(playerId);
            SENSOR_CONTROLLERS.remove(playerId);
        }
    }

    /** Clears player continuity state that still owns a world being unloaded. */
    public static void clearWorld(World world) {
        if (world == null) return;
        java.util.HashSet<UUID> owned = new java.util.HashSet<>();
        for (Map.Entry<UUID, PreviousPlayerState> entry : PREVIOUS_POSITIONS.entrySet()) {
            PreviousPlayerState state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, ContinuousPlayerSegment> entry : CONTINUOUS_SEGMENTS.entrySet()) {
            ContinuousPlayerSegment state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, PortalDiscontinuity> entry : PORTAL_DISCONTINUITIES.entrySet()) {
            PortalDiscontinuity state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, PortalSensorGuard> entry : PORTAL_SENSOR_GUARDS.entrySet()) {
            PortalSensorGuard state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (UUID playerId : owned) {
            PREVIOUS_POSITIONS.remove(playerId);
            CONTINUOUS_SEGMENTS.remove(playerId);
            PORTAL_DISCONTINUITIES.remove(playerId);
            PORTAL_SENSOR_GUARDS.remove(playerId);
            SENSOR_CONTROLLERS.remove(playerId);
        }
    }

    /** Called by the PortalEntity mixin only after PortalMod confirms that a server-side player actually crossed a portal during teleportEntity(...). */
    public static void markPortalTeleport(PlayerEntity player) {
        if (player == null || player.level == null || player.level.isClientSide) return;
        UUID playerId = player.getUUID();
        long gameTime = player.level.getGameTime();
        CONTINUOUS_SEGMENTS.remove(playerId);
        PORTAL_DISCONTINUITIES.put(playerId,
                new PortalDiscontinuity(player.level, gameTime, player.position()));
        PORTAL_SENSOR_GUARDS.put(playerId,
                new PortalSensorGuard(player.level, gameTime + PORTAL_SENSOR_GUARD_TICKS));
        // A crossing that began at the portal entrance must never be completed by appearing on the far side of the sensor after teleportation.
        clearTrackedSensorCrossings(playerId);
    }

    /** Sensor crossings must be continuous physical movement through the beam. */
    public static boolean isPortalSensorGuardActive(PlayerEntity player) {
        if (player == null || player.level == null) return false;
        PortalSensorGuard guard = PORTAL_SENSOR_GUARDS.get(player.getUUID());
        if (guard == null) return false;
        if (guard.world != player.level || player.level.getGameTime() > guard.untilGameTime) {
            PORTAL_SENSOR_GUARDS.remove(player.getUUID(), guard);
            return false;
        }
        return true;
    }

    public static boolean isPortalSensorGuardActive(World world, UUID playerId) {
        if (world == null || playerId == null) return false;
        PortalSensorGuard guard = PORTAL_SENSOR_GUARDS.get(playerId);
        if (guard == null) return false;
        if (guard.world != world || world.getGameTime() > guard.untilGameTime) {
            PORTAL_SENSOR_GUARDS.remove(playerId, guard);
            return false;
        }
        return true;
    }

    /** Returns the last server-tick AABB center only when it belongs to one continuous movement segment. */
    public static Vector3d getContinuousPreviousCenter(PlayerEntity player) {
        if (player == null || player.level == null || isPortalSensorGuardActive(player)) {
            return null;
        }

        ContinuousPlayerSegment segment = CONTINUOUS_SEGMENTS.get(player.getUUID());
        if (segment == null
                || segment.world != player.level
                || segment.gameTime != player.level.getGameTime()) {
            return null;
        }

        Vector3d currentCenter = player.getBoundingBox().getCenter();
        Vector3d recordedCurrentCenter = segment.currentBox.getCenter();
        if (recordedCurrentCenter.distanceToSqr(currentCenter) > 1.0E-4D) {
            return null;
        }

        Vector3d previousCenter = segment.previousBox.getCenter();
        if (previousCenter.distanceToSqr(recordedCurrentCenter) < 1.0E-8D) {
            return null;
        }
        return previousCenter;
    }

    /** Registers a sensor controller for portal-discontinuity cleanup. */
    public static void rememberSensorController(PlayerEntity player, Object controller) {
        if (player == null || controller == null || player.level == null || player.level.isClientSide) return;
        BlockPos controllerPos = controllerBlockPos(controller);
        if (controllerPos == null) return;

        SENSOR_CONTROLLERS
                .computeIfAbsent(player.getUUID(), ignored -> new ConcurrentHashMap<>())
                .put(controllerPos, new WeakReference<>(controller));
    }

    private static void clearTrackedSensorCrossings(UUID playerId) {
        if (playerId == null) return;
        Map<BlockPos, WeakReference<Object>> controllers = SENSOR_CONTROLLERS.get(playerId);
        if (controllers == null || controllers.isEmpty()) return;

        for (Map.Entry<BlockPos, WeakReference<Object>> entry : controllers.entrySet()) {
            WeakReference<Object> reference = entry.getValue();
            Object controller = reference == null ? null : reference.get();
            if (controller == null) {
                controllers.remove(entry.getKey(), reference);
                continue;
            }
            try {
                Method method = controller.getClass().getMethod("clearPlayerCrossing", UUID.class);
                method.invoke(controller, playerId);
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Optional helper absent or transformed: keep the fast-field tick safe.
            }
        }
    }

    private static boolean consumePortalDiscontinuity(PlayerEntity player,
                                                        Vector3d previousPosition,
                                                        Vector3d currentPosition) {
        PortalDiscontinuity discontinuity = PORTAL_DISCONTINUITIES.get(player.getUUID());
        if (discontinuity == null) return false;
        if (discontinuity.world != player.level) {
            PORTAL_DISCONTINUITIES.remove(player.getUUID(), discontinuity);
            return false;
        }

        long age = player.level.getGameTime() - discontinuity.gameTime;
        if (age < 0L || age > 4L) {
            PORTAL_DISCONTINUITIES.remove(player.getUUID(), discontinuity);
            return false;
        }

        /* The client portal packet can arrive before the matching player-position packet. */
        double observedMovementSqr = previousPosition.distanceToSqr(currentPosition);
        double movementSinceMarkerSqr = discontinuity.positionAtMark.distanceToSqr(currentPosition);
        if (movementSinceMarkerSqr < 1.0E-4D && observedMovementSqr < 0.0625D) {
            return false;
        }

        PORTAL_DISCONTINUITIES.remove(player.getUUID(), discontinuity);
        /* The discontinuous entrance->exit chord has now been consumed and this tick returns before any field scan. */
        PORTAL_SENSOR_GUARDS.remove(player.getUUID());
        CONTINUOUS_SEGMENTS.remove(player.getUUID());
        PREVIOUS_POSITIONS.put(player.getUUID(),
                new PreviousPlayerState(player.level, currentPosition, player.getBoundingBox()));
        clearTrackedSensorCrossings(player.getUUID());
        return true;
    }

    private static boolean isContinuousMovement(PlayerEntity player,
                                                Vector3d previousPosition,
                                                Vector3d currentPosition) {
        if (player == null || previousPosition == null || currentPosition == null) return false;

        double movementSqr = previousPosition.distanceToSqr(currentPosition);
        if (movementSqr <= MAX_CONTINUOUS_SCAN_DISTANCE_SQR) {
            return true;
        }

        if (player.isCreative() && player.abilities.flying) {
            return movementSqr <= MAX_CREATIVE_FLIGHT_SCAN_DISTANCE_SQR;
        }

        if (movementSqr > MAX_MOMENTUM_SCAN_DISTANCE_SQR) {
            return false;
        }

        /* Normal teleports have a large position delta but little or no matching velocity. */
        double observedDistance = Math.sqrt(movementSqr);
        double velocity = player.getDeltaMovement().length();
        if (velocity < 0.25D) {
            return false;
        }
        double velocityBackedAllowance = Math.max(16.0D, velocity * 3.0D + 2.0D);
        return observedDistance <= velocityBackedAllowance;
    }

    private static void scanSweptPath(PlayerEntity player,
                                      AxisAlignedBB previousBox,
                                      AxisAlignedBB currentBox) {
        Vector3d previousCenter = previousBox.getCenter();
        Vector3d currentCenter = currentBox.getCenter();
        double maxAxisDistance = Math.max(
                Math.abs(currentCenter.x - previousCenter.x),
                Math.max(
                        Math.abs(currentCenter.y - previousCenter.y),
                        Math.abs(currentCenter.z - previousCenter.z)));
        int segmentCount = Math.max(1,
                (int) Math.ceil(maxAxisDistance / MAX_SWEEP_SEGMENT_AXIS_LENGTH));

        Set<BlockPos> visitedCells = new HashSet<>();
        Set<BlockPos> handledSensorControllers = new HashSet<>();
        World world = player.level;

        for (int segment = 0; segment < segmentCount; segment++) {
            double startT = (double) segment / (double) segmentCount;
            double endT = (double) (segment + 1) / (double) segmentCount;
            AxisAlignedBB segmentStart = interpolateBox(previousBox, currentBox, startT);
            AxisAlignedBB segmentEnd = interpolateBox(previousBox, currentBox, endT);
            AxisAlignedBB broadPhase = segmentStart.minmax(segmentEnd)
                    .inflate(SENSOR_CELL_INFLATE + 0.01D);

            int minX = MathHelper.floor(broadPhase.minX);
            int minY = MathHelper.floor(broadPhase.minY);
            int minZ = MathHelper.floor(broadPhase.minZ);
            int maxX = MathHelper.floor(broadPhase.maxX);
            int maxY = MathHelper.floor(broadPhase.maxY);
            int maxZ = MathHelper.floor(broadPhase.maxZ);

            BlockPos.Mutable mutable = new BlockPos.Mutable();
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        mutable.set(x, y, z);
                        BlockPos pos = mutable.immutable();
                        if (!visitedCells.add(pos)) continue;
                        if (visitedCells.size() > MAX_SCANNED_BLOCKS) return;

                        BlockState state = world.getBlockState(pos);
                        Block block = state.getBlock();
                        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
                        if (id == null || !Glacier.MODID.equals(id.getNamespace())) continue;

                        String path = id.getPath();

                        if (MORTALITY_FIELD.equals(path)) {
                            handleStandaloneMortality(block, world, pos, state, player,
                                    previousBox, currentBox, handledSensorControllers, false);
                            continue;
                        }

                        if (MORTALITY_EMITTER.equals(path)) {
                            if (!booleanProperty(state, "active", false)) continue;
                            handleStandaloneMortality(block, world, pos, state, player,
                                    previousBox, currentBox, handledSensorControllers, true);
                            continue;
                        }

                        if (DEATH_FIELD.equals(path) || LASER_FIELD.equals(path)) {
                            if (!hasActiveFieldConnection(block, world, pos, state)) continue;
                            if (sweptPlayerIntersects(previousBox, currentBox,
                                    fieldBox(block, state, pos))) {
                                killNonCreativePlayer(player);
                                if (!player.isAlive()) return;
                            }
                            continue;
                        }

                        if (DEATH_EMITTER.equals(path) || LASER_EMITTER.equals(path)) {
                            if (!booleanProperty(state, "active", false)) continue;
                            if (sweptPlayerIntersects(previousBox, currentBox,
                                    fieldBox(block, state, pos))) {
                                killNonCreativePlayer(player);
                                if (!player.isAlive()) return;
                            }
                            continue;
                        }

                        if (COMBINATION_FIELD.equals(path)) {
                            handleCombination(block, world, pos, state, player,
                                    previousBox, currentBox, handledSensorControllers, false);
                            if (!player.isAlive()) return;
                            continue;
                        }

                        if (COMBINATION_EMITTER.equals(path)) {
                            if (!booleanProperty(state, "active", false)) continue;
                            handleCombination(block, world, pos, state, player,
                                    previousBox, currentBox, handledSensorControllers, true);
                            if (!player.isAlive()) return;
                        }
                    }
                }
            }
        }
    }

    private static AxisAlignedBB interpolateBox(AxisAlignedBB start,
                                                AxisAlignedBB end,
                                                double t) {
        return new AxisAlignedBB(
                lerp(start.minX, end.minX, t),
                lerp(start.minY, end.minY, t),
                lerp(start.minZ, end.minZ, t),
                lerp(start.maxX, end.maxX, t),
                lerp(start.maxY, end.maxY, t),
                lerp(start.maxZ, end.maxZ, t));
    }

    private static double lerp(double start, double end, double t) {
        return start + (end - start) * t;
    }

    private static void handleStandaloneMortality(Block block,
                                                   World world,
                                                   BlockPos pos,
                                                   BlockState state,
                                                   PlayerEntity player,
                                                   AxisAlignedBB previousBox,
                                                   AxisAlignedBB currentBox,
                                                   Set<BlockPos> handledControllers,
                                                   boolean emitter) {
        AxisAlignedBB cell = sensorDetectionBox(block, state, pos);
        if (!sweptPlayerIntersects(previousBox, currentBox, cell)) return;

        Object controller = invokeController(block, emitter ? "findController" : "findController",
                world, pos, state);
        invokeSensorSweep(controller, "onPlayerSweptThrough", player, previousBox.getCenter(), handledControllers);
    }

    private static void handleCombination(Block block,
                                          World world,
                                          BlockPos pos,
                                          BlockState state,
                                          PlayerEntity player,
                                          AxisAlignedBB previousBox,
                                          AxisAlignedBB currentBox,
                                          Set<BlockPos> handledControllers,
                                          boolean emitter) {
        String mode = serializedProperty(state, "mode");
        if (mode == null || "none".equals(mode)) return;

        if (isMortalityMode(mode)) {
            AxisAlignedBB cell = sensorDetectionBox(block, state, pos);
            if (!sweptPlayerIntersects(previousBox, currentBox, cell)) return;

            Object controller = invokeController(block, emitter ? "getController" : "findController",
                    world, pos, state);
            invokeSensorSweep(controller, "onMoralitySensorPlayerSweptThrough",
                    player, previousBox.getCenter(), handledControllers);
            return;
        }

        if (!"death_fizzler".equals(mode) && !"laser_field".equals(mode)) return;
        if (!emitter && !hasActiveFieldConnection(block, world, pos, state)) return;
        if (!sweptPlayerIntersects(previousBox, currentBox, fieldBox(block, state, pos))) return;
        killNonCreativePlayer(player);
    }

    private static boolean isMortalityMode(String mode) {
        return "morality_sensitivity_sensor".equals(mode)
                || "mortality_sensitive_sensor".equals(mode)
                || "morality_sensor".equals(mode);
    }

    private static Object invokeController(Block block,
                                           String methodName,
                                           World world,
                                           BlockPos pos,
                                           BlockState state) {
        try {
            Method method = block.getClass().getMethod(methodName,
                    World.class, BlockPos.class, BlockState.class);
            return method.invoke(block, world, pos, state);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static void invokeSensorSweep(Object controller,
                                          String methodName,
                                          PlayerEntity player,
                                          Vector3d previousCenter,
                                          Set<BlockPos> handledControllers) {
        if (controller == null) return;

        BlockPos controllerPos = controllerBlockPos(controller);
        if (controllerPos != null && !handledControllers.add(controllerPos)) return;
        rememberSensorController(player, controller);

        try {
            Method method = controller.getClass().getMethod(methodName,
                    PlayerEntity.class, Vector3d.class);
            method.invoke(controller, player, previousCenter);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Preserve the server tick even if another mod transforms a target class or removes the optional fast-crossing helper.
        }
    }

    private static BlockPos controllerBlockPos(Object controller) {
        try {
            Method method = controller.getClass().getMethod("getBlockPos");
            Object value = method.invoke(controller);
            return value instanceof BlockPos ? (BlockPos) value : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    /** Keep the generous edge tolerance in the two axes that lie in the sensor plane, but keep the plane-normal thickness narrow. */
    private static AxisAlignedBB sensorDetectionBox(Block block, BlockState state, BlockPos pos) {
        AxisAlignedBB field = fieldBox(block, state, pos);
        double sizeX = field.getXsize();
        double sizeY = field.getYsize();
        double sizeZ = field.getZsize();
        double smallest = Math.min(sizeX, Math.min(sizeY, sizeZ));
        double epsilon = 1.0E-5D;

        double inflateX = sizeX <= smallest + epsilon ? SENSOR_NORMAL_INFLATE : SENSOR_CELL_INFLATE;
        double inflateY = sizeY <= smallest + epsilon ? SENSOR_NORMAL_INFLATE : SENSOR_CELL_INFLATE;
        double inflateZ = sizeZ <= smallest + epsilon ? SENSOR_NORMAL_INFLATE : SENSOR_CELL_INFLATE;
        return new AxisAlignedBB(
                field.minX - inflateX, field.minY - inflateY, field.minZ - inflateZ,
                field.maxX + inflateX, field.maxY + inflateY, field.maxZ + inflateZ);
    }

    private static AxisAlignedBB fieldBox(Block block, BlockState state, BlockPos pos) {
        try {
            Method method = block.getClass().getMethod("getFieldShape", BlockState.class);
            Object value = method.invoke(block, state);
            if (value instanceof VoxelShape) {
                VoxelShape shape = (VoxelShape) value;
                if (!shape.isEmpty()) return shape.bounds().move(pos);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Fall through to a conservative cell box.
        }
        return new AxisAlignedBB(pos);
    }

    private static boolean hasActiveFieldConnection(Block block,
                                                    World world,
                                                    BlockPos pos,
                                                    BlockState state) {
        Direction.Axis axis = axisProperty(state, "axis");
        if (axis == null) return true;

        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        try {
            Method method = block.getClass().getMethod("isValidConnection",
                    BlockState.class, BlockState.class, Direction.class);
            Object first = method.invoke(block, state, world.getBlockState(pos.relative(positive)), positive);
            Object second = method.invoke(block, state,
                    world.getBlockState(pos.relative(positive.getOpposite())), positive.getOpposite());
            return Boolean.TRUE.equals(first) && Boolean.TRUE.equals(second);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return true;
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object propertyValue(BlockState state, String propertyName) {
        for (Property<?> property : state.getProperties()) {
            if (propertyName.equals(property.getName())) {
                return state.getValue((Property) property);
            }
        }
        return null;
    }

    private static boolean booleanProperty(BlockState state, String propertyName, boolean fallback) {
        Object value = propertyValue(state, propertyName);
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    private static Direction.Axis axisProperty(BlockState state, String propertyName) {
        Object value = propertyValue(state, propertyName);
        return value instanceof Direction.Axis ? (Direction.Axis) value : null;
    }

    private static String serializedProperty(BlockState state, String propertyName) {
        Object value = propertyValue(state, propertyName);
        if (value instanceof IStringSerializable) {
            return ((IStringSerializable) value).getSerializedName();
        }
        return value == null ? null : String.valueOf(value);
    }

    /** Continuous collision of the real, gravity-rotated player AABB against a field box. */
    private static boolean sweptPlayerIntersects(AxisAlignedBB previousBox,
                                                 AxisAlignedBB currentBox,
                                                 AxisAlignedBB fieldBox) {
        if (previousBox.intersects(fieldBox) || currentBox.intersects(fieldBox)) {
            return true;
        }

        Vector3d previousCenter = previousBox.getCenter();
        Vector3d currentCenter = currentBox.getCenter();
        double halfX = Math.max(previousBox.getXsize(), currentBox.getXsize()) * 0.5D;
        double halfY = Math.max(previousBox.getYsize(), currentBox.getYsize()) * 0.5D;
        double halfZ = Math.max(previousBox.getZsize(), currentBox.getZsize()) * 0.5D;
        AxisAlignedBB expandedForPlayer = new AxisAlignedBB(
                fieldBox.minX - halfX,
                fieldBox.minY - halfY,
                fieldBox.minZ - halfZ,
                fieldBox.maxX + halfX,
                fieldBox.maxY + halfY,
                fieldBox.maxZ + halfZ);

        return expandedForPlayer.contains(previousCenter)
                || expandedForPlayer.contains(currentCenter)
                || expandedForPlayer.clip(previousCenter, currentCenter).isPresent();
    }

    private static void killNonCreativePlayer(PlayerEntity player) {
        if (!player.isCreative()) {
            player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
        }
    }

    private static final class ContinuousPlayerSegment {
        final World world;
        final long gameTime;
        final AxisAlignedBB previousBox;
        final AxisAlignedBB currentBox;

        ContinuousPlayerSegment(World world,
                                long gameTime,
                                AxisAlignedBB previousBox,
                                AxisAlignedBB currentBox) {
            this.world = world;
            this.gameTime = gameTime;
            this.previousBox = previousBox;
            this.currentBox = currentBox;
        }
    }

    private static final class PreviousPlayerState {
        final World world;
        final Vector3d position;
        final AxisAlignedBB boundingBox;

        PreviousPlayerState(World world, Vector3d position, AxisAlignedBB boundingBox) {
            this.world = world;
            this.position = position;
            this.boundingBox = boundingBox;
        }
    }

    private static final class PortalSensorGuard {
        final World world;
        final long untilGameTime;

        PortalSensorGuard(World world, long untilGameTime) {
            this.world = world;
            this.untilGameTime = untilGameTime;
        }
    }

    private static final class PortalDiscontinuity {
        final World world;
        final long gameTime;
        final Vector3d positionAtMark;

        PortalDiscontinuity(World world, long gameTime, Vector3d positionAtMark) {
            this.world = world;
            this.gameTime = gameTime;
            this.positionAtMark = positionAtMark;
        }
    }
}
