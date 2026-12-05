package net.glacier.common.sorted.laser;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.AntlineActivated;
import net.portalmod.common.sorted.antline.AntlineActivator;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineConnector;
import net.portalmod.common.sorted.antline.AntlineTileEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** PortalMod-button-style antline bridge for Glacier laser elements. */
public final class LaserAntlineUtil {
    private LaserAntlineUtil() {}

    /* Crash guard: Neighbor updates can call LaserCatcherBlock.neighborChanged(), which then calls back here. */
    private static final ThreadLocal<Boolean> ANTLINE_UPDATE_ACTIVE =
            ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * Removes only the Antline face physically mounted to a laser block being removed. This is
     * deliberately separate from signal topology: a multi-face Antline keeps its other faces, while
     * a one-face dot drops normally instead of surviving as an orphan above/alongside the removed
     * emitter or catcher.
     */
    public static void removeAntlinesMountedOnLaserBlock(World world, BlockPos sourcePos) {
        if (world == null || world.isClientSide || sourcePos == null) return;

        for (Direction outward : Direction.values()) {
            BlockPos antlinePos = sourcePos.relative(outward);
            BlockState antlineState = world.getBlockState(antlinePos);
            if (!(antlineState.getBlock() instanceof AntlineBlock)) continue;

            TileEntity tile = world.getBlockEntity(antlinePos);
            if (!(tile instanceof AntlineTileEntity)) continue;

            Direction mountedSide = outward.getOpposite();
            AntlineTileEntity.SideMap sideMap = ((AntlineTileEntity) tile).getSideMap();
            if (sideMap == null || !sideMap.hasSide(mountedSide) || sideMap.get(mountedSide).isEmpty()) continue;

            ((AntlineBlock) antlineState.getBlock()).breakDot(
                    antlineState, world, antlinePos, null, mountedSide);
        }
    }

    public static void updateAntlineNeighbors(World world, BlockPos sourcePos, Block sourceBlock) {
        if (world == null || world.isClientSide || sourcePos == null || sourceBlock == null) return;

        if (Boolean.TRUE.equals(ANTLINE_UPDATE_ACTIVE.get())) {
            return;
        }

        ANTLINE_UPDATE_ACTIVE.set(Boolean.TRUE);
        try {
            BlockState sourceState = world.getBlockState(sourcePos);
            Direction facing = getFacing(sourceState);

            /* Follow the PortalMod sensor/button-style update path instead of spamming world.updateNeighborsAt(...). */
            Set<BlockPos> visited = new HashSet<>();
            ArrayList<BlockPos> queue = new ArrayList<>();

            /* Do NOT scan a loose radius around the laser block. */
            if (facing != null && sourceState.getBlock() instanceof LaserEmitterBlock
                    && !(sourceState.getBlock() instanceof WallLaserEmitterBlock)) {
                clearLegacyEmitterFrontHubConnections(world, sourcePos.relative(facing), facing);
            }
            collectDirectAntlinesTouchingLaserBlock(world, sourcePos, sourceState, queue, visited);
            if (facing != null && exposesFrontVirtualAntlineHub(sourceState)) {
                /* Full-block protruding laser hardware exposes a virtual wiring hub one block in front of the beam face. */
                collectAntlinesAroundFrontVirtualHub(world, sourcePos.relative(facing), facing, queue, visited);
            }

            for (int index = 0; index < queue.size() && index < 1024; index++) {
                BlockPos antlinePos = queue.get(index);
                BlockState antlineState = world.getBlockState(antlinePos);
                if (!(antlineState.getBlock() instanceof AntlineBlock)) continue;

                refreshAntlineAndPropagate(world, antlinePos, antlineState, false);
                collectConnectedAntlineNeighbors(world, antlinePos, queue, visited);
            }

            // Lightweight visual/client wakeup only.
            world.blockUpdated(sourcePos, sourceBlock);
            if (facing != null && exposesFrontVirtualAntlineHub(sourceState)) {
                world.blockUpdated(sourcePos.relative(facing), sourceBlock);
            }
        } finally {
            ANTLINE_UPDATE_ACTIVE.set(Boolean.FALSE);
        }
    }

