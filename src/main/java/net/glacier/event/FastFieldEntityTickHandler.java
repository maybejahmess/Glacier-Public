package net.glacier.event;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterBlock;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterTileEntity;
import net.portalmod.common.sorted.mss.MoralitySensorFieldBlock;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side continuous movement scanner for the Morality Sensor's ENTITIES mode. */
public final class FastFieldEntityTickHandler {
    private static final double MAX_CONTINUOUS_SCAN_DISTANCE_SQR = 16.0D * 16.0D;
    private static final double MAX_MOMENTUM_SCAN_DISTANCE_SQR = 1024.0D * 1024.0D;
    private static final double MAX_SWEEP_SEGMENT_AXIS_LENGTH = 4.0D;
    private static final long MAX_SCANNED_BLOCKS = 131072L;
    private static final double SENSOR_CELL_INFLATE = 0.35D;
    private static final double SENSOR_NORMAL_INFLATE = 0.02D;
    /** A controller may own field cells up to MAX_DISTANCE blocks away from its own chunk. */
    private static final double SENSOR_CONTROLLER_REACH =
            MoralitySensorEmitterTileEntity.MAX_DISTANCE + 2.0D;
    /** Tile ticks heartbeat every server tick; a short grace survives ordinary tick ordering. */
    private static final long SENSOR_HEARTBEAT_GRACE_TICKS = 3L;

    /**
     * Spatial gate for the expensive non-player continuity scanner.
     *
     * Before v322 every moving mob/item/projectile/cube in every loaded chunk paid the Morality
     * Sensor sweep cost even when no ENTITIES-mode sensor existed nearby. The controller tile now
     * heartbeats its chunk only while an enabled ENTITIES-mode beam exists, so unrelated entities
     * return before allocating continuity state or scanning world blocks.
     */
    private static final Map<World, Map<Long, Map<Long, Long>>> ACTIVE_ENTITY_SENSOR_CHUNKS =
            new ConcurrentHashMap<>();

    /** Final state from the preceding server tick, including between-tick moves. */
    private static final Map<UUID, PreviousEntityState> PREVIOUS_FINAL_STATES = new ConcurrentHashMap<>();
    /** Exact state captured at ServerWorld entity-tick HEAD. */
    private static final Map<UUID, EntityTickStart> ACTIVE_TICK_STARTS = new ConcurrentHashMap<>();
    /** Exact completed non-portal movement segment for the current server game tick. */
    private static final Map<UUID, ContinuousEntitySegment> CONTINUOUS_SEGMENTS = new ConcurrentHashMap<>();
    /** Successful PortalMod teleports are discontinuities, never world-space sweeps. */
    private static final Map<UUID, PortalDiscontinuity> PORTAL_DISCONTINUITIES = new ConcurrentHashMap<>();
    /** Weakly remembered controllers let a portal clear a partial entrance pass immediately. */
    private static final Map<UUID, Map<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>>> SENSOR_CONTROLLERS =
            new ConcurrentHashMap<>();
    /** Last server tick observed for bounded cleanup of transient entity UUIDs. */
    private static final Map<UUID, EntityActivity> LAST_ACTIVITY = new ConcurrentHashMap<>();

    private static volatile long lastCleanupGameTime = Long.MIN_VALUE;

    private FastFieldEntityTickHandler() {
    }

