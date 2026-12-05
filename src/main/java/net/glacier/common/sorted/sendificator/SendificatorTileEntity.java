package net.glacier.common.sorted.sendificator;

import net.glacier.collision.ModelCubeCollisionResolver;

import net.glacier.common.sorted.laser.LaserAntlineUtil;
import net.glacier.common.sorted.laser.LaserEmitterBlock;
import net.glacier.common.sorted.laser.LaserEmitterTileEntity;
import net.glacier.common.sorted.laser.LaserSegment;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.network.GlacierNetwork;
import net.glacier.util.TestElementDisableConfiguration;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineConnector;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.button.QuadBlockCorner;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.init.SoundInit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SendificatorTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    private static final int CHECK_INTERVAL = 2;
    private static final int SEND_COOLDOWN = 8;
    private static final int SEND_ANIMATION_TICKS = 16;
    private static final int SOURCE_FADE_TICKS = 6;
    private static final int TELEPORT_REMAINING_TICKS = 10;
    private static final int ARRIVAL_FADE_TICKS = 6;
    // Portal 2's transfer effect is dense because the speckles are tiny, not because each particle is large.
    private static final RedstoneParticleData SEND_DUST_GREEN = new RedstoneParticleData(0.20F, 1.00F, 0.35F, 0.24F);
    private static final RedstoneParticleData SEND_DUST_YELLOW = new RedstoneParticleData(1.00F, 0.84F, 0.22F, 0.16F);
    private static final RedstoneParticleData SEND_DUST_ORANGE = new RedstoneParticleData(1.00F, 0.48F, 0.16F, 0.14F);
    private static final RedstoneParticleData SEND_DUST_WHITE = new RedstoneParticleData(0.92F, 1.00F, 0.90F, 0.12F);
    private static final int MAX_ANTLINE_NODES = 2048;

    private int cooldown;
    private boolean powered;
    /** One successful transfer per Antline activation, matching Portal 2's latched Sendificator behavior. */
    private boolean sentThisPowerCycle;
    private int sendAnimationTicks;
    private UUID pendingCubeId;
    private Vector3d pendingDestination;
    private BlockPos pendingEmitterPos;
    private AxisAlignedBB pendingSourceParticleBox;
    private AxisAlignedBB pendingDestinationParticleBox;
    private boolean pendingTeleported;
    private boolean pendingFizzleInTransit;

    public SendificatorTileEntity() {
        super(TileEntityTypeInit.SENDIFICATOR.get());
    }

    @Override
    public void tick() {
        World world = this.level;
        if (world == null || world.isClientSide) return;
        if (this.cooldown > 0) this.cooldown--;

        if (this.sendAnimationTicks > 0) {
            tickSendAnimation(world);
            return;
        }

        if (world.getGameTime() % CHECK_INTERVAL != 0L) return;

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof SendificatorBlock)
                || state.getValue(SendificatorBlock.CORNER) != QuadBlockCorner.UP_LEFT) {
            return;
        }

        SendificatorBlock block = (SendificatorBlock) state.getBlock();
        IndicatorInfo info = this.checkIndicators(state, world, this.worldPosition);
        boolean disabled = TestElementDisableConfiguration.isFunctionallyDisabled(state);
        boolean nextPowered = !disabled && info.hasIndicators && info.allIndicatorsActivated;
        if (!nextPowered) {
            this.sentThisPowerCycle = false;
        }
        Cube cube = disabled ? null : findCubeOnTop(world, block, state);
        // The Sendificator itself only reflects its Antline-powered state. A cube merely sitting on
        // the pad should light the cube's own normal ACTIVE glow, just like a PortalMod Super Button.
        boolean visualActive = nextPowered;

        if (nextPowered != this.powered || state.getValue(SendificatorBlock.ACTIVE) != visualActive) {
            this.powered = nextPowered;
            block.setActive(state, world, this.worldPosition, visualActive);
            state = world.getBlockState(this.worldPosition);
            this.setChanged();
        }

        if (!nextPowered || this.sentThisPowerCycle || this.cooldown > 0 || cube == null) return;

        LaserEmitterTileEntity emitter = findConnectedLaserEmitter(world, block, state);
        if (emitter == null) return;

        boolean sourceBlocked = emitter.isSendificatorSourceBlocked();
        Vector3d destination;
        if (sourceBlocked) {
            destination = getBlockedSourceDestination(cube, emitter);
        } else {
            if (emitter.getBeamSegments().isEmpty()) return;
            destination = getSafeLaserEndpoint(cube, emitter);
        }
        if (destination == null) return;

        beginSendAnimation(world, cube, destination, emitter, sourceBlocked);
        this.sentThisPowerCycle = true;
    }

    private void beginSendAnimation(World world, Cube cube, Vector3d destination, LaserEmitterTileEntity emitter,
                                    boolean fizzleInTransit) {
        if (world == null || cube == null || destination == null || emitter == null) return;

        this.pendingCubeId = cube.getUUID();
        this.pendingDestination = destination;
        this.pendingEmitterPos = emitter.getBlockPos().immutable();
        this.pendingSourceParticleBox = cube.getBoundingBox();
        this.pendingTeleported = false;
        this.pendingFizzleInTransit = fizzleInTransit;
        this.sendAnimationTicks = SEND_ANIMATION_TICKS;

        ZeroGravityInertiaState.clear(cube);
        cube.setDeltaMovement(Vector3d.ZERO);
        GravityModCompat.setCubeAngularVelocity(cube, Vector3d.ZERO);
        cube.fallDistance = 0.0F;
        emitter.triggerSendificatorVisual(SEND_ANIMATION_TICKS);
        // Portal 2 timing: the physical cube dissolves quickly, then its source outline lingers
        // while the real cube has already begun rebuilding at the laser endpoint.
        AxisAlignedBB sourceBox = this.pendingSourceParticleBox;
        AxisAlignedBB destinationBox = null;
        if (!fizzleInTransit && sourceBox != null) {
            Vector3d sourceAnchor = cube.position();
            double dx = destination.x - sourceAnchor.x;
            double dy = destination.y - sourceAnchor.y;
            double dz = destination.z - sourceAnchor.z;
            destinationBox = sourceBox.move(dx, dy, dz);
        }
        this.pendingDestinationParticleBox = destinationBox;
        GlacierNetwork.sendSendificatorFade(cube, false, SOURCE_FADE_TICKS, SEND_ANIMATION_TICKS,
                fizzleInTransit ? null : destination, fizzleInTransit ? 0 : SEND_ANIMATION_TICKS - 2,
                sourceBox, destinationBox, cube.yRot, cube.xRot);
        spawnSendificatorParticles(world, cube, destination, true);
        this.setChanged();
    }

    private void tickSendAnimation(World world) {
        if (!(world instanceof ServerWorld) || this.pendingCubeId == null || this.pendingDestination == null) {
            clearSendAnimation();
            return;
        }

        Entity entity = ((ServerWorld) world).getEntity(this.pendingCubeId);
        if (!(entity instanceof Cube) || !entity.isAlive()) {
            clearSendAnimation();
            return;
        }

        Cube cube = (Cube) entity;
        if (cube.isFizzling()) {
            clearSendAnimation();
            return;
        }

        // A cube picked up after the send sequence begins must remain owned by the holder.
        // Cancel before teleport instead of letting the real entity and held-cube renderer diverge.
        if (!this.pendingTeleported && cube.isPassenger()) {
            GlacierNetwork.sendSendificatorFade(cube, true, 2, 0, null, 0,
                    null, null, cube.yRot, cube.xRot);
            this.cooldown = SEND_COOLDOWN;
            clearSendAnimation();
            return;
        }

        // Hold the cube still only while it is physically sitting on the Sendificator.
        // Once it has teleported, the remaining ghost/particle/beam tail is purely visual and
        // the real cube must immediately return to its normal configured physics.
        if (!this.pendingTeleported) {
            cube.setDeltaMovement(Vector3d.ZERO);
            GravityModCompat.setCubeAngularVelocity(cube, Vector3d.ZERO);
            cube.fallDistance = 0.0F;
        }

        // The reference keeps a fine digital haze active through the overlap phase, even after
        // the real cube has already moved to the destination.  Pulse often, but keep each point tiny.
        if (this.sendAnimationTicks % 2 == 0 || this.sendAnimationTicks <= 2) {
            spawnSendificatorParticles(world, cube, this.pendingDestination, false);
        }

        // The reference animation moves the real cube into the laser before the source image is gone.
        // Teleport after the short physical fade, then let the client-side source outline linger for
        // roughly another half-second while the destination cube fades back in.
        if (!this.pendingTeleported && this.sendAnimationTicks <= TELEPORT_REMAINING_TICKS) {
            spawnSendificatorParticles(world, cube, this.pendingDestination, true);

            // If the beam source is obstructed, the cube is lost in transit. By this point the real
            // cube has already completed its short fade-out, so remove it while fully invisible and
            // never send an arrival fade/snap or place the real entity at the laser endpoint.
            boolean lostInTransit = this.pendingFizzleInTransit || isPendingEmitterSourceBlocked(world);
            if (lostInTransit) {
                fizzleCubeInTransit(world, cube);
                this.pendingFizzleInTransit = false;
                this.cooldown = SEND_COOLDOWN;
                clearSendAnimation();
                return;
            }

            // Tell current tracking clients to snap first. Minecraft normally interpolates a large
            // entity position packet, which visually drags the cube from source to destination.
            // The fade packet already supports a destination, so use it as the client-side instant
            // placement target before the server entity move is replicated by vanilla tracking.
            GlacierNetwork.sendSendificatorFade(cube, true, ARRIVAL_FADE_TICKS, 0, this.pendingDestination, 0,
                    null, null, cube.yRot, cube.xRot);
            sendCube(cube, this.pendingDestination);
            this.pendingTeleported = true;
        }

        this.sendAnimationTicks--;
        if (this.sendAnimationTicks > 0) return;

        this.cooldown = SEND_COOLDOWN;
        clearSendAnimation();
    }

    private void clearSendAnimation() {
        this.sendAnimationTicks = 0;
        this.pendingCubeId = null;
        this.pendingDestination = null;
        this.pendingEmitterPos = null;
        this.pendingSourceParticleBox = null;
        this.pendingDestinationParticleBox = null;
        this.pendingTeleported = false;
        this.pendingFizzleInTransit = false;
        this.setChanged();
    }

    private void spawnSendificatorParticles(World world, Cube cube, Vector3d destination, boolean burst) {
        if (!(world instanceof ServerWorld) || cube == null || destination == null) return;
        ServerWorld server = (ServerWorld) world;

        // Keep the source speckles where the cube originally sat after the physical entity has
        // already teleported.  That overlap is visible for several frames in the Portal 2 reference.
        AxisAlignedBB sourceBox = this.pendingSourceParticleBox != null
                ? this.pendingSourceParticleBox
                : cube.getBoundingBox();
        Vector3d source = sourceBox.getCenter();
        Vector3d destinationCenter;
        if (this.pendingDestinationParticleBox != null) {
            destinationCenter = this.pendingDestinationParticleBox.getCenter();
        } else {
            Vector3d centerFromAnchor = cube.getBoundingBox().getCenter().subtract(cube.position());
            destinationCenter = destination.add(centerFromAnchor);
        }

        // Make the Portal 2-style green energy actually visible without turning it into a giant cloud.
        // Key transfer moments throw 30 tiny speckles around each cube position; the in-between
        // pulses use only 8 so the effect stays lively instead of becoming intrusive.
        int greenCount = burst ? 30 : 8;
        int whiteCount = burst ? 1 : 0;
        double spreadX = Math.max(0.09D, sourceBox.getXsize() * 0.24D);
        double spreadY = Math.max(0.09D, sourceBox.getYsize() * 0.24D);
        double spreadZ = Math.max(0.09D, sourceBox.getZsize() * 0.24D);

        // Source and destination stay green/white in the GIF even while the beam begins warming
        // toward yellow.  Their speckle also dies out before the last orange/red beam tail.
        // The white point is deliberately dust instead of END_ROD so it stays tiny.
        boolean cubeCloudActive = burst || this.sendAnimationTicks > 4;
        if (cubeCloudActive) {
            server.sendParticles(SEND_DUST_GREEN,
                    source.x, source.y, source.z,
                    greenCount, spreadX, spreadY, spreadZ, 0.015D);
            if (whiteCount > 0) {
                server.sendParticles(SEND_DUST_WHITE,
                        source.x, source.y, source.z,
                        whiteCount, spreadX * 0.35D, spreadY * 0.35D, spreadZ * 0.35D, 0.0D);
            }

            server.sendParticles(SEND_DUST_GREEN,
                    destinationCenter.x, destinationCenter.y, destinationCenter.z,
                    greenCount, spreadX, spreadY, spreadZ, 0.015D);
            if (whiteCount > 0) {
                server.sendParticles(SEND_DUST_WHITE,
                        destinationCenter.x, destinationCenter.y, destinationCenter.z,
                        whiteCount, 0.025D, 0.025D, 0.025D, 0.0D);
            }
        }

        // Portal 2 has a fine granular haze hugging the active beam.  Sample it often enough to
        // read as a transfer effect, but cap the entire laser to six tiny points per pulse so it
        // never becomes a screen-filling particle trail.
        if (this.pendingEmitterPos != null) {
            TileEntity tile = world.getBlockEntity(this.pendingEmitterPos);
            if (tile instanceof LaserEmitterTileEntity) {
                List<LaserSegment> segments = ((LaserEmitterTileEntity) tile).getBeamSegments();
                RedstoneParticleData beamDust = this.sendAnimationTicks > 8
                        ? SEND_DUST_GREEN
                        : (this.sendAnimationTicks > 3 ? SEND_DUST_YELLOW : SEND_DUST_ORANGE);
                int emitted = 0;
                for (LaserSegment segment : segments) {
                    if (segment == null || segment.length() <= 0.001D) continue;
                    int samples = Math.max(1, Math.min(3, (int) Math.ceil(segment.length() / 4.0D)));
                    for (int sample = 1; sample <= samples && emitted < 6; sample++) {
                        double t = sample / (double) (samples + 1);
                        Vector3d beamStart = segment.getStart();
                        Vector3d beamEnd = segment.getEnd();
                        Vector3d point = new Vector3d(
                                beamStart.x + (beamEnd.x - beamStart.x) * t,
                                beamStart.y + (beamEnd.y - beamStart.y) * t,
                                beamStart.z + (beamEnd.z - beamStart.z) * t);
                        server.sendParticles(beamDust,
                                point.x, point.y, point.z,
                                1, 0.012D, 0.012D, 0.012D, 0.0D);
                        emitted++;
                    }
                    if (emitted >= 6) break;
                }
            }
        }
    }

    private Cube findCubeOnTop(World world, SendificatorBlock block, BlockState state) {
        AxisAlignedBB trigger = block.getCubeTrigger(state, this.worldPosition);
        if (trigger == null) return null;

        Vector3d center = trigger.getCenter();
        return world.getEntitiesOfClass(Cube.class, trigger,
                        cube -> cube != null && cube.isAlive() && !cube.isFizzling() && !cube.isPassenger())
                .stream()
                .min(Comparator.comparingDouble(cube -> cube.position().distanceToSqr(center)))
                .orElse(null);
    }

    private LaserEmitterTileEntity findConnectedLaserEmitter(World world, SendificatorBlock block, BlockState state) {
        Set<BlockPos> structure = new HashSet<>(block.getAllPositions(state, this.worldPosition));
        ArrayDeque<AntlineNode> queue = new ArrayDeque<>();
        Set<AntlineNode> visited = new HashSet<>();

        Direction mountedSide = block.getHorsedOn(state);
        for (BlockPos partPos : structure) {
            for (Direction direction : Direction.values()) {
                if (direction.getAxis() == mountedSide.getAxis()) continue;
                BlockPos antlinePos = partPos.relative(direction);
                BlockState antlineState = world.getBlockState(antlinePos);
                if (!(antlineState.getBlock() instanceof AntlineBlock)
                        || TestElementDisableConfiguration.isFunctionallyDisabled(antlineState)) continue;
                TileEntity tile = world.getBlockEntity(antlinePos);
                if (!(tile instanceof AntlineTileEntity)) continue;
                AntlineTileEntity.Side side = ((AntlineTileEntity) tile).getSideMap().get(mountedSide);
                if (side != null && !side.isEmpty() && side.hasConnection(direction.getOpposite())) {
                    queue.add(new AntlineNode(antlinePos, mountedSide));
                }
            }
        }

        int processed = 0;
        while (!queue.isEmpty() && processed++ < MAX_ANTLINE_NODES) {
            AntlineNode node = queue.removeFirst();
            if (!visited.add(node)) continue;

            BlockState nodeState = world.getBlockState(node.pos);
            if (!(nodeState.getBlock() instanceof AntlineBlock)
                    || TestElementDisableConfiguration.isFunctionallyDisabled(nodeState)) continue;
            TileEntity tile = world.getBlockEntity(node.pos);
            if (!(tile instanceof AntlineTileEntity)) continue;
            AntlineTileEntity.Side side = ((AntlineTileEntity) tile).getSideMap().get(node.side);
            if (side == null || side.isEmpty()) continue;

            for (Direction connection : side.absoluteConnections()) {
                BlockPos adjacent = node.pos.relative(connection);
                BlockState adjacentState = world.getBlockState(adjacent);
                if (adjacentState.getBlock() instanceof AntlineBlock
                        && TestElementDisableConfiguration.isFunctionallyDisabled(adjacentState)) {
                    continue;
                }
                if (adjacentState.getBlock() instanceof LaserEmitterBlock) {
                    TileEntity emitterTile = world.getBlockEntity(adjacent);
                    if (emitterTile instanceof LaserEmitterTileEntity) return (LaserEmitterTileEntity) emitterTile;
                }

                BlockPos virtualSource = LaserAntlineUtil.findVirtualLaserSourcePos(world, adjacent);
                if (virtualSource != null && world.getBlockState(virtualSource).getBlock() instanceof LaserEmitterBlock) {
                    TileEntity emitterTile = world.getBlockEntity(virtualSource);
                    if (emitterTile instanceof LaserEmitterTileEntity) return (LaserEmitterTileEntity) emitterTile;
                }

                AntlineBlock.ConnectionType type = AntlineBlock.getConnectionType(
                        world, node.pos, node.side, connection, 20);
                switch (type) {
                    case ADJACENT:
                        queue.addLast(new AntlineNode(adjacent, node.side));
                        break;
                    case CORNER:
                        queue.addLast(new AntlineNode(adjacent.relative(node.side), connection.getOpposite()));
                        break;
                    case SELF:
                        queue.addLast(new AntlineNode(node.pos, connection));
                        break;
                    default:
                        break;
                }
            }
        }

        return null;
    }

    private static Vector3d getBlockedSourceDestination(Cube cube, LaserEmitterTileEntity emitter) {
        if (cube == null || emitter == null) return null;
        Vector3d centerFromAnchor = cube.getBoundingBox().getCenter().subtract(cube.position());
        Vector3d beamPoint = emitter.getSendificatorSourcePoint();
        return beamPoint == null ? null : beamPoint.subtract(centerFromAnchor);
    }

    private boolean isPendingEmitterSourceBlocked(World world) {
        if (world == null || this.pendingEmitterPos == null) return true;
        TileEntity tile = world.getBlockEntity(this.pendingEmitterPos);
        if (!(tile instanceof LaserEmitterTileEntity)) return true;
        return ((LaserEmitterTileEntity) tile).isSendificatorSourceBlocked();
    }

    private void fizzleCubeInTransit(World world, Cube cube) {
        if (world == null || cube == null || !cube.isAlive()) return;
        if (cube.isPassenger()) cube.stopRiding();

        Vector3d soundPos = this.pendingDestination != null ? this.pendingDestination : cube.position();
        world.playSound(null, soundPos.x, soundPos.y, soundPos.z, SoundInit.ENTITY_FIZZLE.get(),
                SoundCategory.NEUTRAL, 1.0F, 1.0F);

        // Direct removal is intentional: this is the "lost in transit" case and must not run the
        // normal visible fizzle animation at either endpoint.
        cube.remove();
    }

    private static Vector3d getSafeLaserEndpoint(Cube cube, LaserEmitterTileEntity emitter) {
        List<LaserSegment> segments = emitter.getBeamSegments();
        if (segments == null || segments.isEmpty()) return null;

        LaserSegment last = segments.get(segments.size() - 1);
        Vector3d start = last.getStart();
        Vector3d end = last.getEnd();
        Vector3d direction = end.subtract(start);
        AxisAlignedBB box = cube.getBoundingBox();
        Vector3d centerFromAnchor = box.getCenter().subtract(cube.position());
        if (direction.lengthSqr() < 1.0E-8D) return end.subtract(centerFromAnchor);
        direction = direction.normalize();

        double halfX = box.getXsize() * 0.5D;
        double halfY = box.getYsize() * 0.5D;
        double halfZ = box.getZsize() * 0.5D;
        double radiusAlongRay = Math.abs(direction.x) * halfX
                + Math.abs(direction.y) * halfY
                + Math.abs(direction.z) * halfZ;

        // The beam target is a geometric cube-center target.  Entity#moveTo uses the entity's
        // anchor position instead, which for a normal cube is near its bottom.  Feeding the center
        // directly into moveTo therefore made the cube appear above a horizontal laser.  Preserve
        // the current center-to-anchor offset (also works with resized/custom cubes) so the actual
        // bounding-box center lands on the laser line.
        Vector3d desiredCenter = end.subtract(direction.scale(radiusAlongRay + 0.10D));
        Vector3d desiredAnchor = desiredCenter.subtract(centerFromAnchor);
        return findCollisionFreeEndpoint(cube, emitter, desiredAnchor, direction);
    }

    private static Vector3d findCollisionFreeEndpoint(Cube cube, LaserEmitterTileEntity emitter,
                                                       Vector3d desiredAnchor, Vector3d beamDirection) {
        if (cube == null || emitter == null || desiredAnchor == null) return desiredAnchor;
        World world = emitter.getLevel();
        if (world == null) return desiredAnchor;

        AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        AxisAlignedBB sourceBox = physical == null ? cube.getBoundingBox() : physical;
        Vector3d anchor = cube.position();
        Vector3d reverse = beamDirection == null || beamDirection.lengthSqr() < 1.0E-8D
                ? new Vector3d(0.0D, 1.0D, 0.0D)
                : beamDirection.normalize().scale(-1.0D);

        // Hyperfluid often terminates on a floor after curving downward. The endpoint
        // is the surface intersection, not a safe entity anchor. Walk the destination
        // back toward the incoming beam until the cube's real body is fully clear.
        for (int i = 0; i <= 24; i++) {
            Vector3d candidate = desiredAnchor.add(reverse.scale(i * 0.05D));
            Vector3d delta = candidate.subtract(anchor);
            AxisAlignedBB candidateBox = sourceBox.move(delta).deflate(0.002D);
            if (world.noCollision(cube, candidateBox)) {
                return candidate;
            }
        }
        return desiredAnchor.add(reverse.scale(1.25D));
    }

    private static void sendCube(Cube cube, Vector3d destination) {
        if (cube.isPassenger()) cube.stopRiding();
        ZeroGravityInertiaState.clear(cube);
        cube.setDeltaMovement(Vector3d.ZERO);
        GravityModCompat.setCubeAngularVelocity(cube, Vector3d.ZERO);
        cube.fallDistance = 0.0F;
        cube.moveTo(destination.x, destination.y, destination.z, cube.yRot, cube.xRot);
        cube.setDeltaMovement(Vector3d.ZERO);
        GravityModCompat.setCubeAngularVelocity(cube, Vector3d.ZERO);
        cube.hasImpulse = true;
        cube.hurtMarked = true;
    }

    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        // Keep Sendificator's physical/mounting-face checks intact. Tardaline
        // virtual devices occupy otherwise empty neighbouring cells, so pass a
        // separate complete shell to AP rather than altering the native scan.
        java.util.List<BlockPos> nativePositions = getIndicatorPositions(state, world, pos);
        IndicatorInfo info = net.glacier.util.AntlineIndicatorOutputConfiguration.checkPositions(world,
                nativePositions, net.glacier.util.AntlineIndicatorOutputConfiguration.Category.OTHER);
        java.util.Set<BlockPos> virtualPositions = new java.util.LinkedHashSet<>(nativePositions);
        if (state.getBlock() instanceof SendificatorBlock) {
            SendificatorBlock block = (SendificatorBlock)state.getBlock();
            java.util.Set<BlockPos> structure = new java.util.HashSet<>(block.getAllPositions(state, pos));
            for (BlockPos part : structure) {
                for (Direction side : Direction.values()) {
                    BlockPos adjacent = part.relative(side);
                    if (!structure.contains(adjacent)) virtualPositions.add(adjacent.immutable());
                }
            }
        }
        return net.glacier.util.AperturePropsPowerCompatibility.fold(info, world,
                new java.util.ArrayList<>(virtualPositions), state, pos);
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState blockState, World world, BlockPos pos) {
        List<BlockPos> positions = new ArrayList<>();
        if (!(blockState.getBlock() instanceof SendificatorBlock)) return positions;

        SendificatorBlock block = (SendificatorBlock) blockState.getBlock();
        Set<BlockPos> structure = new HashSet<>(block.getAllPositions(blockState, pos));
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos part : structure) {
            for (Direction direction : Direction.values()) {
                BlockPos candidate = part.relative(direction);
                if (structure.contains(candidate) || !seen.add(candidate)) continue;
                BlockState candidateState = world.getBlockState(candidate);
                if (candidateState.getBlock() instanceof AntlineIndicatorBlock
                        && candidateState.getBlock() instanceof AntlineConnector
                        && ((AntlineConnector) candidateState.getBlock()).getHorsedOn(candidateState) == block.getHorsedOn(blockState)
                        && !TestElementDisableConfiguration.isDisabled(candidateState)) {
                    positions.add(candidate.immutable());
                }
            }
        }
        return positions;
    }

    private static final class AntlineNode {
        private final BlockPos pos;
        private final Direction side;

        private AntlineNode(BlockPos pos, Direction side) {
            this.pos = pos.immutable();
            this.side = side;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof AntlineNode)) return false;
            AntlineNode other = (AntlineNode) obj;
            return this.pos.equals(other.pos) && this.side == other.side;
        }

        @Override
        public int hashCode() {
            return 31 * this.pos.hashCode() + this.side.ordinal();
        }
    }
}