    private static void wakeVirtualPlane(World world,
                                         BlockPos virtualCenter,
                                         Direction sideDir,
                                         BlockPos sourcePos,
                                         BlockState sourceState,
                                         Block sourceBlock) {
        // Kept for compatibility with older call sites/overlays.
        if (world == null || world.isClientSide || virtualCenter == null || sideDir == null) return;
        world.blockUpdated(virtualCenter, sourceBlock);

        for (Direction connectionDirection : Direction.values()) {
            if (connectionDirection.getAxis() == sideDir.getAxis()) continue;

            BlockPos antlinePos = virtualCenter.relative(connectionDirection.getOpposite());
            refreshFromAntlineTowardVirtualOrRealSource(world, antlinePos, connectionDirection, sourcePos, sourceState);
        }
    }

    public static void repowerFromNearbyLaserSources(World world, BlockPos antlinePos) {
        if (world == null || antlinePos == null || world.isClientSide) return;
        if (ANTLINE_UPDATE_ACTIVE.get()) return;

        for (Direction direction : Direction.values()) {
            BlockPos possibleSource = antlinePos.relative(direction);
            BlockState state = world.getBlockState(possibleSource);
            if (!isPoweredLaserSource(state)) continue;

            Direction towardAntline = direction.getOpposite();
            if (isDirectLaserConnectorSide(state, towardAntline)
                    || isFrontVirtualHubConnection(world, possibleSource, state, antlinePos)) {
                updateAntlineNeighbors(world, possibleSource, state.getBlock());
            }
        }
    }

    private static boolean isFrontVirtualHubConnection(World world, BlockPos sourcePos, BlockState sourceState, BlockPos antlinePos) {
        Direction facing = getLaserFacing(sourceState);
        if (facing == null) return false;

        if (!exposesFrontVirtualAntlineHub(sourceState)) return false;

        BlockPos frontHub = sourcePos.relative(facing);
        for (Direction connectionDirection : Direction.values()) {
            if (connectionDirection.getAxis() == facing.getAxis()) continue;
            if (frontHub.relative(connectionDirection.getOpposite()).equals(antlinePos)) {
                return true;
            }
        }
        return false;
    }

    private static Direction getLaserFacing(BlockState state) {
        if (state == null) return null;
        if (state.hasProperty(LaserEmitterBlock.FACING)) {
            return state.getValue(LaserEmitterBlock.FACING);
        }
        if (state.hasProperty(LaserCatcherBlock.FACING)) {
            return state.getValue(LaserCatcherBlock.FACING);
        }
        if (state.hasProperty(LaserRelayBlock.FACING)) {
            return state.getValue(LaserRelayBlock.FACING);
        }
        return null;
    }

    private static boolean isPoweredLaserSource(BlockState state) {
        if (state == null) return false;
        if (state.hasProperty(LaserEmitterBlock.POWERED)) {
            return state.getValue(LaserEmitterBlock.POWERED);
        }
        if (state.hasProperty(LaserCatcherBlock.ENABLED)) {
            return state.getValue(LaserCatcherBlock.ENABLED);
        }
        if (state.hasProperty(LaserRelayBlock.ENABLED)) {
            return state.getValue(LaserRelayBlock.ENABLED);
        }
        return false;
    }