    /**
     * Called by a loaded Morality Sensor controller once per server tick.
     * Only an enabled, structurally complete ENTITIES-mode beam should pass active=true.
     */
    public static void updateEntitySensorPresence(World world, BlockPos controllerPos, boolean active) {
        if (world == null || world.isClientSide || controllerPos == null) return;

        long chunkKey = chunkKey(controllerPos.getX() >> 4, controllerPos.getZ() >> 4);
        long posKey = controllerPos.asLong();

        if (!active) {
            Map<Long, Map<Long, Long>> worldIndex = ACTIVE_ENTITY_SENSOR_CHUNKS.get(world);
            if (worldIndex == null) return;
            Map<Long, Long> bucket = worldIndex.get(chunkKey);
            if (bucket != null) {
                bucket.remove(posKey);
                if (bucket.isEmpty()) worldIndex.remove(chunkKey);
            }
            if (worldIndex.isEmpty()) ACTIVE_ENTITY_SENSOR_CHUNKS.remove(world, worldIndex);
            return;
        }

        Map<Long, Map<Long, Long>> worldIndex = ACTIVE_ENTITY_SENSOR_CHUNKS.computeIfAbsent(
                world, ignored -> new ConcurrentHashMap<>());
        Map<Long, Long> bucket = worldIndex.computeIfAbsent(
                chunkKey, ignored -> new ConcurrentHashMap<>());
        bucket.put(posKey, world.getGameTime());
    }

    private static boolean hasActiveEntitySensors(World world) {
        if (world == null) return false;
        Map<Long, Map<Long, Long>> worldIndex = ACTIVE_ENTITY_SENSOR_CHUNKS.get(world);
        return worldIndex != null && !worldIndex.isEmpty();
    }