    /** Removes stale v300-v328 one-block-ahead emitter branches from existing saved Antline side data. */
    private static void clearLegacyEmitterFrontHubConnections(World world,
                                                               BlockPos oldFrontHub,
                                                               Direction facing) {
        if (world == null || world.isClientSide || oldFrontHub == null || facing == null) return;

        for (Direction connectionDirection : Direction.values()) {
            if (connectionDirection.getAxis() == facing.getAxis()) continue;
            BlockPos antlinePos = oldFrontHub.relative(connectionDirection.getOpposite());
            BlockState state = world.getBlockState(antlinePos);
            if (!(state.getBlock() instanceof AntlineBlock)) continue;
            TileEntity tile = world.getBlockEntity(antlinePos);
            if (!(tile instanceof AntlineTileEntity)) continue;

            AntlineBlock block = (AntlineBlock)state.getBlock();
            AntlineTileEntity antline = (AntlineTileEntity)tile;
            boolean changed = false;
            for (AntlineTileEntity.Side side : antline.getSideMap().values()) {
                if (side == null || side.isEmpty() || !side.hasConnection(connectionDirection)) continue;
                AntlineBlock.ConnectionType type = AntlineBlock.getConnectionType(
                        world, antlinePos, side.toDirection(), connectionDirection, 20);
                if (type != AntlineBlock.ConnectionType.NONE
                        && type != AntlineBlock.ConnectionType.SELF) {
                    continue;
                }
                side.removeConnection(connectionDirection);
                block.sendUpdatePacket(world, antlinePos, side.toDirection(), antline);
                changed = true;
            }
            if (changed) {
                world.blockUpdated(antlinePos, block);
            }
        }
    }
    private static void collectDirectAntlinesTouchingLaserBlock(World world,
                                                               BlockPos sourcePos,
                                                               BlockState sourceState,
                                                               ArrayList<BlockPos> queue,
                                                               Set<BlockPos> visited) {
        if (world == null || sourcePos == null || sourceState == null || queue == null || visited == null) return;

        for (Direction direction : Direction.values()) {
            if (!isDirectLaserConnectorSide(sourceState, direction)) continue;
            addAntlineIfPresent(world, sourcePos.relative(direction), queue, visited);
        }
    }

    private static void collectAntlinesAroundFrontVirtualHub(World world,
                                                            BlockPos frontHub,
                                                            Direction facing,
                                                            ArrayList<BlockPos> queue,
                                                            Set<BlockPos> visited) {
        if (world == null || frontHub == null || facing == null || queue == null || visited == null) return;

        /* Refresh the four antline positions around the protruding/front virtual hub. */
        for (Direction connectionDirection : Direction.values()) {
            if (connectionDirection.getAxis() == facing.getAxis()) continue;
            addAntlineIfPresent(world, frontHub.relative(connectionDirection.getOpposite()), queue, visited);
        }
    }

    private static void collectConnectedAntlineNeighbors(World world, BlockPos antlinePos, ArrayList<BlockPos> queue, Set<BlockPos> visited) {
        if (world == null || antlinePos == null || queue == null || visited == null) return;

        // Walk the connected antline area so every linked segment re-pulls signal.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) continue;
                    addAntlineIfPresent(world, antlinePos.offset(dx, dy, dz), queue, visited);
                }
            }
        }
    }

    private static void addAntlineIfPresent(World world, BlockPos pos, ArrayList<BlockPos> queue, Set<BlockPos> visited) {
        if (world == null || pos == null || queue == null || visited == null) return;
        if (!visited.add(pos.immutable())) return;

        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof AntlineBlock) {
            queue.add(pos.immutable());
        }
    }

    private static void refreshAntlineAndPropagate(World world, BlockPos antlinePos, BlockState antlineState, boolean forceOff) {
        if (world == null || antlinePos == null || antlineState == null) return;
        if (!(antlineState.getBlock() instanceof AntlineBlock)) return;
        if (!(world.getBlockEntity(antlinePos) instanceof AntlineTileEntity)) return;

        AntlineBlock antlineBlock = (AntlineBlock) antlineState.getBlock();
        AntlineTileEntity antlineTile = (AntlineTileEntity) world.getBlockEntity(antlinePos);

        for (AntlineTileEntity.Side side : antlineTile.getSideMap().values()) {
            if (side == null || side.isEmpty()) continue;

            // PortalMod-native connection/signal recalculation path.
            antlineBlock.sideUpdate(world, side, antlinePos, true, true, null);

            for (Direction connectionDirection : Direction.values()) {
                if (connectionDirection.getAxis() == side.toDirection().getAxis()) continue;
                antlineBlock.sideUpdate(world, side, antlinePos, false, true, connectionDirection);
            }

            boolean propagateActive = !forceOff && side.isActive();
            antlineBlock.recursiveSignalChain(world, side, antlinePos, null, propagateActive, 0);
            world.blockUpdated(antlinePos, antlineBlock);
        }
    }

    public static boolean isLaserElement(BlockState state) {
        return state.getBlock() instanceof LaserEmitterBlock
                || state.getBlock() instanceof LaserCatcherBlock
                || state.getBlock() instanceof LaserRelayBlock;
    }

    public static Direction getFacing(BlockState state) {
        if (state.getBlock() instanceof LaserEmitterBlock) {
            return state.getValue(LaserEmitterBlock.FACING);
        }
        if (state.getBlock() instanceof LaserCatcherBlock) {
            return state.getValue(LaserCatcherBlock.FACING);
        }
        if (state.getBlock() instanceof LaserRelayBlock) {
            return state.getValue(LaserRelayBlock.FACING);
        }
        return null;
    }

    /** Direct real-block laser connector rule. */
    public static boolean isDirectLaserConnectorSide(BlockState state, Direction antlineSideDir) {
        if (state.getBlock() instanceof LaserCatcherBlock && !(state.getBlock() instanceof WallLaserCatcherBlock)) {
            return true;
        }
        Direction facing = getFacing(state);
        if (facing == null) return false;

        /* Full-block emitters use the same all-side physical Antline connection rule as full-block catchers.
         * Wall/protruding emitters keep their mounted/back-side connection rule. Emitters are still sinks,
         * not Antline power sources; this only changes where wiring may attach. */
        if (state.getBlock() instanceof LaserEmitterBlock) {
            return !(state.getBlock() instanceof WallLaserEmitterBlock)
                    || antlineSideDir == facing.getOpposite();
        }

        return antlineSideDir == facing || antlineSideDir == facing.getOpposite();
    }

    private static boolean exposesFrontVirtualAntlineHub(BlockState state) {
        // Full-block emitters now use the same real-block Antline attachment contract as
        // full-block catchers. The old one-block-ahead virtual hub duplicated branches and
        // could make one visible wire resolve as two logical connections.
        return false;
    }

    public static boolean shouldConnectToVirtualLaserHub(World level,
                                                        BlockPos antlinePos,
                                                        Direction sideDir,
                                                        Direction connectionDirection,
                                                        int threshold) {
        if (level == null || antlinePos == null || sideDir == null || connectionDirection == null) return false;

        BlockPos virtualHubPos = antlinePos.relative(connectionDirection);
        BlockPos sourcePos = findVirtualLaserSourcePos(level, virtualHubPos);
        if (sourcePos == null) return false;

        BlockState sourceState = level.getBlockState(sourcePos);
        if (!(sourceState.getBlock() instanceof LaserEmitterBlock)) {
            return true;
        }

        TileEntity tile = level.getBlockEntity(antlinePos);
        if (!(tile instanceof AntlineTileEntity)) return true;

        AntlineTileEntity.Side side = ((AntlineTileEntity) tile).getSideMap().get(sideDir);
        if (side == null || side.isEmpty()) return true;

        /* PortalMod's normal ELEMENT check ignores the connection threshold. */
        if (!side.hasConnection(connectionDirection) && side.countConnections() > threshold) {
            return false;
        }

        /* If this side already forms a straight line that does not use the virtual hub, do not attach the emitter as a side branch. */
        return !hasStraightThroughConnectionExcluding(side, connectionDirection);
    }

    private static boolean hasStraightThroughConnectionExcluding(AntlineTileEntity.Side side, Direction excludedDirection) {
        if (side == null || side.isEmpty() || excludedDirection == null) return false;

        for (Direction direction : Direction.values()) {
            if (direction.getAxis() == side.toDirection().getAxis()) continue;

            Direction opposite = direction.getOpposite();
            if (opposite.getAxis() == side.toDirection().getAxis()) continue;

            if (direction == excludedDirection || opposite == excludedDirection) continue;

            if (side.hasConnection(direction) && side.hasConnection(opposite)) {
                return true;
            }
        }
        return false;
    }

    /** Finds the real laser node for a virtual hub cell. */
    public static BlockState findVirtualLaserSource(World level, BlockPos virtualHubPos) {
        if (level == null || virtualHubPos == null) return null;
        BlockPos sourcePos = findVirtualLaserSourcePos(level, virtualHubPos);
        return sourcePos == null ? null : level.getBlockState(sourcePos);
    }

    public static BlockPos findVirtualLaserSourcePos(World level, BlockPos virtualHubPos) {
        if (level == null || virtualHubPos == null) return null;

        for (Direction offset : Direction.values()) {
            BlockPos candidatePos = virtualHubPos.relative(offset);
            BlockState candidate = level.getBlockState(candidatePos);
            Direction facing = getFacing(candidate);
            if (facing == null) continue;

            /* Only the laser/front block space is a virtual antline hub. */
            if (exposesFrontVirtualAntlineHub(candidate) && candidatePos.relative(facing).equals(virtualHubPos)) {
                return candidatePos;
            }
        }
        return null;
    }

    public static boolean isVirtualLaserHub(World level, BlockPos virtualHubPos) {
        return findVirtualLaserSourcePos(level, virtualHubPos) != null;
    }

    /** Called from the antline sideUpdate mixin. */
    public static void refreshVirtualHubConnectionsFromAntline(World world,
                                                               AntlineBlock antlineBlock,
                                                               AntlineTileEntity.Side side,
                                                               BlockPos antlinePos,
                                                               boolean allowNewConnections,
                                                               boolean shift,
                                                               Direction allowedConnectDirection) {
        if (world == null || world.isClientSide || antlineBlock == null || side == null || side.isEmpty() || antlinePos == null) return;

        TileEntity tile = world.getBlockEntity(antlinePos);
        if (!(tile instanceof AntlineTileEntity)) return;
        AntlineTileEntity antlineTile = (AntlineTileEntity) tile;

        for (Direction connectionDirection : Direction.values()) {
            if (connectionDirection.getAxis() == side.toDirection().getAxis()) continue;

            BlockPos targetPos = antlinePos.relative(connectionDirection);
            BlockPos sourcePos = findVirtualLaserSourcePos(world, targetPos);
            if (sourcePos == null) continue;

            BlockState sourceState = world.getBlockState(sourcePos);
            boolean alreadyConnected = side.hasConnection(connectionDirection);
            boolean virtualConnectAllowed = shouldConnectToVirtualLaserHub(world, antlinePos, side.toDirection(), connectionDirection, shift ? 20 : 1);

            if (!virtualConnectAllowed) {
                if (alreadyConnected) {
                    side.removeConnection(connectionDirection);
                    antlineBlock.sendUpdatePacket(world, antlinePos, side.toDirection(), antlineTile);

                    if (sourceState.getBlock() instanceof LaserEmitterBlock
                            && sourceState.getBlock() instanceof AntlineActivated) {
                        ((AntlineActivated) sourceState.getBlock()).onAntlineActivation(false, sourceState, world, sourcePos);
                    }
                }
                continue;
            }

            boolean canConnect = side.isConnectableWith(connectionDirection)
                    && (allowNewConnections || shift || alreadyConnected || allowedConnectDirection == connectionDirection);

            if (!canConnect) continue;

            if (!alreadyConnected) {
                side.addConnection(connectionDirection);
                antlineBlock.sendUpdatePacket(world, antlinePos, side.toDirection(), antlineTile);
            }

            boolean sourceIsEmitterSink = sourceState.getBlock() instanceof LaserEmitterBlock
                    && sourceState.getBlock() instanceof AntlineActivated;

            /* Laser Emitters are antline-controlled sinks, not antline power sources. */
            if (sourceIsEmitterSink) {
                if (side.hasConnection(connectionDirection)) {
                    ((AntlineActivated) sourceState.getBlock()).onAntlineActivation(side.isActive(), sourceState, world, sourcePos);
                }
                continue;
            }

            boolean active = sourceState.getBlock() instanceof AntlineActivator
                    && ((AntlineActivator) sourceState.getBlock()).isAntlineActive(sourceState);

            // Use the real PortalMod signal propagation once the fake hub connection exists.
            antlineBlock.recursiveSignalChain(world, side, antlinePos, connectionDirection, active, 0);
        }
    }

    /** Called from the AntlineBlock sideUpdate mixin. */
    public static void refreshLaserSourcesNearAntline(World world, BlockPos antlinePos) {
        if (world == null || world.isClientSide || antlinePos == null) return;

        Set<BlockPos> sources = new HashSet<>();

        for (Direction direction : Direction.values()) {
            BlockPos adjacent = antlinePos.relative(direction);
            BlockState adjacentState = world.getBlockState(adjacent);

            if (isLaserElement(adjacentState)) {
                // The direction from the laser source toward this antline block.
                Direction sourceToAntline = direction.getOpposite();
                if (isDirectLaserConnectorSide(adjacentState, sourceToAntline)) {
                    sources.add(adjacent.immutable());
                }
            }

            BlockPos virtualSource = findVirtualLaserSourcePos(world, adjacent);
            if (virtualSource != null) {
                sources.add(virtualSource.immutable());
            }
        }

        for (BlockPos sourcePos : sources) {
            BlockState sourceState = world.getBlockState(sourcePos);
            Block sourceBlock = sourceState.getBlock();
            updateAntlineNeighbors(world, sourcePos, sourceBlock);
        }
    }

    private static void refreshFromAntlineTowardVirtualOrRealSource(World world,
                                                                    BlockPos antlinePos,
                                                                    Direction connectionDirectionToSource,
                                                                    BlockPos sourcePos,
                                                                    BlockState sourceState) {
        BlockState antlineState = world.getBlockState(antlinePos);
        if (!(antlineState.getBlock() instanceof AntlineBlock)) return;
        TileEntity tile = world.getBlockEntity(antlinePos);
        if (!(tile instanceof AntlineTileEntity)) return;

        AntlineBlock antlineBlock = (AntlineBlock) antlineState.getBlock();
        AntlineTileEntity antlineTile = (AntlineTileEntity) tile;

        for (AntlineTileEntity.Side side : antlineTile.getSideMap().values()) {
            if (side == null || side.isEmpty()) continue;
            if (connectionDirectionToSource.getAxis() == side.toDirection().getAxis()) continue;

            // Make the connection directly.
            boolean alreadyConnected = side.hasConnection(connectionDirectionToSource);
            if (!alreadyConnected && side.isConnectableWith(connectionDirectionToSource)) {
                side.addConnection(connectionDirectionToSource);
                antlineBlock.sendUpdatePacket(world, antlinePos, side.toDirection(), antlineTile);
            }

            if (side.hasConnection(connectionDirectionToSource)) {
                if (sourceState.getBlock() instanceof LaserEmitterBlock
                        && sourceState.getBlock() instanceof AntlineActivated) {
                    ((AntlineActivated) sourceState.getBlock()).onAntlineActivation(side.isActive(), sourceState, world, sourcePos);
                    continue;
                }

                boolean active = sourceState.getBlock() instanceof AntlineActivator
                        && ((AntlineActivator) sourceState.getBlock()).isAntlineActive(sourceState);
                antlineBlock.recursiveSignalChain(world, side, antlinePos, connectionDirectionToSource, active, 0);
            }
        }
    }
}