    private static boolean hasPotentialEntitySensorNear(World world,
                                                        AxisAlignedBB entityBox,
                                                        double movementAllowance) {
        if (world == null || entityBox == null) return false;
        Map<Long, Map<Long, Long>> worldIndex = ACTIVE_ENTITY_SENSOR_CHUNKS.get(world);
        if (worldIndex == null || worldIndex.isEmpty()) return false;

        double extra = SENSOR_CONTROLLER_REACH
                + Math.min(16.0D, Math.max(0.0D, movementAllowance));
        AxisAlignedBB query = entityBox.inflate(extra);
        int minChunkX = MathHelper.floor(query.minX) >> 4;
        int minChunkZ = MathHelper.floor(query.minZ) >> 4;
        int maxChunkX = MathHelper.floor(query.maxX) >> 4;
        int maxChunkZ = MathHelper.floor(query.maxZ) >> 4;
        long now = world.getGameTime();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                long key = chunkKey(chunkX, chunkZ);
                Map<Long, Long> bucket = worldIndex.get(key);
                if (bucket == null || bucket.isEmpty()) continue;

                boolean live = false;
                for (Map.Entry<Long, Long> entry : bucket.entrySet()) {
                    Long heartbeat = entry.getValue();
                    if (heartbeat == null || now - heartbeat > SENSOR_HEARTBEAT_GRACE_TICKS) {
                        bucket.remove(entry.getKey(), heartbeat);
                    } else {
                        live = true;
                    }
                }
                if (bucket.isEmpty()) worldIndex.remove(key, bucket);
                if (live) return true;
            }
        }

        if (worldIndex.isEmpty()) ACTIVE_ENTITY_SENSOR_CHUNKS.remove(world, worldIndex);
        return false;
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long)chunkX & 0xFFFFFFFFL) | (((long)chunkZ & 0xFFFFFFFFL) << 32);
    }

    private static void clearEntityTracking(UUID entityId) {
        if (entityId == null) return;
        PREVIOUS_FINAL_STATES.remove(entityId);
        ACTIVE_TICK_STARTS.remove(entityId);
        CONTINUOUS_SEGMENTS.remove(entityId);
        PORTAL_DISCONTINUITIES.remove(entityId);
        SENSOR_CONTROLLERS.remove(entityId);
        LAST_ACTIVITY.remove(entityId);
    }

    /**
     * Far-away entities are normally completely untracked.  LAST_ACTIVITY is the sentinel written
     * whenever any continuity state is armed, so do not hammer all six ConcurrentHashMaps with
     * remove() calls every tick for every unrelated mob/item/projectile in the world.
     */
    private static void clearEntityTrackingIfPresent(UUID entityId) {
        if (entityId == null) return;
        if (LAST_ACTIVITY.remove(entityId) == null) return;
        PREVIOUS_FINAL_STATES.remove(entityId);
        ACTIVE_TICK_STARTS.remove(entityId);
        CONTINUOUS_SEGMENTS.remove(entityId);
        PORTAL_DISCONTINUITIES.remove(entityId);
        SENSOR_CONTROLLERS.remove(entityId);
    }

    /**
     * Drops every continuity/sensor reference owned by a world that is being detached.
     *
     * These maps are intentionally static because the fast-field hooks are global, but several of
     * their values (and ACTIVE_ENTITY_SENSOR_CHUNKS' key) strongly reference World.  Without an
     * explicit unload path, save-and-quit/reload cycles can retain an entire old ServerWorld until
     * its UUID entries happen to age out in a different world -- which may never happen when the
     * new world's game time is lower than the old one's.
     */
    public static void clearWorld(World world) {
        if (world == null) return;

        ACTIVE_ENTITY_SENSOR_CHUNKS.remove(world);

        java.util.HashSet<UUID> owned = new java.util.HashSet<>();
        for (Map.Entry<UUID, PreviousEntityState> entry : PREVIOUS_FINAL_STATES.entrySet()) {
            PreviousEntityState state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, EntityTickStart> entry : ACTIVE_TICK_STARTS.entrySet()) {
            EntityTickStart state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, ContinuousEntitySegment> entry : CONTINUOUS_SEGMENTS.entrySet()) {
            ContinuousEntitySegment state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, PortalDiscontinuity> entry : PORTAL_DISCONTINUITIES.entrySet()) {
            PortalDiscontinuity state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (Map.Entry<UUID, EntityActivity> entry : LAST_ACTIVITY.entrySet()) {
            EntityActivity state = entry.getValue();
            if (state != null && state.world == world) owned.add(entry.getKey());
        }
        for (UUID entityId : owned) clearEntityTracking(entityId);

        // A new world may begin at the same/lower game time. Force its first eligible cleanup pass
        // to establish a fresh baseline rather than inheriting the detached world's timestamp.
        lastCleanupGameTime = Long.MIN_VALUE;
    }

    /** Called from the dedicated ServerWorld mixin before the entity's complete tick. */
    public static void beforeEntityTick(Entity entity) {
        if (!isEligibleTarget(entity)) return;
        World world = entity.level;
        // Common case: no enabled ENTITIES-mode Morality Sensor exists in this dimension.
        if (!hasActiveEntitySensors(world)) return;

        AxisAlignedBB currentBox = entity.getBoundingBox();
        if (!hasPotentialEntitySensorNear(
                world, currentBox, entity.getDeltaMovement().length())) {
            // The global ServerWorld hook is intentionally almost free outside sensor areas.
            clearEntityTrackingIfPresent(entity.getUUID());
            return;
        }

        UUID entityId = entity.getUUID();
        long gameTime = world.getGameTime();
        Vector3d currentPosition = entity.position();

        PreviousEntityState previousFinal = PREVIOUS_FINAL_STATES.get(entityId);
        if (previousFinal != null
                && previousFinal.world == world
                && previousFinal.gameTime + 1L == gameTime
                && previousFinal.position.distanceToSqr(currentPosition) > 1.0E-8D) {
            if (discardPendingPortalBaseline(entity)) {
                CONTINUOUS_SEGMENTS.remove(entityId);
            } else if (isContinuousMovement(
                    entity, previousFinal.position, currentPosition, previousFinal.velocity)) {
                CONTINUOUS_SEGMENTS.put(entityId,
                        new ContinuousEntitySegment(
                                world, gameTime, previousFinal.boundingBox, currentBox));
                scanSweptPath(entity, previousFinal.boundingBox, currentBox);
            } else {
                CONTINUOUS_SEGMENTS.remove(entityId);
            }
        }

        ACTIVE_TICK_STARTS.put(entityId,
                new EntityTickStart(
                        world, gameTime, currentPosition, currentBox,
                        entity.getDeltaMovement().length()));
        LAST_ACTIVITY.put(entityId, new EntityActivity(world, gameTime));
    }

    /** Called from the dedicated ServerWorld mixin after the entity's complete tick. */
    public static void afterEntityTick(Entity entity) {
        if (entity == null || ACTIVE_TICK_STARTS.isEmpty()) return;

        UUID entityId = entity.getUUID();
        EntityTickStart start = ACTIVE_TICK_STARTS.remove(entityId);
        if (start == null) return;

        if (!isEligibleTarget(entity) || start.world != entity.level) {
            clearEntityTracking(entityId);
            return;
        }

        World world = entity.level;
        long gameTime = world.getGameTime();
        LAST_ACTIVITY.put(entityId, new EntityActivity(world, gameTime));
        cleanupOldState(world, gameTime);

        AxisAlignedBB currentBox = entity.getBoundingBox();
        Vector3d currentPosition = entity.position();
        PREVIOUS_FINAL_STATES.put(entityId,
                new PreviousEntityState(
                        world, gameTime, currentPosition, currentBox,
                        entity.getDeltaMovement().length()));

        if (consumePortalDiscontinuity(entity, start.position, currentPosition)) {
            CONTINUOUS_SEGMENTS.remove(entityId);
            return;
        }

        double movementSqr = start.position.distanceToSqr(currentPosition);
        if (movementSqr < 1.0E-8D) {
            // Stationary targets are already covered by the sensor tile's exact final-volume scan; avoid a world block sweep for every idle entity.
            CONTINUOUS_SEGMENTS.remove(entityId);
            return;
        }

        if (!isContinuousMovement(
                entity, start.position, currentPosition, start.velocity)) {
            CONTINUOUS_SEGMENTS.remove(entityId);
            return;
        }

        ContinuousEntitySegment segment = new ContinuousEntitySegment(
                world, gameTime, start.boundingBox, currentBox);
        CONTINUOUS_SEGMENTS.put(entityId, segment);
        scanSweptPath(entity, start.boundingBox, currentBox);
    }

    /** Called only after PortalMod reports a successful non-player portal teleport. */
    public static void markPortalTeleport(Entity entity) {
        if (!isEligibleTarget(entity)
                || !hasPotentialEntitySensorNear(
                        entity.level, entity.getBoundingBox(), 16.0D)) {
            return;
        }

        UUID entityId = entity.getUUID();
        LAST_ACTIVITY.put(entityId,
                new EntityActivity(entity.level, entity.level.getGameTime()));
        PORTAL_DISCONTINUITIES.put(entityId,
                new PortalDiscontinuity(entity.level, entity.level.getGameTime(), entity.position()));
        CONTINUOUS_SEGMENTS.remove(entityId);
        clearTrackedSensorCrossings(entityId);
    }

    public static boolean isPortalSensorGuardActive(Entity entity) {
        if (entity == null || entity.level == null) return false;
        PortalDiscontinuity discontinuity = PORTAL_DISCONTINUITIES.get(entity.getUUID());
        if (discontinuity == null) return false;
        if (discontinuity.world != entity.level) {
            PORTAL_DISCONTINUITIES.remove(entity.getUUID(), discontinuity);
            return false;
        }
        long age = entity.level.getGameTime() - discontinuity.gameTime;
        return age >= 0L && age <= 4L;
    }

    public static boolean isPortalSensorGuardActive(World world, UUID entityId) {
        if (world == null || entityId == null) return false;
        PortalDiscontinuity discontinuity = PORTAL_DISCONTINUITIES.get(entityId);
        if (discontinuity == null) return false;
        if (discontinuity.world != world) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }
        long age = world.getGameTime() - discontinuity.gameTime;
        if (age < 0L || age > 4L) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }
        return true;
    }

    /** Returns the exact center immediately before the current continuous movement. */
    public static Vector3d getContinuousPreviousCenter(Entity entity) {
        if (!isEligibleTarget(entity) || isPortalSensorGuardActive(entity)) return null;

        UUID entityId = entity.getUUID();
        EntityTickStart active = ACTIVE_TICK_STARTS.get(entityId);
        if (active != null && active.world == entity.level
                && active.gameTime == entity.level.getGameTime()) {
            Vector3d previousCenter = active.boundingBox.getCenter();
            Vector3d currentCenter = entity.getBoundingBox().getCenter();
            if (previousCenter.distanceToSqr(currentCenter) > 1.0E-8D) {
                return previousCenter;
            }
        }

        ContinuousEntitySegment segment = CONTINUOUS_SEGMENTS.get(entityId);
        if (segment == null
                || segment.world != entity.level
                || segment.gameTime != entity.level.getGameTime()) {
            return null;
        }

        Vector3d currentCenter = entity.getBoundingBox().getCenter();
        Vector3d recordedCurrentCenter = segment.currentBox.getCenter();
        if (recordedCurrentCenter.distanceToSqr(currentCenter) > 1.0E-4D) {
            return null;
        }

        Vector3d previousCenter = segment.previousBox.getCenter();
        return previousCenter.distanceToSqr(recordedCurrentCenter) < 1.0E-8D
                ? null : previousCenter;
    }

    public static void rememberSensorController(Entity entity,
                                                MoralitySensorEmitterTileEntity controller) {
        if (!isEligibleTarget(entity) || controller == null) return;
        BlockPos controllerPos = controller.getBlockPos();

        SENSOR_CONTROLLERS
                .computeIfAbsent(entity.getUUID(), ignored -> new ConcurrentHashMap<>())
                .put(controllerPos, new WeakReference<>(controller));
    }

    private static boolean discardPendingPortalBaseline(Entity entity) {
        if (entity == null || entity.level == null) return false;
        UUID entityId = entity.getUUID();
        PortalDiscontinuity discontinuity = PORTAL_DISCONTINUITIES.get(entityId);
        if (discontinuity == null) return false;
        if (discontinuity.world != entity.level) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }

        long age = entity.level.getGameTime() - discontinuity.gameTime;
        if (age < 0L || age > 4L) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }

        PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
        CONTINUOUS_SEGMENTS.remove(entityId);
        clearTrackedSensorCrossings(entityId);
        return true;
    }

    private static boolean consumePortalDiscontinuity(Entity entity,
                                                        Vector3d previousPosition,
                                                        Vector3d currentPosition) {
        UUID entityId = entity.getUUID();
        PortalDiscontinuity discontinuity = PORTAL_DISCONTINUITIES.get(entityId);
        if (discontinuity == null) return false;
        if (discontinuity.world != entity.level) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }

        long age = entity.level.getGameTime() - discontinuity.gameTime;
        if (age < 0L || age > 4L) {
            PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
            return false;
        }

        double observedMovementSqr = previousPosition.distanceToSqr(currentPosition);
        double movementSinceMarkerSqr = discontinuity.positionAtMark.distanceToSqr(currentPosition);
        // Non-player portal travel is marked from the real server teleport call.
        if (age > 0L
                && movementSinceMarkerSqr < 1.0E-4D
                && observedMovementSqr < 0.0625D) {
            return false;
        }

        PORTAL_DISCONTINUITIES.remove(entityId, discontinuity);
        CONTINUOUS_SEGMENTS.remove(entityId);
        clearTrackedSensorCrossings(entityId);
        return true;
    }

    private static boolean isContinuousMovement(Entity entity,
                                                 Vector3d previousPosition,
                                                 Vector3d currentPosition,
                                                 double priorVelocity) {
        double movementSqr = previousPosition.distanceToSqr(currentPosition);
        if (movementSqr <= MAX_CONTINUOUS_SCAN_DISTANCE_SQR) {
            return true;
        }
        if (movementSqr > MAX_MOMENTUM_SCAN_DISTANCE_SQR) {
            return false;
        }

        // Large command/teleport jumps have little matching velocity.
        double observedDistance = Math.sqrt(movementSqr);
        double velocity = Math.max(priorVelocity, entity.getDeltaMovement().length());
        if (velocity < 0.25D) return false;
        double velocityBackedAllowance = Math.max(16.0D, velocity * 3.0D + 2.0D);
        return observedDistance <= velocityBackedAllowance;
    }

    private static void scanSweptPath(Entity entity,
                                      AxisAlignedBB previousBox,
                                      AxisAlignedBB currentBox) {
        Vector3d previousCenter = previousBox.getCenter();
        Vector3d currentCenter = currentBox.getCenter();
        double maxAxisDistance = Math.max(
                Math.abs(currentCenter.x - previousCenter.x),
                Math.max(Math.abs(currentCenter.y - previousCenter.y),
                        Math.abs(currentCenter.z - previousCenter.z)));
        int segmentCount = Math.max(1,
                (int) Math.ceil(maxAxisDistance / MAX_SWEEP_SEGMENT_AXIS_LENGTH));

        java.util.Set<BlockPos> visitedCells = new java.util.HashSet<>();
        java.util.Set<BlockPos> handledControllers = new java.util.HashSet<>();
        World world = entity.level;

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
                        MoralitySensorEmitterTileEntity controller;

                        if (block instanceof MoralitySensorFieldBlock) {
                            controller = ((MoralitySensorFieldBlock)block)
                                    .findController(world, pos, state);
                        } else if (block instanceof MoralitySensorEmitterBlock) {
                            if (!state.getValue(MoralitySensorEmitterBlock.ACTIVE)) continue;
                            controller = ((MoralitySensorEmitterBlock)block)
                                    .findController(world, pos, state);
                        } else {
                            continue;
                        }

                        AxisAlignedBB cell = sensorDetectionBox(block, state, pos);
                        if (!sweptEntityIntersects(previousBox, currentBox, cell)) continue;

                        if (controller == null) continue;
                        BlockPos controllerPos = controller.getBlockPos();
                        if (controllerPos != null && !handledControllers.add(controllerPos)) continue;
                        rememberSensorController(entity, controller);
                        controller.onEntitySweptThrough(entity, previousBox.getCenter());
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

    private static void clearTrackedSensorCrossings(UUID entityId) {
        Map<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>> controllers =
                SENSOR_CONTROLLERS.get(entityId);
        if (controllers == null || controllers.isEmpty()) return;

        for (Map.Entry<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>> entry
                : controllers.entrySet()) {
            WeakReference<MoralitySensorEmitterTileEntity> reference = entry.getValue();
            MoralitySensorEmitterTileEntity controller =
                    reference == null ? null : reference.get();
            if (controller == null || controller.isRemoved()) {
                controllers.remove(entry.getKey(), reference);
                continue;
            }
            controller.clearEntityCrossing(entityId);
        }
    }

    private static AxisAlignedBB sensorDetectionBox(Block block,
                                                     BlockState state,
                                                     BlockPos pos) {
        net.minecraft.util.math.shapes.VoxelShape shape = null;
        if (block instanceof MoralitySensorEmitterBlock) {
            shape = ((MoralitySensorEmitterBlock)block).getFieldShape(state);
        } else if (block instanceof MoralitySensorFieldBlock) {
            shape = ((MoralitySensorFieldBlock)block).getFieldShape(state);
        }

        AxisAlignedBB field = shape == null || shape.isEmpty()
                ? new AxisAlignedBB(pos)
                : shape.bounds().move(pos);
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

    private static boolean sweptEntityIntersects(AxisAlignedBB previousBox,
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
        AxisAlignedBB expanded = new AxisAlignedBB(
                fieldBox.minX - halfX,
                fieldBox.minY - halfY,
                fieldBox.minZ - halfZ,
                fieldBox.maxX + halfX,
                fieldBox.maxY + halfY,
                fieldBox.maxZ + halfZ);

        return expanded.contains(previousCenter)
                || expanded.contains(currentCenter)
                || expanded.clip(previousCenter, currentCenter).isPresent();
    }

    private static boolean isEligibleTarget(Entity entity) {
        return entity != null
                && entity.level != null
                && !entity.level.isClientSide
                && !(entity instanceof PlayerEntity)
                && entity.isAlive()
                && !entity.isSpectator();
    }

    private static void cleanupOldState(World world, long gameTime) {
        if (lastCleanupGameTime == gameTime || gameTime % 100L != 0L) return;
        lastCleanupGameTime = gameTime;

        for (Map.Entry<UUID, ContinuousEntitySegment> entry : CONTINUOUS_SEGMENTS.entrySet()) {
            ContinuousEntitySegment segment = entry.getValue();
            if (segment == null
                    || (segment.world == world && gameTime - segment.gameTime > 2L)) {
                CONTINUOUS_SEGMENTS.remove(entry.getKey(), segment);
            }
        }

        for (Map.Entry<UUID, PortalDiscontinuity> entry : PORTAL_DISCONTINUITIES.entrySet()) {
            PortalDiscontinuity discontinuity = entry.getValue();
            if (discontinuity == null
                    || (discontinuity.world == world
                    && gameTime - discontinuity.gameTime > 4L)) {
                PORTAL_DISCONTINUITIES.remove(entry.getKey(), discontinuity);
            }
        }

        for (Map.Entry<UUID, EntityActivity> entry : LAST_ACTIVITY.entrySet()) {
            EntityActivity activity = entry.getValue();
            if (activity == null || (activity.world == world && gameTime - activity.gameTime > 200L)) {
                UUID entityId = entry.getKey();
                LAST_ACTIVITY.remove(entityId, activity);
                PREVIOUS_FINAL_STATES.remove(entityId);
                ACTIVE_TICK_STARTS.remove(entityId);
                CONTINUOUS_SEGMENTS.remove(entityId);
                PORTAL_DISCONTINUITIES.remove(entityId);
                SENSOR_CONTROLLERS.remove(entityId);
            }
        }

        for (Map.Entry<UUID, Map<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>>> entry
                : SENSOR_CONTROLLERS.entrySet()) {
            Map<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>> controllers = entry.getValue();
            if (controllers == null) {
                SENSOR_CONTROLLERS.remove(entry.getKey());
                continue;
            }
            for (Map.Entry<BlockPos, WeakReference<MoralitySensorEmitterTileEntity>> controllerEntry
                    : controllers.entrySet()) {
                WeakReference<MoralitySensorEmitterTileEntity> reference = controllerEntry.getValue();
                if (reference == null || reference.get() == null || reference.get().isRemoved()) {
                    controllers.remove(controllerEntry.getKey(), reference);
                }
            }
            if (controllers.isEmpty()) {
                SENSOR_CONTROLLERS.remove(entry.getKey(), controllers);
            }
        }
    }

    private static final class PreviousEntityState {
        final World world;
        final long gameTime;
        final Vector3d position;
        final AxisAlignedBB boundingBox;
        final double velocity;

        PreviousEntityState(World world,
                            long gameTime,
                            Vector3d position,
                            AxisAlignedBB boundingBox,
                            double velocity) {
            this.world = world;
            this.gameTime = gameTime;
            this.position = position;
            this.boundingBox = boundingBox;
            this.velocity = velocity;
        }
    }

    private static final class EntityActivity {
        final World world;
        final long gameTime;

        EntityActivity(World world, long gameTime) {
            this.world = world;
            this.gameTime = gameTime;
        }
    }

    private static final class EntityTickStart {
        final World world;
        final long gameTime;
        final Vector3d position;
        final AxisAlignedBB boundingBox;
        final double velocity;

        EntityTickStart(World world,
                        long gameTime,
                        Vector3d position,
                        AxisAlignedBB boundingBox,
                        double velocity) {
            this.world = world;
            this.gameTime = gameTime;
            this.position = position;
            this.boundingBox = boundingBox;
            this.velocity = velocity;
        }
    }

    private static final class ContinuousEntitySegment {
        final World world;
        final long gameTime;
        final AxisAlignedBB previousBox;
        final AxisAlignedBB currentBox;

        ContinuousEntitySegment(World world,
                                long gameTime,
                                AxisAlignedBB previousBox,
                                AxisAlignedBB currentBox) {
            this.world = world;
            this.gameTime = gameTime;
            this.previousBox = previousBox;
            this.currentBox = currentBox;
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
