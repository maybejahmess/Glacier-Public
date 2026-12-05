package net.glacier.common.sorted.laser;

import net.glacier.GlacierConfig;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.SoundInit;
import net.glacier.init.BlockInit;
import net.glacier.init.GameRuleInit;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.init.ParticleInit;
import net.glacier.util.GlacierDamageSources;
import net.glacier.util.IcePickConfig;
import net.glacier.util.RedirectionCubeConfig;
import net.glacier.util.DyedLaserUtil;
import net.glacier.util.DyedFizzlerUtil;
import net.glacier.common.sorted.turret.GlacierTurretInteractions;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.world.World;
import net.minecraftforge.common.Tags;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.RedirectionCube;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;
import net.portalmod.common.sorted.cube.glacier.AbstractLaserPassThroughCube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.IceCube;
import net.portalmod.common.sorted.cube.glacier.ThermalHyperfluidRedirectionCube;
import net.portalmod.common.sorted.cube.glacier.ReflectiveGlassCube;
import net.portalmod.common.sorted.cube.glacier.GravityAwareCubeMotion;
import net.portalmod.common.sorted.cube.glacier.StainedGlassCube;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.core.math.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Random;
import java.lang.reflect.Method;

public class LaserEmitterTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    public static final int MAX_RANGE = 64;
    private static final double LASER_CLIENT_RENDER_VIEW_DISTANCE = 512.0D;
    private static final double ITEM_LASER_CONTACT_INFLATE = 0.28D;
    private static final double ITEM_LASER_SEARCH_INFLATE = 0.42D;
    
    private static final int DEFAULT_MAX_REDIRECTS = 99999;
    private static final int BEAM_SEGMENT_BUDGET_PER_CONTINUATION = 16;
    private static final int DEFAULT_MAX_BEAM_SEGMENTS = DEFAULT_MAX_REDIRECTS * BEAM_SEGMENT_BUDGET_PER_CONTINUATION;
    private static final int TRACE_LOOP_KEY_GRID = 64;
    private static final int MAX_CONFIGURED_RAY_CELLS = 768;
    private static final double EPSILON = 0.0025D;
    private static final double REFRACTIVE_SMOKESCREEN_SURFACE_CLEARANCE = 0.005D;
    private static final double PASS_THROUGH_EXIT_EPSILON = 0.00005D;
    
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_PASS_THROUGH_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_pass_through_whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_PASS_THROUGH_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_pass_through_blacklist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_PASS_THROUGH_NESTED_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_pass_through/whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_PASS_THROUGH_NESTED_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_pass_through/blacklist"));

    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_REFLECTING_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_reflecting_whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_REFLECTING_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_reflecting_blacklist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_REFLECTING_NESTED_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_reflecting/whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_REFLECTING_NESTED_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_reflecting/blacklist"));
    private static final ResourceLocation VANILLA_BACKPORT_TINTED_GLASS =
            new ResourceLocation("cavesandcliffs", "tinted_glass");
    private static final ResourceLocation APERTUREPROPS_REDIRECTION_CUBE =
            new ResourceLocation("apertureprops", "redirection_cube");
    private static final ResourceLocation APERTUREPROPS_TESTING_WINDOW =
            new ResourceLocation("apertureprops", "testing_window");
    private static final ResourceLocation APERTUREPROPS_SAFETY_WINDOW =
            new ResourceLocation("apertureprops", "safety_window");
    private static final ResourceLocation APERTUREPROPS_DECAYED_SAFETY_WINDOW =
            new ResourceLocation("apertureprops", "decayed_safety_window");

    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_SOLID_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_solid_whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_SOLID_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_solid_blacklist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_SOLID_NESTED_WHITELIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_solid/whitelist"));
    private static final net.minecraft.tags.ITag.INamedTag<Block> LASER_SOLID_NESTED_BLACKLIST_TAG =
            net.minecraft.tags.BlockTags.createOptional(new ResourceLocation("glacier", "laser_solid/blacklist"));

    private static final double PORTAL_HIT_TOLERANCE = 0.00010D;
    private static final double PORTAL_SOLID_SURFACE_GRACE = 0.18D;
    
    private static final double APERTUREPROPS_SLANTED_EXIT_CLEARANCE = 0.075D;

    
    private static final int PORTAL_MASK_WIDTH = 16;
    private static final int PORTAL_MASK_HEIGHT = 32;
    private static final int[] PORTAL_MASK_ROWS = {
            0x07E0,
            0x0FF0,
            0x1FF8,
            0x3FFC,
            0x3FFC,
            0x7FFE,
            0x7FFE,
            0x7FFE,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0xFFFF,
            0x7FFE,
            0x7FFE,
            0x7FFE,
            0x3FFC,
            0x3FFC,
            0x1FF8,
            0x0FF0,
            0x07E0
    };
    private static final double PORTAL_MASK_EDGE_EPSILON = 0.000001D;
    private static final double VISUAL_OVERLAP = 0.10D;
    private static final double EMITTER_BEAM_START_OFFSET = 0.50D;
    private static final double LOWERED_EMITTER_BEAM_DROP = 2.5D / 16.0D;
    private static final double LOWERED_EMITTER_VERTICAL_BEAM_DROP = 2.5D / 16.0D;
    private static final double PROTRUDING_EMITTER_BEAM_BACKSET = 13.0D / 16.0D;
    private static final double LOWERED_PROTRUDING_EMITTER_BEAM_DROP = 2.5D / 16.0D;
    
    private static final double CATCHER_ACTIVATION_MIN = 2.0D / 16.0D;
    private static final double CATCHER_ACTIVATION_MAX = 14.0D / 16.0D;
    private static final double CATCHER_ACTIVATION_EPSILON = 0.0015D;
    private static final double BEAM_DAMAGE_RADIUS = 0.30D;
    
    private static final double BEAM_DAMAGE_SEARCH_INFLATE = 0.035D;
    private static final double BEAM_DAMAGE_HITBOX_DEFLATE_XZ = 0.18D;
    private static final double BEAM_DAMAGE_HITBOX_DEFLATE_Y = 0.045D;
    private static final double WALL_SPARK_OFFSET = 0.025D;
    
    private static final double HYPERFLUID_GRAVITY_DELAY_BLOCKS = 4.0D;
    private static final double HYPERFLUID_TRACE_STEP = 1.0D;
    private static final double HYPERFLUID_GRAVITY_PER_BLOCK = 0.045D;
    private static final double HYPERFLUID_MAX_DOWNWARD_FORCE = 0.42D;
    private static final double HYPERFLUID_UPWARD_LOB_TRIGGER_Y = 0.85D;
    private static final double HYPERFLUID_UPWARD_GRAVITY_DELAY_BLOCKS = 1.0D;
    private static final double HYPERFLUID_UPWARD_GRAVITY_PER_BLOCK = 0.26D;
    private static final double HYPERFLUID_UPWARD_MAX_DOWNWARD_FORCE = 1.55D;

    private final List<LaserSegment> beamSegments = new ArrayList<>();
    private final Set<Target> targets = new HashSet<>();
    private boolean refreshNow = true;
    private boolean clientLoopStarted = false;
    private long lastClientVisualRebuildTick = -1L;
    private boolean manualEnabled = true;
    private boolean directAntlinePowerOff = false;
    private boolean indicatorPowerOff = false;
    private boolean refreshPowerControls = true;
    private int sendificatorVisualTicks = 0;

    public LaserEmitterTileEntity() {
        super(TileEntityTypeInit.LASER_EMITTER.get());
    }

    public List<LaserSegment> getBeamSegments() {
        return this.beamSegments;
    }

    /** True when the Sendificator laser is obstructed essentially at the emitter mouth. */
    public boolean isSendificatorSourceBlocked() {
        World world = this.level;
        BlockState state = this.getBlockState();
        if (world == null || !(state.getBlock() instanceof LaserEmitterBlock)
                || !state.getValue(LaserEmitterBlock.POWERED)) {
            return false;
        }

        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        if (isEmitterFaceImmediatelyBlocked(world, this.worldPosition, state, facing)) {
            return true;
        }

        if (this.beamSegments.isEmpty()) {
            return false;
        }

        // Hyperfluid beams are traced as short curved/stepped segments by design.
        // Those segments are not a source obstruction, so do not feed them into the
        // normal short-first-segment Sendificator fizzle heuristic. A genuinely solid
        // block directly on the emitter face was already caught above.
        if (this.isHyperfluidEmitter()) {
            return false;
        }

        // A catcher/relay directly in front is a legitimate laser destination/continuation,
        // not a source obstruction. The solid-block fast-path already exempts these, and this
        // matching guard keeps the short-segment entity test from misclassifying them.
        Block frontBlock = world.getBlockState(this.worldPosition.relative(facing)).getBlock();
        if (frontBlock instanceof LaserRelayBlock || frontBlock instanceof LaserCatcherBlock) {
            return false;
        }

        // A redirection cube directly on the aperture also creates a very short first segment,
        // but a successful redirect immediately creates another segment from the cube's output.
        // Only treat the short segment as a blocked source when the trace actually terminates there.
        LaserSegment first = this.beamSegments.get(0);
        if (first == null || first.length() > 1.0D) return false;
        if (this.beamSegments.size() > 1) return false;
        return true;
    }

    /** Beam-aperture point used when an immediately blocked Sendificator transfer must fizzle on arrival. */
    public Vector3d getSendificatorSourcePoint() {
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof LaserEmitterBlock)) {
            return Vector3d.atCenterOf(this.worldPosition);
        }
        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        Vector3d direction = Vector3d.atLowerCornerOf(facing.getNormal()).normalize();
        return getEmitterBeamStart(this.worldPosition, state, facing, direction);
    }


    /** Temporarily recolors this emitter's rendered beam for the Sendificator transfer effect. */
    public void triggerSendificatorVisual(int ticks) {
        if (ticks <= 0) return;
        this.sendificatorVisualTicks = Math.max(this.sendificatorVisualTicks, ticks);
        this.setChanged();

        if (this.level != null && !this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, 2);
        }
    }

    public boolean isSendificatorVisualActive() {
        return this.sendificatorVisualTicks > 0;
    }

    public int getSendificatorVisualTicks() {
        return this.sendificatorVisualTicks;
    }

    public boolean toggleManualEnabled() {
        this.manualEnabled = !this.manualEnabled;
        this.refreshPowerControls = true;
        applyPowerStateFromControls();
        this.setChanged();
        return this.manualEnabled;
    }

    public void setDirectAntlinePowerOff(boolean powerOff) {
        if (this.directAntlinePowerOff != powerOff) {
            this.directAntlinePowerOff = powerOff;
            this.refreshPowerControls = true;
            applyPowerStateFromControls();

            this.setChanged();
        }
    }

    public void refreshPowerControlsNow() {
        this.refreshPowerControls = true;
    }

    public void syncPowerStateFromWorld() {
        BlockState state = this.getBlockState();
        if (state.getBlock() instanceof LaserEmitterBlock && state.hasProperty(LaserEmitterBlock.POWERED)) {
            this.manualEnabled = state.getValue(LaserEmitterBlock.POWERED);
            this.refreshPowerControls = true;
            applyPowerStateFromControls();
        }
    }

    public void refreshNow() {
        this.refreshNow = true;
    }

    public boolean isEmitting() {
        BlockState state = this.getBlockState();
        return state.getBlock() instanceof LaserEmitterBlock && state.getValue(LaserEmitterBlock.POWERED);
    }

    public boolean isHyperfluidEmitter() {
        return isThermalHyperfluidEmitterBlock(this.getBlockState().getBlock());
    }

    public boolean hasLaserSegment(BlockPos pos) {
        AxisAlignedBB box = new AxisAlignedBB(pos).inflate(0.02D);
        for (LaserSegment segment : this.beamSegments) {
            if (box.clip(segment.getStart(), segment.getEnd()).isPresent()) {
                return true;
            }
        }
        return false;
    }

    public void clearTargets() {
        if (this.level != null && !this.level.isClientSide) {
            for (Target target : new HashSet<>(this.targets)) {
                removeTarget(this.level, target);
            }
        }
        this.targets.clear();
        this.beamSegments.clear();
    }

    @Override
    public void tick() {
        World world = this.level;
        if (world == null) return;
        if (this.sendificatorVisualTicks > 0) this.sendificatorVisualTicks--;
        if (world.isClientSide) {
            BlockState clientState = this.getBlockState();
            boolean clientPowered = clientState.getBlock() instanceof LaserEmitterBlock
                    && clientState.hasProperty(LaserEmitterBlock.POWERED)
                    && clientState.getValue(LaserEmitterBlock.POWERED);
            if (!clientPowered) {
                this.beamSegments.clear();
                return;
            }

            this.refreshNow = false;
            this.lastClientVisualRebuildTick = world.getGameTime();
            rebuildBeamPath(false);
            return;
        }
        if (this.refreshPowerControls || world.getGameTime() % 4L == 0L) {
            this.refreshPowerControls = false;
            this.indicatorPowerOff = readIndicatorPowerOff(world, this.worldPosition, this.getBlockState());
            applyPowerStateFromControls();
        }
        if (this.refreshNow || world.getGameTime() % 2L == 0L) {
            this.refreshNow = false;
            rebuildBeamPath(true);
        }
    }

    private void applyPowerStateFromControls() {
        World world = this.level;
        if (world == null || world.isClientSide) return;

        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof LaserEmitterBlock) || !state.hasProperty(LaserEmitterBlock.POWERED)) return;

        boolean shouldEmit = this.manualEnabled && !this.directAntlinePowerOff && !this.indicatorPowerOff;
        if (state.getValue(LaserEmitterBlock.POWERED) != shouldEmit) {
            world.setBlock(this.worldPosition, state.setValue(LaserEmitterBlock.POWERED, shouldEmit), 3);
            if (shouldEmit) {
                world.playSound((PlayerEntity) null, this.worldPosition, SoundInit.LASER_EMITTER_ACTIVATE.get(), SoundCategory.BLOCKS, 0.3F, 1.0F);
            }
            this.refreshNow();
        }
    }

    private boolean readIndicatorPowerOff(World world, BlockPos pos, BlockState emitterState) {
        if (world == null || pos == null || emitterState == null || !(emitterState.getBlock() instanceof LaserEmitterBlock)) {
            return false;
        }

        
        IndicatorInfo indicatorInfo = this.checkIndicators(emitterState, world, pos);
        return indicatorInfo.hasIndicators && !indicatorInfo.allIndicatorsActivated;
    }

    @Override
    public List<BlockPos> getIndicatorPositions(BlockState blockState, World world, BlockPos pos) {
        List<BlockPos> positions = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();

        if (!(blockState.getBlock() instanceof LaserEmitterBlock)) {
            return positions;
        }

        Direction facing = blockState.getValue(LaserEmitterBlock.FACING);

        
        addIndicatorPositionsAround(positions, seen, pos, null);
        addIndicatorPositionsAround(positions, seen, pos.relative(facing), pos);
        addIndicatorPositionsAround(positions, seen, pos.relative(facing.getOpposite()), pos);

        return positions;
    }

    private static Vector3d getEmitterBeamStart(BlockPos pos, BlockState emitterState, Direction emitterFacing, Vector3d beamDirection) {
        Vector3d start = Vector3d.atCenterOf(pos).add(beamDirection.scale(EMITTER_BEAM_START_OFFSET));

        
        if (isFullLoweredLaserEmitterBlock(emitterState.getBlock())
                || isWallLaserEmitterLoweredBlock(emitterState.getBlock())) {
            Direction placementRotation = emitterState.hasProperty(LaserEmitterBlock.ROTATION)
                    ? emitterState.getValue(LaserEmitterBlock.ROTATION)
                    : Direction.NORTH;
            boolean loweredProtruding = isWallLaserEmitterLoweredBlock(emitterState.getBlock());
            double loweredDrop = loweredProtruding
                    ? LOWERED_PROTRUDING_EMITTER_BEAM_DROP
                    : (emitterFacing.getAxis() == Direction.Axis.Y
                            ? LOWERED_EMITTER_VERTICAL_BEAM_DROP
                            : LOWERED_EMITTER_BEAM_DROP);
            Vector3d apertureDrop = loweredProtruding
                    ? getLoweredProtrudingEmitterApertureDrop(emitterFacing, placementRotation)
                    : getLoweredEmitterApertureDrop(emitterFacing, placementRotation);
            start = start.add(apertureDrop.scale(loweredDrop));
        }

        if (isFullLaserEmitterBlock(emitterState.getBlock())) {
            start = start.add(beamDirection.scale(3.5D / 16.0D));
        }

        if (isWallLaserEmitterBlock(emitterState.getBlock())) {
            start = start.add(beamDirection.scale(-PROTRUDING_EMITTER_BEAM_BACKSET));
        }

        return start;
    }

    private static Vector3d getLoweredProtrudingEmitterApertureDrop(Direction emitterFacing, Direction placementRotation) {
        if (emitterFacing == Direction.DOWN) {
            switch (placementRotation) {
                case NORTH:
                    return Vector3d.atLowerCornerOf(Direction.SOUTH.getNormal());
                case SOUTH:
                    return Vector3d.atLowerCornerOf(Direction.NORTH.getNormal());
                case EAST:
                case WEST:
                default:
                    return Vector3d.atLowerCornerOf(placementRotation.getNormal());
            }
        }
        return getLoweredEmitterApertureDrop(emitterFacing, placementRotation);
    }

    private static Vector3d getLoweredEmitterApertureDrop(Direction emitterFacing, Direction placementRotation) {
        switch (emitterFacing) {
            case UP:
                return Vector3d.atLowerCornerOf(placementRotation.getNormal());
            case DOWN:
                // Roof-mounted lowered emitters visually roll EAST/WEST in the same
                // direction as the authored model. The old opposite() mapping mirrored
                // those two aperture positions (EAST emitted from WEST and vice versa).
                if (placementRotation == Direction.EAST || placementRotation == Direction.WEST) {
                    return Vector3d.atLowerCornerOf(placementRotation.getNormal());
                }
                return Vector3d.atLowerCornerOf(placementRotation.getOpposite().getNormal());
            case NORTH:
            case SOUTH:
            case EAST:
            case WEST:
            default:
                switch (placementRotation) {
                    case EAST:
                        return Vector3d.atLowerCornerOf(emitterFacing.getClockWise().getNormal());
                    case SOUTH:
                        return new Vector3d(0.0D, 1.0D, 0.0D);
                    case WEST:
                        return Vector3d.atLowerCornerOf(emitterFacing.getCounterClockWise().getNormal());
                    case NORTH:
                    default:
                        return new Vector3d(0.0D, -1.0D, 0.0D);
                }
        }
    }

    private static void addIndicatorPositionsAround(List<BlockPos> positions, Set<BlockPos> seen, BlockPos center, BlockPos excluded) {
        for (Direction direction : Direction.values()) {
            BlockPos indicatorPos = center.relative(direction);
            if (indicatorPos.equals(excluded) || !seen.add(indicatorPos)) continue;
            positions.add(indicatorPos.immutable());
        }
    }

    private static int getLaserContinuationCap() {
        return DEFAULT_MAX_REDIRECTS;
    }

    private static int getBeamSegmentBudget(int continuationCap) {
        long scaled = (long)Math.max(1, continuationCap) * BEAM_SEGMENT_BUDGET_PER_CONTINUATION;
        return (int)Math.min(Integer.MAX_VALUE, Math.max((long)DEFAULT_MAX_BEAM_SEGMENTS, scaled));
    }

    private void rebuildBeamPath(boolean serverEffects) {
        World world = this.level;
        if (world == null) return;

        BlockState emitterState = this.getBlockState();
        if (!(emitterState.getBlock() instanceof LaserEmitterBlock) || !emitterState.getValue(LaserEmitterBlock.POWERED)) {
            if (serverEffects) clearTargets();
            else this.beamSegments.clear();
            return;
        }

        List<LaserSegment> newSegments = new ArrayList<>();
        Set<Target> newTargets = new HashSet<>();
        Set<Entity> alreadyHit = new HashSet<>();

        Direction emitterFacing = emitterState.getValue(LaserEmitterBlock.FACING);
        Vector3d beamDirection = Vector3d.atLowerCornerOf(emitterFacing.getNormal()).normalize();
        Vector3d start = getEmitterBeamStart(this.worldPosition, emitterState, emitterFacing, beamDirection);
        Vector3d visualStart = start;
        double remaining = MAX_RANGE;
        int redirects = 0;
        boolean hyperfluidBeam = isThermalHyperfluidEmitterBlock(emitterState.getBlock());
        DyeColor currentDyedLaserColor = hyperfluidBeam ? null : DyedLaserUtil.getColorForLaserEmitterBlock(emitterState.getBlock());
        int currentBeamColor = getInitialBeamColor(emitterState.getBlock(), hyperfluidBeam, currentDyedLaserColor);
        boolean allowMultipleRecoloring = !hyperfluidBeam
                && world.getGameRules().getBoolean(GameRuleInit.DO_LASER_RECOLORING);
        boolean recoloredAfterEmission = false;
        HyperfluidRayCache rayCache = createHyperfluidRayCache(world, this.worldPosition);
        Vector3d hyperfluidGravityDirection = new Vector3d(0.0D, -1.0D, 0.0D);
        boolean hyperfluidUpwardLob = hyperfluidBeam
                && isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
        double hyperfluidTravelSinceReset = 0.0D;
        double hyperfluidDownwardForce = 0.0D;
        double hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
        Set<String> visitedTraceStates = new HashSet<>();
        int maxContinuations = getLaserContinuationCap();
        int maxBeamSegments = getBeamSegmentBudget(maxContinuations);

        if (isEmitterFaceImmediatelyBlocked(world, this.worldPosition, emitterState, emitterFacing)) {
            if (serverEffects) clearTargets();
            else this.beamSegments.clear();
            return;
        }

        while (remaining > 0.25D && redirects < maxContinuations && newSegments.size() < maxBeamSegments) {
            Vector3d dir = normalizeOrFallback(beamDirection, emitterFacing);
            if (!visitedTraceStates.add(traceLoopKey(start, dir, currentBeamColor, hyperfluidBeam))) {
                break;
            }
            double traceLength = hyperfluidBeam ? Math.min(remaining, HYPERFLUID_TRACE_STEP) : remaining;
            Vector3d wantedEnd = start.add(dir.scale(traceLength));
            
            Vector3d clipbrushLaserHit = net.glacier.common.sorted.clipbrush.ClipbrushZoneManager
                    .firstLaserBoundaryHit(world, start, wantedEnd);
            double clipbrushLaserDist = clipbrushLaserHit == null ? Double.MAX_VALUE : start.distanceTo(clipbrushLaserHit);
            BlockRayTraceResult blockHit = world.clip(new RayTraceContext(start, wantedEnd, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, null));
            Vector3d blockHitPos = blockHit.getType() == RayTraceResult.Type.BLOCK ? blockHit.getLocation() : wantedEnd;
            double blockDist = start.distanceTo(blockHitPos);

            ConfiguredBlockHit configuredBlockHit = findNearestConfiguredLaserBlockOnRay(world, start, blockHitPos, dir, blockDist);
            if (configuredBlockHit != null && configuredBlockHit.distance + 0.0001D < blockDist) {
                blockHit = new BlockRayTraceResult(configuredBlockHit.hitPos, configuredBlockHit.side, configuredBlockHit.pos, false);
                blockHitPos = configuredBlockHit.hitPos;
                blockDist = configuredBlockHit.distance;
            }

            
            EntityRay entityHit = findNearestCubeOnRay(world, rayCache, start, blockHitPos, alreadyHit);

            PortalRay portalHit = findNearestPortalOnRay(world, rayCache, start, wantedEnd, dir);
            boolean portalBeforeBlock = portalHit != null && shouldUsePortalHitBeforeBlock(world, blockHit, blockDist, portalHit);
            boolean clipbrushFirst = clipbrushLaserHit != null
                    && clipbrushLaserDist <= blockDist + 0.0001D
                    && (entityHit == null || clipbrushLaserDist <= entityHit.distance + 0.0001D)
                    && (!portalBeforeBlock || clipbrushLaserDist <= portalHit.distance + 0.0001D);
            if (clipbrushFirst) {
                newSegments.add(new LaserSegment(visualStart, clipbrushLaserHit, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, clipbrushLaserHit, alreadyHit);
                else emitCoincidentClipbrushWallSparks(world, blockHit, blockHitPos, blockDist, clipbrushLaserDist, dir);
                break;
            }
            if (portalHit != null
                    && shouldUsePortalHitBeforeBlock(world, blockHit, blockDist, portalHit)
                    && (entityHit == null || portalHit.distance + 0.0001D < entityHit.distance)) {
                Vector3d visualPortalEnd = portalHit.hitPos.add(dir.scale(VISUAL_OVERLAP));
                newSegments.add(new LaserSegment(visualStart, visualPortalEnd, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, portalHit.hitPos, alreadyHit);
                beamDirection = normalizeOrFallback(portalHit.exitDirection, emitterFacing);
                if (hyperfluidBeam) {
                    hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                }
                Vector3d teleportedVisualStart = portalHit.exitPos.add(beamDirection.scale(EPSILON));
                start = getPortalExitTraceStart(portalHit, beamDirection);
                visualStart = teleportedVisualStart;
                remaining = MAX_RANGE;
                if (hyperfluidBeam) {
                    hyperfluidTravelSinceReset = 0.0D;
                    hyperfluidDownwardForce = 0.0D;
                    hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
                }
                redirects++;
                continue;
            }

            if (entityHit != null && entityHit.distance + 0.0001D < blockDist) {
                Entity entity = entityHit.entity;
                Vector3d visualEntityHit = getVisualCubeEdgeHit(entity, start, blockHitPos, entityHit.hitPos);
                newSegments.add(new LaserSegment(visualStart, visualEntityHit, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, entityHit.hitPos, alreadyHit);
                if (serverEffects) {
                    fizzleIceCubeOnLaserTouch(entity);
                }

                if (!hyperfluidBeam
                        && isSchrodingerLaserEntity(entity)
                        && emitSchrodingerNetworkFromInput(world, entity, serverEffects,
                        newSegments, newTargets, alreadyHit,
                        hyperfluidBeam, currentDyedLaserColor, currentBeamColor)) {
                    alreadyHit.add(entity);
                    break;
                }

                if (entity instanceof StainedGlassCube) {
                    StainedGlassCube stainedCube = (StainedGlassCube) entity;
                    stainedCube.markLaserPassingThrough();
                    if (!hyperfluidBeam && (!recoloredAfterEmission || allowMultipleRecoloring)
                            && (allowMultipleRecoloring || currentDyedLaserColor == DyeColor.WHITE)) {
                        currentDyedLaserColor = stainedCube.getLaserDyeColor();
                        currentBeamColor = DyedLaserUtil.getBeamRgb(currentDyedLaserColor);
                        recoloredAfterEmission = true;
                    }
                    Vector3d passStart = getVisualCubeExitPoint(entity, start, blockHitPos, dir, visualEntityHit);
                    start = passStart.add(dir.scale(EPSILON));
                    visualStart = visualEntityHit;
                    remaining = MAX_RANGE;
                    redirects++;
                    continue;
                }

                if (isReflectiveGlassCubeLaserEntity(entity)) {
                    Vector3d reflectedDirection = getReflectiveGlassCubeDirection(entity, dir, visualEntityHit);
                    Vector3d reflectStart = getReflectiveGlassCubeOutput(entity, reflectedDirection, visualEntityHit);
                    start = reflectStart.add(reflectedDirection.scale(EPSILON));
                    visualStart = visualEntityHit;
                    beamDirection = reflectedDirection;
                    remaining = MAX_RANGE;
                    if (hyperfluidBeam) {
                        hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                        hyperfluidTravelSinceReset = 0.0D;
                        hyperfluidDownwardForce = 0.0D;
                        hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
                    }
                    redirects++;
                    continue;
                }

                if (isRedirectionLaserEntity(entity)) {
                    if (hyperfluidBeam != isThermalHyperfluidRedirectionEntity(entity)) {
                        break;
                    }

                    markRedirectionLaserEntityActive(entity);
                    alreadyHit.add(entity);
                    beamDirection = normalizeOrFallback(getRedirectionLaserDirection(entity), emitterFacing);
                    if (hyperfluidBeam) {
                        hyperfluidGravityDirection = GlacierConfig.hyperfluidRedirectionGravityEnabled()
                                ? getEntityGravityDownDirection(entity)
                                : new Vector3d(0.0D, -1.0D, 0.0D);
                    }
                    start = getRedirectionLaserOutput(entity, beamDirection);
                    visualStart = start;
                    
                    remaining = hyperfluidBeam ? MAX_RANGE : RedirectionCubeConfig.getLaserDistance(entity);
                    if (hyperfluidBeam) {
                        hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                        hyperfluidTravelSinceReset = 0.0D;
                        hyperfluidDownwardForce = 0.0D;
                        hyperfluidBendDistance = RedirectionCubeConfig.getHyperfluidBendDistance(entity);
                    }
                    redirects++;
                    continue;
                }
                break;
            }

            if (blockHit.getType() != RayTraceResult.Type.BLOCK) {
                double traveled = start.distanceTo(blockHitPos);
                boolean terminalDistanceEnd = !hyperfluidBeam || (remaining - Math.max(traveled, EPSILON) <= 0.25D);
                newSegments.add(new LaserSegment(visualStart, blockHitPos, currentBeamColor, terminalDistanceEnd));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, blockHitPos, alreadyHit);
                if (hyperfluidBeam) {
                    remaining -= Math.max(traveled, EPSILON);
                    hyperfluidTravelSinceReset += Math.max(traveled, 0.0D);
                    hyperfluidDownwardForce = getNextHyperfluidDownwardForce(hyperfluidTravelSinceReset,
                            hyperfluidDownwardForce,
                            traveled,
                            hyperfluidUpwardLob,
                            hyperfluidBendDistance);
                    beamDirection = applyHyperfluidGravity(dir, hyperfluidDownwardForce, hyperfluidGravityDirection, emitterFacing);
                    start = blockHitPos;
                    visualStart = start;
                    redirects++;
                    continue;
                }
                break;
            }

            BlockPos hitPos = blockHit.getBlockPos();
            BlockState hitState = world.getBlockState(hitPos);
            Block hitBlock = hitState.getBlock();

            if (shouldLaserReflect(hitState)) {
                Vector3d reflectedDirection = reflectDirection(dir, blockHit.getDirection());

                
                Vector3d reflectPoint = blockHitPos;
                newSegments.add(new LaserSegment(visualStart, reflectPoint, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, reflectPoint, alreadyHit);

                if (!hyperfluidBeam
                        && world.getGameRules().getBoolean(GameRuleInit.DO_REFLECTIVE_GLASS_TINTING)
                        && (!recoloredAfterEmission || allowMultipleRecoloring)) {
                    DyeColor reflectiveTint = DyedFizzlerUtil.getColorForReflectiveGlassBlock(hitState.getBlock());
                    if (reflectiveTint != null) {
                        currentDyedLaserColor = reflectiveTint;
                        currentBeamColor = DyedLaserUtil.getBeamRgb(reflectiveTint);
                        recoloredAfterEmission = true;
                    }
                }

                start = getReflectionTraceStart(reflectPoint, reflectedDirection, blockHit.getDirection(), hitState);
                visualStart = reflectPoint;
                beamDirection = reflectedDirection;
                if (hyperfluidBeam) {
                    hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                }
                remaining = MAX_RANGE;
                if (hyperfluidBeam) {
                    hyperfluidTravelSinceReset = 0.0D;
                    hyperfluidDownwardForce = 0.0D;
                    hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
                }
                redirects++;
                continue;
            }

            if (!shouldLaserForceSolid(hitState) && shouldLaserPassThrough(hitState)) {
                Vector3d transparentExit = stepPastPassThroughHitbox(world, hitState, hitPos, blockHitPos, dir);
                if (!hyperfluidBeam && (!recoloredAfterEmission || allowMultipleRecoloring)
                        && (allowMultipleRecoloring || currentDyedLaserColor == DyeColor.WHITE)) {
                    DyeColor stainedColor = getStainedGlassLaserColor(hitState);
                    if (stainedColor != null) {
                        Vector3d colorChangePoint = blockHitPos.add(transparentExit.subtract(blockHitPos).scale(0.5D));
                        newSegments.add(new LaserSegment(visualStart, colorChangePoint, currentBeamColor));
                        visualStart = colorChangePoint;
                        currentDyedLaserColor = stainedColor;
                        currentBeamColor = DyedLaserUtil.getBeamRgb(stainedColor);
                        recoloredAfterEmission = true;
                    }
                }
                ImmediateBlockHit immediateBlocked = findImmediateBlockedNeighborAfterPassThrough(world, hitPos, transparentExit, dir);

                if (immediateBlocked != null) {
                    Vector3d visualImmediateHit = transparentExit.subtract(dir.scale(PASS_THROUGH_EXIT_EPSILON));
                    if (immediateBlocked.block instanceof LaserRelayBlock || immediateBlocked.block instanceof LaserCatcherBlock) {
                        visualImmediateHit = visualImmediateHit.add(dir.scale(VISUAL_OVERLAP));
                    }

                    newSegments.add(new LaserSegment(visualStart, visualImmediateHit, currentBeamColor));
                    if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, visualImmediateHit, alreadyHit);

                    if (serverEffects && immediateBlocked.block == Blocks.TNT) {
                        igniteTnt(world, immediateBlocked.pos);
                        break;
                    }

                    if (immediateBlocked.block instanceof LaserRelayBlock) {
                        if (!canLaserActivateRelay(hyperfluidBeam, currentDyedLaserColor, immediateBlocked.block)) {
                            break;
                        }
                        Target target = new Target(immediateBlocked.pos, null);
                        newTargets.add(target);
                        start = stepPastRelayBlockCell(transparentExit, dir, immediateBlocked.pos);
                        visualStart = visualImmediateHit;
                        remaining = MAX_RANGE;
                        if (hyperfluidBeam) {
                            hyperfluidTravelSinceReset = 0.0D;
                            hyperfluidDownwardForce = 0.0D;
                            hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
                            hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                        }
                        redirects++;
                        continue;
                    }

                    if (immediateBlocked.block instanceof LaserCatcherBlock) {
                        
                        if (canLaserActivateCatcher(hyperfluidBeam, currentDyedLaserColor, immediateBlocked.block)
                                && isLaserInsideCatcherActivationWindow(immediateBlocked.state,
                                immediateBlocked.pos,
                                immediateBlocked.side,
                                transparentExit)) {
                            newTargets.add(new Target(immediateBlocked.pos, immediateBlocked.side));
                        }
                        break;
                    }

                    if (!serverEffects) {
                        emitWallSparks(world, visualImmediateHit, immediateBlocked.side, dir);
                    }
                    break;
                }

                start = transparentExit;
                remaining = MAX_RANGE;
                redirects++;
                continue;
            }

            Vector3d visualBlockHit = blockHitPos;
            if (hitBlock instanceof LaserRelayBlock || hitBlock instanceof LaserCatcherBlock) {
                // Regular catchers intentionally sink the beam a tiny amount into the
                // face. The lowered catcher head is already a thin, offset model part;
                // applying that same overlap makes the rendered beam visibly continue
                // through/behind the catcher. Stop exactly at its collision hit instead.
                if (!(hitBlock instanceof LoweredLaserCatcherBlock)) {
                    visualBlockHit = blockHitPos.add(dir.scale(VISUAL_OVERLAP));
                }
            }
            newSegments.add(new LaserSegment(visualStart, visualBlockHit, currentBeamColor));
            if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, blockHitPos, alreadyHit);

            if (serverEffects && hitBlock == Blocks.TNT) {
                igniteTnt(world, hitPos);
                break;
            }

            if (hitBlock instanceof LaserRelayBlock) {
                if (!canLaserActivateRelay(hyperfluidBeam, currentDyedLaserColor, hitBlock)) {
                    break;
                }
                Target target = new Target(hitPos, null);
                newTargets.add(target);
                start = stepPastRelayBlockCell(blockHitPos, dir, hitPos);
                visualStart = visualBlockHit;
                remaining = MAX_RANGE;
                if (hyperfluidBeam) {
                    hyperfluidTravelSinceReset = 0.0D;
                    hyperfluidDownwardForce = 0.0D;
                    hyperfluidBendDistance = RedirectionCubeConfig.DEFAULT_HYPERFLUID_BEND_DISTANCE;
                    hyperfluidUpwardLob = isHyperfluidUpwardLobDirection(beamDirection, hyperfluidGravityDirection);
                }
                redirects++;
                continue;
            }
            if (hitBlock instanceof LaserCatcherBlock) {
                if (canLaserActivateCatcher(hyperfluidBeam, currentDyedLaserColor, hitBlock)
                        && isLaserInsideCatcherActivationWindow(hitState, hitPos, blockHit.getDirection(), blockHitPos)) {
                    newTargets.add(new Target(hitPos, blockHit.getDirection()));
                }
                break;
            }
            if (!serverEffects) {
                emitWallSparks(world, blockHitPos, blockHit.getDirection(), dir);
            }
            break;
        }

        this.beamSegments.clear();
        this.beamSegments.addAll(newSegments);
        if (serverEffects) applyTargetChanges(world, newTargets);
    }


    private static boolean emitSchrodingerNetworkFromInput(World world, Entity input,
                                                           boolean serverEffects,
                                                           List<LaserSegment> newSegments,
                                                           Set<Target> newTargets,
                                                           Set<Entity> alreadyHit,
                                                           boolean hyperfluidBeam,
                                                           DyeColor dyedLaserColor,
                                                           int beamColor) {
        return emitSchrodingerNetworkFromInput(world, input, serverEffects, newSegments, newTargets,
                alreadyHit, new HashSet<>(), hyperfluidBeam, dyedLaserColor, beamColor);
    }

    private static boolean emitSchrodingerNetworkFromInput(World world, Entity input,
                                                           boolean serverEffects,
                                                           List<LaserSegment> newSegments,
                                                           Set<Target> newTargets,
                                                           Set<Entity> alreadyHit,
                                                           Set<String> visitedSchrodingerChannels,
                                                           boolean hyperfluidBeam,
                                                           DyeColor dyedLaserColor,
                                                           int beamColor) {
        if (world == null || input == null || !hasSchrodingerChannel(input)) {
            return false;
        }

        if (visitedSchrodingerChannels == null) {
            visitedSchrodingerChannels = new HashSet<>();
        }
        if (alreadyHit == null) {
            alreadyHit = new HashSet<>();
        }

        String inputChannel = getSchrodingerChannel(input);
        if (visitedSchrodingerChannels.contains(inputChannel)) {
            return false;
        }

        List<Entity> outputs = getWirelessOutputSchrodingerEntities(world, input);
        if (outputs.isEmpty()) {
            return false;
        }

        
        visitedSchrodingerChannels.add(inputChannel);

        markSchrodingerLaserEntityActive(input);
        alreadyHit.add(input);

        int emitted = 0;
        int max = Math.max(1, GlacierConfig.schrodingerMaxLinkedCubes() - 1);
        for (Entity output : outputs) {
            if (output == null || output == input || !output.isAlive() || isSchrodingerEntityFizzling(output)) {
                continue;
            }
            if (emitted >= max) {
                break;
            }
            markSchrodingerLaserEntityActive(output);
            traceSchrodingerOutputRay(world, output, serverEffects, newSegments, newTargets,
                    alreadyHit, new HashSet<>(visitedSchrodingerChannels),
                    hyperfluidBeam, dyedLaserColor, beamColor);
            emitted++;
        }

        return emitted > 0;
    }

    private static boolean hasVisitedSchrodingerChannel(Entity cube, Set<String> visitedSchrodingerChannels) {
        return cube != null
                && hasSchrodingerChannel(cube)
                && visitedSchrodingerChannels != null
                && visitedSchrodingerChannels.contains(getSchrodingerChannel(cube));
    }

    private static Set<String> copyVisitedSchrodingerChannels(Set<String> visitedSchrodingerChannels) {
        if (visitedSchrodingerChannels == null) {
            return new HashSet<>();
        }
        return new HashSet<>(visitedSchrodingerChannels);
    }

    private static void traceSchrodingerOutputRay(World world, Entity output,
                                                  boolean serverEffects,
                                                  List<LaserSegment> newSegments,
                                                  Set<Target> newTargets,
                                                  Set<Entity> baseAlreadyHit,
                                                  Set<String> visitedSchrodingerChannels,
                                                  boolean hyperfluidBeam,
                                                  DyeColor dyedLaserColor,
                                                  int beamColor) {
        Vector3d beamDirection = normalizeOrFallback(getRedirectionLaserDirection(output), Direction.NORTH);
        Vector3d outputPoint = getRedirectionLaserOutput(output, beamDirection);
        Vector3d start = outputPoint.add(beamDirection.scale(EPSILON));
        Vector3d visualStart = outputPoint;
        double remaining = MAX_RANGE;
        int redirects = 0;
        Set<String> visitedTraceStates = new HashSet<>();
        int maxContinuations = getLaserContinuationCap();
        int maxBeamSegments = getBeamSegmentBudget(maxContinuations);
        DyeColor currentDyedLaserColor = hyperfluidBeam ? null : dyedLaserColor;
        boolean allowMultipleRecoloring = !hyperfluidBeam
                && world.getGameRules().getBoolean(GameRuleInit.DO_LASER_RECOLORING);
        boolean recoloredAfterEmission = false;
        int currentBeamColor = hyperfluidBeam ? 0x33FF00 : (beamColor & 0xFFFFFF);

        
        Set<Entity> alreadyHit = new HashSet<>();
        if (baseAlreadyHit != null) {
            for (Entity entity : baseAlreadyHit) {
                if (!isSchrodingerLaserEntity(entity)) {
                    alreadyHit.add(entity);
                }
            }
        }
        alreadyHit.add(output);

        while (remaining > 0.25D && redirects < maxContinuations && newSegments.size() < maxBeamSegments) {
            Vector3d dir = normalizeOrFallback(beamDirection, Direction.NORTH);
            if (!visitedTraceStates.add(traceLoopKey(start, dir, currentBeamColor, hyperfluidBeam))) {
                break;
            }
            Vector3d wantedEnd = start.add(dir.scale(remaining));
            Vector3d clipbrushLaserHit = net.glacier.common.sorted.clipbrush.ClipbrushZoneManager
                    .firstLaserBoundaryHit(world, start, wantedEnd);
            double clipbrushLaserDist = clipbrushLaserHit == null ? Double.MAX_VALUE : start.distanceTo(clipbrushLaserHit);
            BlockRayTraceResult blockHit = world.clip(new RayTraceContext(start, wantedEnd, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, null));
            Vector3d blockHitPos = blockHit.getType() == RayTraceResult.Type.BLOCK ? blockHit.getLocation() : wantedEnd;
            double blockDist = start.distanceTo(blockHitPos);

            ConfiguredBlockHit configuredBlockHit = findNearestConfiguredLaserBlockOnRay(world, start, blockHitPos, dir, blockDist);
            if (configuredBlockHit != null && configuredBlockHit.distance + 0.0001D < blockDist) {
                blockHit = new BlockRayTraceResult(configuredBlockHit.hitPos, configuredBlockHit.side, configuredBlockHit.pos, false);
                blockHitPos = configuredBlockHit.hitPos;
                blockDist = configuredBlockHit.distance;
            }

            EntityRay entityHit = findNearestCubeOnRay(world, start, blockHitPos, alreadyHit);
            PortalRay portalHit = findNearestPortalOnRay(world, start, wantedEnd, dir);
            boolean portalBeforeBlock = portalHit != null && shouldUsePortalHitBeforeBlock(world, blockHit, blockDist, portalHit);
            boolean clipbrushFirst = clipbrushLaserHit != null
                    && clipbrushLaserDist <= blockDist + 0.0001D
                    && (entityHit == null || clipbrushLaserDist <= entityHit.distance + 0.0001D)
                    && (!portalBeforeBlock || clipbrushLaserDist <= portalHit.distance + 0.0001D);
            if (clipbrushFirst) {
                newSegments.add(new LaserSegment(visualStart, clipbrushLaserHit, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, clipbrushLaserHit, alreadyHit);
                else emitCoincidentClipbrushWallSparks(world, blockHit, blockHitPos, blockDist, clipbrushLaserDist, dir);
                break;
            }
            if (portalHit != null
                    && shouldUsePortalHitBeforeBlock(world, blockHit, blockDist, portalHit)
                    && (entityHit == null || portalHit.distance + 0.0001D < entityHit.distance)) {
                Vector3d visualPortalEnd = portalHit.hitPos.add(dir.scale(VISUAL_OVERLAP));
                newSegments.add(new LaserSegment(visualStart, visualPortalEnd, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, portalHit.hitPos, alreadyHit);
                beamDirection = normalizeOrFallback(portalHit.exitDirection, Direction.NORTH);
                Vector3d teleportedVisualStart = portalHit.exitPos.add(beamDirection.scale(EPSILON));
                start = getPortalExitTraceStart(portalHit, beamDirection);
                visualStart = teleportedVisualStart;
                remaining = MAX_RANGE;
                redirects++;
                continue;
            }

            if (entityHit != null && entityHit.distance + 0.0001D < blockDist) {
                Entity entity = entityHit.entity;
                Vector3d visualEntityHit = getVisualCubeEdgeHit(entity, start, blockHitPos, entityHit.hitPos);
                newSegments.add(new LaserSegment(visualStart, visualEntityHit, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, entityHit.hitPos, alreadyHit);
                if (serverEffects) {
                    fizzleIceCubeOnLaserTouch(entity);
                }

                if (isSchrodingerLaserEntity(entity) && hasWirelessOutputs(entity)) {
                    markSchrodingerLaserEntityActive(entity);
                    alreadyHit.add(entity);

                    
                    if (isSameSchrodingerChannel(output, entity)
                            || hasVisitedSchrodingerChannel(entity, visitedSchrodingerChannels)) {
                        break;
                    }

                    if (emitSchrodingerNetworkFromInput(world, entity, serverEffects,
                            newSegments, newTargets, alreadyHit,
                            copyVisitedSchrodingerChannels(visitedSchrodingerChannels),
                            hyperfluidBeam, currentDyedLaserColor, currentBeamColor)) {
                        break;
                    }

                    break;
                }

                if (entity instanceof StainedGlassCube) {
                    StainedGlassCube stainedCube = (StainedGlassCube) entity;
                    stainedCube.markLaserPassingThrough();
                    if (!hyperfluidBeam && (!recoloredAfterEmission || allowMultipleRecoloring)
                            && (allowMultipleRecoloring || currentDyedLaserColor == DyeColor.WHITE)) {
                        currentDyedLaserColor = stainedCube.getLaserDyeColor();
                        currentBeamColor = DyedLaserUtil.getBeamRgb(currentDyedLaserColor);
                        recoloredAfterEmission = true;
                    }
                    Vector3d passStart = getVisualCubeExitPoint(entity, start, blockHitPos, dir, visualEntityHit);
                    start = passStart.add(dir.scale(EPSILON));
                    visualStart = visualEntityHit;
                    remaining = MAX_RANGE;
                    redirects++;
                    continue;
                }

                if (isReflectiveGlassCubeLaserEntity(entity)) {
                    Vector3d reflectedDirection = getReflectiveGlassCubeDirection(entity, dir, visualEntityHit);
                    Vector3d reflectStart = getReflectiveGlassCubeOutput(entity, reflectedDirection, visualEntityHit);
                    start = reflectStart.add(reflectedDirection.scale(EPSILON));
                    visualStart = visualEntityHit;
                    beamDirection = reflectedDirection;
                    remaining = MAX_RANGE;
                    redirects++;
                    continue;
                }

                if (isRedirectionLaserEntity(entity)) {
                    markRedirectionLaserEntityActive(entity);
                    alreadyHit.add(entity);
                    beamDirection = normalizeOrFallback(getRedirectionLaserDirection(entity), Direction.NORTH);
                    start = getRedirectionLaserOutput(entity, beamDirection);
                    visualStart = start;
                    remaining = hyperfluidBeam ? MAX_RANGE : RedirectionCubeConfig.getLaserDistance(entity);
                    redirects++;
                    continue;
                }
                break;
            }

            if (blockHit.getType() != RayTraceResult.Type.BLOCK) {
                newSegments.add(new LaserSegment(visualStart, blockHitPos, currentBeamColor, true));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, blockHitPos, alreadyHit);
                break;
            }

            BlockPos hitPos = blockHit.getBlockPos();
            BlockState hitState = world.getBlockState(hitPos);
            Block hitBlock = hitState.getBlock();

            if (shouldLaserReflect(hitState)) {
                Vector3d reflectedDirection = reflectDirection(dir, blockHit.getDirection());
                Vector3d reflectPoint = blockHitPos;
                newSegments.add(new LaserSegment(visualStart, reflectPoint, currentBeamColor));
                if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, reflectPoint, alreadyHit);

                if (!hyperfluidBeam
                        && world.getGameRules().getBoolean(GameRuleInit.DO_REFLECTIVE_GLASS_TINTING)
                        && (!recoloredAfterEmission || allowMultipleRecoloring)) {
                    DyeColor reflectiveTint = DyedFizzlerUtil.getColorForReflectiveGlassBlock(hitState.getBlock());
                    if (reflectiveTint != null) {
                        currentDyedLaserColor = reflectiveTint;
                        currentBeamColor = DyedLaserUtil.getBeamRgb(reflectiveTint);
                        recoloredAfterEmission = true;
                    }
                }

                start = getReflectionTraceStart(reflectPoint, reflectedDirection, blockHit.getDirection(), hitState);
                visualStart = reflectPoint;
                beamDirection = reflectedDirection;
                remaining = MAX_RANGE;
                redirects++;
                continue;
            }

            if (!shouldLaserForceSolid(hitState) && shouldLaserPassThrough(hitState)) {
                Vector3d transparentExit = stepPastPassThroughHitbox(world, hitState, hitPos, blockHitPos, dir);
                if (!hyperfluidBeam && (!recoloredAfterEmission || allowMultipleRecoloring)
                        && (allowMultipleRecoloring || currentDyedLaserColor == DyeColor.WHITE)) {
                    DyeColor stainedColor = getStainedGlassLaserColor(hitState);
                    if (stainedColor != null) {
                        Vector3d colorChangePoint = blockHitPos.add(transparentExit.subtract(blockHitPos).scale(0.5D));
                        newSegments.add(new LaserSegment(visualStart, colorChangePoint, currentBeamColor));
                        visualStart = colorChangePoint;
                        currentDyedLaserColor = stainedColor;
                        currentBeamColor = DyedLaserUtil.getBeamRgb(stainedColor);
                        recoloredAfterEmission = true;
                    }
                }
                ImmediateBlockHit immediateBlocked = findImmediateBlockedNeighborAfterPassThrough(world, hitPos, transparentExit, dir);

                if (immediateBlocked != null) {
                    Vector3d visualImmediateHit = transparentExit.subtract(dir.scale(PASS_THROUGH_EXIT_EPSILON));
                    if (immediateBlocked.block instanceof LaserRelayBlock || immediateBlocked.block instanceof LaserCatcherBlock) {
                        visualImmediateHit = visualImmediateHit.add(dir.scale(VISUAL_OVERLAP));
                    }

                    newSegments.add(new LaserSegment(visualStart, visualImmediateHit, currentBeamColor));
                    if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, visualImmediateHit, alreadyHit);

                    if (serverEffects && immediateBlocked.block == Blocks.TNT) {
                        igniteTnt(world, immediateBlocked.pos);
                        break;
                    }

                    if (immediateBlocked.block instanceof LaserRelayBlock) {
                        if (!canLaserActivateRelay(hyperfluidBeam, currentDyedLaserColor, immediateBlocked.block)) {
                            break;
                        }
                        newTargets.add(new Target(immediateBlocked.pos, null));
                        start = stepPastRelayBlockCell(transparentExit, dir, immediateBlocked.pos);
                        visualStart = visualImmediateHit;
                        remaining = MAX_RANGE;
                        redirects++;
                        continue;
                    }

                    if (immediateBlocked.block instanceof LaserCatcherBlock) {
                        if (canLaserActivateCatcher(hyperfluidBeam, currentDyedLaserColor, immediateBlocked.block)
                                && isLaserInsideCatcherActivationWindow(immediateBlocked.state,
                                immediateBlocked.pos,
                                immediateBlocked.side,
                                transparentExit)) {
                            newTargets.add(new Target(immediateBlocked.pos, immediateBlocked.side));
                        }
                        break;
                    }

                    if (!serverEffects) {
                        emitWallSparks(world, visualImmediateHit, immediateBlocked.side, dir);
                    }
                    break;
                }

                start = transparentExit;
                remaining = MAX_RANGE;
                redirects++;
                continue;
            }

            Vector3d visualBlockHit = blockHitPos;
            if (hitBlock instanceof LaserRelayBlock || hitBlock instanceof LaserCatcherBlock) {
                // Regular catchers intentionally sink the beam a tiny amount into the
                // face. The lowered catcher head is already a thin, offset model part;
                // applying that same overlap makes the rendered beam visibly continue
                // through/behind the catcher. Stop exactly at its collision hit instead.
                if (!(hitBlock instanceof LoweredLaserCatcherBlock)) {
                    visualBlockHit = blockHitPos.add(dir.scale(VISUAL_OVERLAP));
                }
            }
            newSegments.add(new LaserSegment(visualStart, visualBlockHit, currentBeamColor));
            if (serverEffects) applyServerLaserSegmentEffects(world, visualStart, blockHitPos, alreadyHit);

            if (serverEffects && hitBlock == Blocks.TNT) {
                igniteTnt(world, hitPos);
                break;
            }

            if (hitBlock instanceof LaserRelayBlock) {
                if (!canLaserActivateRelay(hyperfluidBeam, currentDyedLaserColor, hitBlock)) {
                    break;
                }
                newTargets.add(new Target(hitPos, null));
                start = stepPastRelayBlockCell(blockHitPos, dir, hitPos);
                visualStart = visualBlockHit;
                remaining = MAX_RANGE;
                redirects++;
                continue;
            }

            if (hitBlock instanceof LaserCatcherBlock) {
                if (canLaserActivateCatcher(hyperfluidBeam, currentDyedLaserColor, hitBlock)
                        && isLaserInsideCatcherActivationWindow(hitState, hitPos, blockHit.getDirection(), blockHitPos)) {
                    newTargets.add(new Target(hitPos, blockHit.getDirection()));
                }
                break;
            }

            if (!serverEffects) {
                emitWallSparks(world, blockHitPos, blockHit.getDirection(), dir);
            }
            break;
        }
    }


    private static int getInitialBeamColor(Block emitterBlock, boolean hyperfluidBeam, DyeColor dyedLaserColor) {
        if (hyperfluidBeam) {
            return 0x33FF00;
        }
        if (dyedLaserColor != null) {
            return DyedLaserUtil.getBeamRgb(dyedLaserColor);
        }
        return DyedLaserUtil.getDefaultLaserBeamRgb();
    }

    private static DyeColor getStainedGlassLaserColor(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return null;
        }

        
        if (state.is(Tags.Blocks.GLASS_WHITE) || state.is(Tags.Blocks.GLASS_PANES_WHITE)) return DyeColor.WHITE;
        if (state.is(Tags.Blocks.GLASS_ORANGE) || state.is(Tags.Blocks.GLASS_PANES_ORANGE)) return DyeColor.ORANGE;
        if (state.is(Tags.Blocks.GLASS_MAGENTA) || state.is(Tags.Blocks.GLASS_PANES_MAGENTA)) return DyeColor.MAGENTA;
        if (state.is(Tags.Blocks.GLASS_LIGHT_BLUE) || state.is(Tags.Blocks.GLASS_PANES_LIGHT_BLUE)) return DyeColor.LIGHT_BLUE;
        if (state.is(Tags.Blocks.GLASS_YELLOW) || state.is(Tags.Blocks.GLASS_PANES_YELLOW)) return DyeColor.YELLOW;
        if (state.is(Tags.Blocks.GLASS_LIME) || state.is(Tags.Blocks.GLASS_PANES_LIME)) return DyeColor.LIME;
        if (state.is(Tags.Blocks.GLASS_PINK) || state.is(Tags.Blocks.GLASS_PANES_PINK)) return DyeColor.PINK;
        if (state.is(Tags.Blocks.GLASS_GRAY) || state.is(Tags.Blocks.GLASS_PANES_GRAY)) return DyeColor.GRAY;
        if (state.is(Tags.Blocks.GLASS_LIGHT_GRAY) || state.is(Tags.Blocks.GLASS_PANES_LIGHT_GRAY)) return DyeColor.LIGHT_GRAY;
        if (state.is(Tags.Blocks.GLASS_CYAN) || state.is(Tags.Blocks.GLASS_PANES_CYAN)) return DyeColor.CYAN;
        if (state.is(Tags.Blocks.GLASS_PURPLE) || state.is(Tags.Blocks.GLASS_PANES_PURPLE)) return DyeColor.PURPLE;
        if (state.is(Tags.Blocks.GLASS_BLUE) || state.is(Tags.Blocks.GLASS_PANES_BLUE)) return DyeColor.BLUE;
        if (state.is(Tags.Blocks.GLASS_BROWN) || state.is(Tags.Blocks.GLASS_PANES_BROWN)) return DyeColor.BROWN;
        if (state.is(Tags.Blocks.GLASS_GREEN) || state.is(Tags.Blocks.GLASS_PANES_GREEN)) return DyeColor.GREEN;
        if (state.is(Tags.Blocks.GLASS_RED) || state.is(Tags.Blocks.GLASS_PANES_RED)) return DyeColor.RED;
        if (state.is(Tags.Blocks.GLASS_BLACK) || state.is(Tags.Blocks.GLASS_PANES_BLACK)) return DyeColor.BLACK;

        Block block = state.getBlock();
        ResourceLocation id = block.getRegistryName();
        if (id == null) {
            return null;
        }

        String path = id.getPath();
        if (!(path.endsWith("_stained_glass") || path.endsWith("_stained_glass_pane"))) {
            return null;
        }

        for (DyeColor color : DyeColor.values()) {
            if (path.startsWith(color.getName() + "_")) {
                return color;
            }
        }
        return null;
    }


    private static boolean isFullLaserEmitterBlock(Block block) {
        return block == BlockInit.LASER_EMITTER.get()
                || block == BlockInit.LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isFullDyedLaserEmitterBlock(block);
    }

    private static boolean isFullLoweredLaserEmitterBlock(Block block) {
        return block == BlockInit.LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserEmitterBlock(block);
    }

    private static boolean isWallLaserEmitterBlock(Block block) {
        return block == BlockInit.WALL_LASER_EMITTER.get()
                || block == BlockInit.WALL_LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isWallDyedLaserEmitterBlock(block);
    }

    private static boolean isWallLaserEmitterLoweredBlock(Block block) {
        return block == BlockInit.WALL_LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isWallLoweredDyedLaserEmitterBlock(block);
    }

    private static boolean isThermalHyperfluidEmitterBlock(Block block) {
        if (block == null || block.getRegistryName() == null) return false;
        String path = block.getRegistryName().getPath();
        return path.startsWith("hyperfluid") && path.contains("laser_emitter");
    }

    private static boolean isThermalHyperfluidCatcherBlock(Block block) {
        if (block == null || block.getRegistryName() == null) return false;
        String path = block.getRegistryName().getPath();
        return path.startsWith("hyperfluid") && path.contains("laser_catcher");
    }

    private static boolean isThermalHyperfluidRelayBlock(Block block) {
        if (block == null || block.getRegistryName() == null) return false;
        String path = block.getRegistryName().getPath();
        return path.startsWith("hyperfluid") && path.contains("laser_relay");
    }

    private static boolean isThermalHyperfluidRedirectionEntity(Entity entity) {
        return entity instanceof ThermalHyperfluidRedirectionCube;
    }

    private static boolean canLaserActivateCatcher(boolean hyperfluidBeam, DyeColor laserColor, Block block) {
        if (hyperfluidBeam) {
            return isThermalHyperfluidCatcherBlock(block);
        }
        DyeColor catcherColor = DyedLaserUtil.getColorForLaserCatcherBlock(block);
        if (laserColor != null || catcherColor != null) {
            return laserColor != null && laserColor == catcherColor;
        }
        return !isThermalHyperfluidCatcherBlock(block);
    }

    private static boolean canLaserActivateRelay(boolean hyperfluidBeam, DyeColor laserColor, Block block) {
        if (hyperfluidBeam) {
            return isThermalHyperfluidRelayBlock(block);
        }
        DyeColor relayColor = DyedLaserUtil.getColorForLaserRelayBlock(block);
        if (laserColor != null || relayColor != null) {
            return laserColor != null && laserColor == relayColor;
        }
        return !isThermalHyperfluidRelayBlock(block);
    }

    private static double getNextHyperfluidDownwardForce(double travelSinceReset,
                                                         double currentDownwardForce,
                                                         double traveled,
                                                         boolean upwardLob,
                                                         double configuredBendDistance) {
        double baseDelay = RedirectionCubeConfig.clampBendDistance(configuredBendDistance);
        double gravityDelay = upwardLob ? baseDelay * (HYPERFLUID_UPWARD_GRAVITY_DELAY_BLOCKS / HYPERFLUID_GRAVITY_DELAY_BLOCKS)
                : baseDelay;
        if (travelSinceReset <= gravityDelay) {
            return 0.0D;
        }

        double gravityPerBlock = upwardLob ? HYPERFLUID_UPWARD_GRAVITY_PER_BLOCK : HYPERFLUID_GRAVITY_PER_BLOCK;
        double maxDownwardForce = upwardLob ? HYPERFLUID_UPWARD_MAX_DOWNWARD_FORCE : HYPERFLUID_MAX_DOWNWARD_FORCE;
        double gravityTravel = Math.max(0.0D, traveled);
        double next = currentDownwardForce + gravityPerBlock * gravityTravel;
        return Math.min(next, maxDownwardForce);
    }

    private static boolean isHyperfluidUpwardLobDirection(Vector3d direction, Vector3d gravityDirection) {
        if (direction == null || direction.lengthSqr() <= 0.000001D) {
            return false;
        }

        Vector3d gravityDown = normalizeGravityDirection(gravityDirection);
        Vector3d gravityUp = gravityDown.scale(-1.0D);
        return direction.normalize().dot(gravityUp) > HYPERFLUID_UPWARD_LOB_TRIGGER_Y;
    }

    private static Vector3d applyHyperfluidGravity(Vector3d direction,
                                                    double downwardForce,
                                                    Vector3d gravityDirection,
                                                    Direction fallback) {
        Vector3d base = normalizeOrFallback(direction, fallback);
        if (downwardForce <= 0.0D) {
            return base;
        }

        Vector3d gravityDown = normalizeGravityDirection(gravityDirection);
        return normalizeOrFallback(base.add(gravityDown.scale(downwardForce)), fallback);
    }

    private static Vector3d getEntityGravityDownDirection(Entity entity) {
        if (entity == null) {
            return new Vector3d(0.0D, -1.0D, 0.0D);
        }

        return normalizeGravityDirection(
                GravityModCompat.localToWorld(entity, new Vector3d(0.0D, -1.0D, 0.0D)));
    }

    private static Vector3d normalizeGravityDirection(Vector3d gravityDirection) {
        if (gravityDirection == null || gravityDirection.lengthSqr() <= 0.000001D) {
            return new Vector3d(0.0D, -1.0D, 0.0D);
        }
        return gravityDirection.normalize();
    }

    private static boolean isLaserInsideCatcherActivationWindow(BlockState state, BlockPos pos,
                                                                 Direction hitSide, Vector3d hitPos) {
        if (state == null || !(state.getBlock() instanceof LaserCatcherBlock)
                || pos == null || hitSide == null || hitPos == null) {
            return false;
        }

        double x = hitPos.x - pos.getX();
        double y = hitPos.y - pos.getY();
        double z = hitPos.z - pos.getZ();

        // The lowered catcher's head protrudes/rolls away from the owning block's
        // vanilla facing plane. A ray can therefore enter the real catcher head
        // through a lateral face. Do the model-space head test first and do NOT
        // reject it merely because BlockRayTraceResult#getDirection differs from
        // FACING. The normal catcher still keeps PortalMod's facing-side rule.
        if (state.getBlock() instanceof LoweredLaserCatcherBlock) {
            return LoweredLaserCatcherGeometry.isPointInsideHead(state, new Vector3d(x, y, z));
        }

        Direction facing = state.getValue(LaserCatcherBlock.FACING);
        if (facing != hitSide) {
            return false;
        }

        switch (facing) {
            case NORTH:
            case SOUTH:
                return isInsideCenteredCatcherAperture(x) && isInsideCenteredCatcherAperture(y);
            case EAST:
            case WEST:
                return isInsideCenteredCatcherAperture(z) && isInsideCenteredCatcherAperture(y);
            case UP:
            case DOWN:
                return isInsideCenteredCatcherAperture(x) && isInsideCenteredCatcherAperture(z);
            default:
                return false;
        }
    }

    private static boolean isInsideCenteredCatcherAperture(double coordinate) {
        return coordinate >= CATCHER_ACTIVATION_MIN - CATCHER_ACTIVATION_EPSILON
                && coordinate <= CATCHER_ACTIVATION_MAX + CATCHER_ACTIVATION_EPSILON;
    }

    private static boolean isEmitterFaceImmediatelyBlocked(World world, BlockPos emitterPos, BlockState emitterState, Direction emitterFacing) {
        if (world == null || emitterPos == null || emitterFacing == null) {
            return false;
        }

        if (emitterState != null
                && isWallLaserEmitterBlock(emitterState.getBlock())) {
            return false;
        }

        BlockPos frontPos = emitterPos.relative(emitterFacing);
        BlockState frontState = world.getBlockState(frontPos);
        Block frontBlock = frontState.getBlock();

        if (frontState.isAir(world, frontPos)) {
            return false;
        }

        
        if (frontBlock instanceof LaserRelayBlock || frontBlock instanceof LaserCatcherBlock) {
            return false;
        }

        if (shouldLaserReflect(frontState) || shouldLaserForceSolid(frontState)) {
            return true;
        }

        if (isLaserPassThroughConfigured(frontState) && !shouldLaserPassThrough(frontState)) {
            return true;
        }

        if (shouldLaserPassThrough(frontState)) {
            return false;
        }

        VoxelShape shape = frontState.getCollisionShape(world, frontPos);
        return !shape.isEmpty();
    }


    private static boolean shouldLaserForceSolid(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();

        if (net.glacier.GlacierConfig.isLaserSolidBlacklisted(id)
                || isLaserSolidDatapackBlacklisted(state)) {
            return false;
        }

        if (isCombinationFizzlerMode(state, CombinationFizzlerMode.LIGHT_DISRUPTION_FIELD)) {
            return true;
        }

        return net.glacier.GlacierConfig.isLaserSolidWhitelisted(id)
                || isLaserSolidDatapackWhitelisted(state);
    }


    private static boolean shouldLaserReflect(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();

        if (net.glacier.GlacierConfig.isLaserReflectingBlacklisted(id)
                || isLaserReflectingDatapackBlacklisted(state)) {
            return false;
        }

        if (isCombinationFizzlerMode(state, CombinationFizzlerMode.REFRACTIVE_SMOKESCREEN_FIELD)) {
            return true;
        }

        if (net.glacier.GlacierConfig.isLaserReflectingWhitelisted(id)
                || isLaserReflectingDatapackWhitelisted(state)) {
            return true;
        }

        
        return isDefaultReflectiveTintedGlass(id) || isDefaultReflectiveGlacierGlass(id);
    }

    private static boolean isDefaultReflectiveTintedGlass(ResourceLocation id) {
        return VANILLA_BACKPORT_TINTED_GLASS.equals(id);
    }

    private static boolean isDefaultReflectiveGlacierGlass(ResourceLocation id) {
        return id != null
                && "glacier".equals(id.getNamespace())
                && ("reflection_gel".equals(id.getPath())
                || "reflective_glass".equals(id.getPath())
                || "reflective_glass_pane".equals(id.getPath())
                || id.getPath().endsWith("_stained_reflective_glass")
                || id.getPath().endsWith("_stained_reflective_glass_pane"));
    }

    private static boolean isCombinationFizzlerMode(BlockState state, CombinationFizzlerMode mode) {
        if (state == null || mode == null) {
            return false;
        }

        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock
                && state.hasProperty(CombinationFizzlerEmitterBlock.MODE)) {
            return state.getValue(CombinationFizzlerEmitterBlock.MODE) == mode;
        }

        if (state.getBlock() instanceof CombinationFizzlerFieldBlock
                && state.hasProperty(CombinationFizzlerFieldBlock.MODE)) {
            return state.getValue(CombinationFizzlerFieldBlock.MODE) == mode;
        }

        return false;
    }


    private static Vector3d reflectDirection(Vector3d direction, Direction hitSide) {
        Vector3d normal = Vector3d.atLowerCornerOf(hitSide.getNormal()).normalize();
        Vector3d incoming = normalizeOrFallback(direction, hitSide.getOpposite());
        double dot = incoming.dot(normal);
        Vector3d reflected = incoming.subtract(normal.scale(2.0D * dot));

        return normalizeOrFallback(reflected, hitSide);
    }



    private static Vector3d getReflectionTraceStart(Vector3d hitPoint, Vector3d reflectedDirection,
                                                    Direction hitSide, BlockState hitState) {
        if (isRefractiveSmokescreenReflector(hitState)) {
            Vector3d outwardNormal = Vector3d.atLowerCornerOf(hitSide.getNormal()).normalize();
            return hitPoint
                    .add(outwardNormal.scale(REFRACTIVE_SMOKESCREEN_SURFACE_CLEARANCE))
                    .add(reflectedDirection.scale(EPSILON));
        }

        return hitPoint.add(reflectedDirection.scale(EPSILON));
    }

    private static boolean isRefractiveSmokescreenReflector(BlockState state) {
        if (isCombinationFizzlerMode(state, CombinationFizzlerMode.REFRACTIVE_SMOKESCREEN_FIELD)) {
            return true;
        }

        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null || !"glacier".equals(id.getNamespace())) {
            return false;
        }

        String path = id.getPath();
        return "refractive_smokescreen_field_field".equals(path)
                || "refractive_smokescreen_field_emitter".equals(path);
    }


    private static boolean shouldLaserPassThrough(BlockState state) {
        Block block = state.getBlock();
        ResourceLocation id = block.getRegistryName();

        if (isLaserPassThroughDatapackBlacklisted(state)) {
            return false;
        }

        if (isAperturePropsLaserWindow(id)) {
            return true;
        }

        if (net.glacier.GlacierConfig.isLaserPassThroughBlacklisted(id)) {
            return false;
        }

        if (net.glacier.GlacierConfig.isLaserPassThroughWhitelisted(id)
                || isLaserPassThroughDatapackWhitelisted(state)) {
            return true;
        }

        if (state.is(Tags.Blocks.GLASS)
                || state.is(Tags.Blocks.GLASS_PANES)
                || state.getMaterial() == Material.GLASS) {
            return true;
        }

        if (block == Blocks.CHAIN || block == Blocks.IRON_BARS || block == Blocks.BARRIER) {
            return true;
        }

        if (id != null) {
            String path = id.getPath();
            if (path != null && (path.contains("force_deflection_field") || path.contains("physics_repulsion_field"))) {
                return true;
            }
        }

        return isPortalModMeshOrFrame(state);
    }

    private static boolean isAperturePropsLaserWindow(ResourceLocation id) {
        return APERTUREPROPS_TESTING_WINDOW.equals(id)
                || APERTUREPROPS_SAFETY_WINDOW.equals(id)
                || APERTUREPROPS_DECAYED_SAFETY_WINDOW.equals(id);
    }

    private static boolean isLaserPassThroughConfigured(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        return net.glacier.GlacierConfig.isLaserPassThroughBlacklisted(id)
                || net.glacier.GlacierConfig.isLaserPassThroughWhitelisted(id)
                || isLaserPassThroughDatapackBlacklisted(state)
                || isLaserPassThroughDatapackWhitelisted(state);
    }

    private static boolean isLaserPassThroughDatapackWhitelisted(BlockState state) {
        return hasBlockTag(state, LASER_PASS_THROUGH_WHITELIST_TAG)
                || hasBlockTag(state, LASER_PASS_THROUGH_NESTED_WHITELIST_TAG);
    }

    private static boolean isLaserPassThroughDatapackBlacklisted(BlockState state) {
        return hasBlockTag(state, LASER_PASS_THROUGH_BLACKLIST_TAG)
                || hasBlockTag(state, LASER_PASS_THROUGH_NESTED_BLACKLIST_TAG);
    }

    private static boolean isLaserReflectingDatapackWhitelisted(BlockState state) {
        return hasBlockTag(state, LASER_REFLECTING_WHITELIST_TAG)
                || hasBlockTag(state, LASER_REFLECTING_NESTED_WHITELIST_TAG);
    }

    private static boolean isLaserReflectingDatapackBlacklisted(BlockState state) {
        return hasBlockTag(state, LASER_REFLECTING_BLACKLIST_TAG)
                || hasBlockTag(state, LASER_REFLECTING_NESTED_BLACKLIST_TAG);
    }

    private static boolean isLaserSolidDatapackWhitelisted(BlockState state) {
        return hasBlockTag(state, LASER_SOLID_WHITELIST_TAG)
                || hasBlockTag(state, LASER_SOLID_NESTED_WHITELIST_TAG);
    }

    private static boolean isLaserSolidDatapackBlacklisted(BlockState state) {
        return hasBlockTag(state, LASER_SOLID_BLACKLIST_TAG)
                || hasBlockTag(state, LASER_SOLID_NESTED_BLACKLIST_TAG);
    }

    private static boolean hasBlockTag(BlockState state, net.minecraft.tags.ITag.INamedTag<Block> tag) {
        if (state == null || state.getBlock() == null || tag == null) {
            return false;
        }

        
        try {
            return state.is(tag);
        } catch (IllegalStateException unboundOptionalTag) {
            return false;
        }
    }


    private static boolean isPortalModMeshOrFrame(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();
        if (namespace == null || !namespace.contains("portal")) {
            return false;
        }

        return path.contains("mesh")
                || path.contains("frame")
                || path.contains("wire_mesh")
                || path.contains("barred_iron")
                || path.contains("meshed_iron");
    }
    private static ConfiguredBlockHit findNearestConfiguredLaserBlockOnRay(World world, Vector3d start, Vector3d end,
                                                                            Vector3d direction, double maxDistance) {
        double segmentDistance = Math.min(start.distanceTo(end), maxDistance);
        if (!Double.isFinite(segmentDistance) || segmentDistance <= EPSILON) {
            return null;
        }

        Vector3d dir = normalizeOrFallback(direction, Direction.NORTH);
        int x = (int)Math.floor(start.x);
        int y = (int)Math.floor(start.y);
        int z = (int)Math.floor(start.z);

        int stepX = dir.x > 0.0D ? 1 : -1;
        int stepY = dir.y > 0.0D ? 1 : -1;
        int stepZ = dir.z > 0.0D ? 1 : -1;

        double tMaxX = initialRayCellDistance(start.x, x, dir.x, stepX);
        double tMaxY = initialRayCellDistance(start.y, y, dir.y, stepY);
        double tMaxZ = initialRayCellDistance(start.z, z, dir.z, stepZ);

        double tDeltaX = rayCellStepDistance(dir.x);
        double tDeltaY = rayCellStepDistance(dir.y);
        double tDeltaZ = rayCellStepDistance(dir.z);

        ConfiguredBlockHit best = null;
        int checkedCells = 0;
        double currentDistance = 0.0D;

        while (currentDistance <= segmentDistance + 0.0001D && checkedCells++ < MAX_CONFIGURED_RAY_CELLS) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(pos);

            // Lowered catcher geometry can protrude into a neighboring block cell.
            // Vanilla World#clip only visits the owner block when the ray crosses
            // that cell, so a visible protruding rail/head could otherwise be
            // skipped entirely. Probe this DDA cell and its six direct neighbors
            // against the catcher's exact authored shape and keep the nearest hit.
            for (Direction probe : Direction.values()) {
                BlockPos catcherPos = pos.relative(probe);
                best = nearerLoweredCatcherHit(world, catcherPos, start, end, dir, segmentDistance, best);
            }
            best = nearerLoweredCatcherHit(world, pos, start, end, dir, segmentDistance, best);

            if (!state.isAir(world, pos) && state.getCollisionShape(world, pos).isEmpty()) {
                if (shouldLaserReflect(state) || shouldLaserForceSolid(state) || isLaserPassThroughConfigured(state)) {
                    VoxelShape interactionShape = getLaserInteractionShape(world, state, pos);
                    if (!interactionShape.isEmpty()) {
                        for (AxisAlignedBB localBox : interactionShape.toAabbs()) {
                            AxisAlignedBB box = localBox.move(pos);
                            Optional<Vector3d> hit = box.clip(start, end);
                            if (!hit.isPresent()) {
                                continue;
                            }

                            double distance = start.distanceTo(hit.get());
                            if (distance < EPSILON || distance > segmentDistance + 0.0001D) {
                                continue;
                            }

                            if (best == null || distance < best.distance) {
                                best = new ConfiguredBlockHit(pos, hit.get(), getBoxHitSide(box, hit.get(), dir), distance);
                            }
                        }
                    }
                }
            }

            if (best != null && best.distance <= nextRayCellBoundaryDistance(tMaxX, tMaxY, tMaxZ) + 0.0001D) {
                return best;
            }

            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                currentDistance = tMaxX;
                tMaxX += tDeltaX;
                x += stepX;
            } else if (tMaxY <= tMaxZ) {
                currentDistance = tMaxY;
                tMaxY += tDeltaY;
                y += stepY;
            } else {
                currentDistance = tMaxZ;
                tMaxZ += tDeltaZ;
                z += stepZ;
            }
        }

        return best;
    }

    private static ConfiguredBlockHit nearerLoweredCatcherHit(World world, BlockPos pos,
                                                               Vector3d start, Vector3d end, Vector3d dir,
                                                               double segmentDistance, ConfiguredBlockHit currentBest) {
        if (world == null || pos == null) {
            return currentBest;
        }

        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof LoweredLaserCatcherBlock)) {
            return currentBest;
        }

        ConfiguredBlockHit best = currentBest;
        VoxelShape shape = LoweredLaserCatcherGeometry.fullLaserShape(state);
        for (AxisAlignedBB localBox : shape.toAabbs()) {
            AxisAlignedBB box = localBox.move(pos);
            Optional<Vector3d> hit = box.clip(start, end);
            if (!hit.isPresent()) {
                continue;
            }

            double distance = start.distanceTo(hit.get());
            if (distance < EPSILON || distance > segmentDistance + 0.0001D) {
                continue;
            }

            if (best == null || distance < best.distance) {
                best = new ConfiguredBlockHit(pos, hit.get(), getBoxHitSide(box, hit.get(), dir), distance);
            }
        }
        return best;
    }

    private static double initialRayCellDistance(double startCoord, int cellCoord, double directionCoord, int step) {
        if (Math.abs(directionCoord) < 0.000001D) {
            return Double.POSITIVE_INFINITY;
        }

        double boundary = step > 0 ? cellCoord + 1.0D : cellCoord;
        double distance = (boundary - startCoord) / directionCoord;
        return distance < 0.0D ? 0.0D : distance;
    }

    private static double rayCellStepDistance(double directionCoord) {
        return Math.abs(directionCoord) < 0.000001D ? Double.POSITIVE_INFINITY : Math.abs(1.0D / directionCoord);
    }

    private static double nextRayCellBoundaryDistance(double tMaxX, double tMaxY, double tMaxZ) {
        return Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
    }


    private static Direction getBoxHitSide(AxisAlignedBB box, Vector3d hit, Vector3d direction) {
        double edge = 0.00010D;

        if (hit.x <= box.minX + edge) return Direction.WEST;
        if (hit.x >= box.maxX - edge) return Direction.EAST;
        if (hit.y <= box.minY + edge) return Direction.DOWN;
        if (hit.y >= box.maxY - edge) return Direction.UP;
        if (hit.z <= box.minZ + edge) return Direction.NORTH;
        if (hit.z >= box.maxZ - edge) return Direction.SOUTH;

        double absX = Math.abs(direction.x);
        double absY = Math.abs(direction.y);
        double absZ = Math.abs(direction.z);

        if (absX >= absY && absX >= absZ) return direction.x > 0.0D ? Direction.WEST : Direction.EAST;
        if (absY >= absX && absY >= absZ) return direction.y > 0.0D ? Direction.DOWN : Direction.UP;
        return direction.z > 0.0D ? Direction.NORTH : Direction.SOUTH;
    }

    private static VoxelShape getLaserInteractionShape(World world, BlockState state, BlockPos pos) {
        if (state != null && state.getBlock() instanceof LoweredLaserCatcherBlock) {
            return LoweredLaserCatcherGeometry.fullLaserShape(state);
        }

        VoxelShape collisionShape = state.getCollisionShape(world, pos);
        if (!collisionShape.isEmpty()) {
            return collisionShape;
        }

        return state.getShape(world, pos);
    }


    private static Vector3d stepPastPassThroughHitbox(World world, BlockState state, BlockPos blockPos,
                                                        Vector3d hitPos, Vector3d direction) {
        VoxelShape collisionShape = state.getCollisionShape(world, blockPos);
        boolean usingOutlineShape = collisionShape.isEmpty();
        VoxelShape shape = usingOutlineShape ? getLaserInteractionShape(world, state, blockPos) : collisionShape;

        if (shape.isEmpty()) {
            return hitPos.add(direction.scale(PASS_THROUGH_EXIT_EPSILON));
        }

        Vector3d insidePoint = hitPos.add(direction.scale(PASS_THROUGH_EXIT_EPSILON));
        double exitDistance = findNearestExitDistance(shape, blockPos, insidePoint, direction);

        if (Double.isFinite(exitDistance)) {
            return insidePoint.add(direction.scale(exitDistance + PASS_THROUGH_EXIT_EPSILON));
        }

        if (usingOutlineShape) {
            return hitPos.add(direction.scale(PASS_THROUGH_EXIT_EPSILON));
        }

        return stepPastWholeBlockCell(hitPos, direction, blockPos);
    }

    private static double findNearestExitDistance(VoxelShape shape, BlockPos blockPos, Vector3d insidePoint, Vector3d direction) {
        double best = Double.POSITIVE_INFINITY;

        for (AxisAlignedBB localBox : shape.toAabbs()) {
            AxisAlignedBB worldBox = localBox.move(blockPos);
            if (!containsPoint(worldBox, insidePoint, 0.001D)) {
                continue;
            }

            double exit = distanceToExitBox(worldBox, insidePoint, direction);
            if (exit >= 0.0D && exit < best) {
                best = exit;
            }
        }

        return best;
    }

    private static double distanceToExitBox(AxisAlignedBB box, Vector3d point, Vector3d direction) {
        double best = Double.POSITIVE_INFINITY;

        if (direction.x > 0.000001D) best = Math.min(best, (box.maxX - point.x) / direction.x);
        else if (direction.x < -0.000001D) best = Math.min(best, (box.minX - point.x) / direction.x);

        if (direction.y > 0.000001D) best = Math.min(best, (box.maxY - point.y) / direction.y);
        else if (direction.y < -0.000001D) best = Math.min(best, (box.minY - point.y) / direction.y);

        if (direction.z > 0.000001D) best = Math.min(best, (box.maxZ - point.z) / direction.z);
        else if (direction.z < -0.000001D) best = Math.min(best, (box.minZ - point.z) / direction.z);

        return best;
    }

    private static ImmediateBlockHit findImmediateBlockedNeighborAfterPassThrough(World world, BlockPos passThroughPos,
                                                                                  Vector3d passThroughExit, Vector3d direction) {
        Vector3d probe = passThroughExit.add(direction.scale(PASS_THROUGH_EXIT_EPSILON));
        BlockPos probePos = new BlockPos(probe.x, probe.y, probe.z);

        if (probePos.equals(passThroughPos)) {
            return null;
        }

        BlockState probeState = world.getBlockState(probePos);

        if (shouldLaserReflect(probeState)) {
            return null;
        }

        if (!shouldLaserForceSolid(probeState) && shouldLaserPassThrough(probeState)) {
            return null;
        }

        Direction side = Direction.getNearest(-direction.x, -direction.y, -direction.z);
        if (shouldLaserForceSolid(probeState)
                || (isLaserPassThroughConfigured(probeState) && !shouldLaserPassThrough(probeState))) {
            return new ImmediateBlockHit(probePos, probeState, probeState.getBlock(), side);
        }

        VoxelShape collisionShape = probeState.getCollisionShape(world, probePos);
        if (collisionShape.isEmpty() || !shapeContainsWorldPoint(collisionShape, probePos, probe, 0.001D)) {
            return null;
        }

        return new ImmediateBlockHit(probePos, probeState, probeState.getBlock(), side);
    }

    private static boolean shapeContainsWorldPoint(VoxelShape shape, BlockPos blockPos, Vector3d point, double inflate) {
        for (AxisAlignedBB localBox : shape.toAabbs()) {
            if (containsPoint(localBox.move(blockPos), point, inflate)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsPoint(AxisAlignedBB box, Vector3d point, double inflate) {
        return point.x >= box.minX - inflate && point.x <= box.maxX + inflate
                && point.y >= box.minY - inflate && point.y <= box.maxY + inflate
                && point.z >= box.minZ - inflate && point.z <= box.maxZ + inflate;
    }

    private static Vector3d stepPastRelayBlockCell(Vector3d hitPos, Vector3d direction, BlockPos relayPos) {
        return stepPastWholeBlockCell(hitPos, direction, relayPos)
                .add(normalizeOrFallback(direction, Direction.NORTH).scale(PASS_THROUGH_EXIT_EPSILON));
    }

    private static Vector3d stepPastWholeBlockCell(Vector3d hitPos, Vector3d direction, BlockPos blockPos) {
        double t = Double.POSITIVE_INFINITY;

        if (Math.abs(direction.x) > 0.000001D) {
            double planeX = direction.x > 0.0D ? blockPos.getX() + 1.0D : blockPos.getX();
            double tx = (planeX - hitPos.x) / direction.x;
            if (tx > 0.0D) t = Math.min(t, tx);
        }
        if (Math.abs(direction.y) > 0.000001D) {
            double planeY = direction.y > 0.0D ? blockPos.getY() + 1.0D : blockPos.getY();
            double ty = (planeY - hitPos.y) / direction.y;
            if (ty > 0.0D) t = Math.min(t, ty);
        }
        if (Math.abs(direction.z) > 0.000001D) {
            double planeZ = direction.z > 0.0D ? blockPos.getZ() + 1.0D : blockPos.getZ();
            double tz = (planeZ - hitPos.z) / direction.z;
            if (tz > 0.0D) t = Math.min(t, tz);
        }

        if (!Double.isFinite(t)) {
            t = PASS_THROUGH_EXIT_EPSILON;
        }
        return hitPos.add(direction.scale(t + PASS_THROUGH_EXIT_EPSILON));
    }

    private static boolean shouldUsePortalHitBeforeBlock(World world, BlockRayTraceResult blockHit, double blockDist, PortalRay portalHit) {
        if (portalHit == null) {
            return false;
        }

        if (blockHit == null || blockHit.getType() != RayTraceResult.Type.BLOCK) {
            return true;
        }

        if (portalHit.distance + 0.0001D < blockDist) {
            return true;
        }

        if (AperturePropsSlantBridge.isOpeningBlock(portalHit.portal, blockHit.getBlockPos())) {
            return true;
        }

        
        if (portalHit.distance <= blockDist + PORTAL_SOLID_SURFACE_GRACE) {
            BlockState firstState = world.getBlockState(blockHit.getBlockPos());
            return isPortalLikeBlock(firstState);
        }

        return false;
    }

    private static boolean isPortalLikeBlock(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();
        return containsPortalName(namespace)
                || containsPortalName(path)
                || isAperturePropsSlantedPortalSurface(id);
    }

    private static boolean isAperturePropsSlantedPortalSurface(ResourceLocation id) {
        if (id == null || !"apertureprops".equals(id.getNamespace())) {
            return false;
        }

        String path = id.getPath();
        return "framed_slope".equals(path)
                || "framed_slope_slab".equals(path)
                || "framed_elevated_slope_slab".equals(path)
                || "framed_slope_panel".equals(path)
                || "framed_elevated_slope_panel".equals(path);
    }

    private static boolean containsPortalName(String value) {
        if (value == null) {
            return false;
        }

        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("portal");
    }


    private static HyperfluidRayCache createHyperfluidRayCache(World world, BlockPos origin) {
        AxisAlignedBB search = new AxisAlignedBB(origin).inflate(MAX_RANGE + 2.0D);
        List<Entity> cubes = world.getEntities((Entity) null, search, e -> (e instanceof Cube || isAperturePropsRedirectionCube(e))
                && !isLaserPassThroughEntity(e));
        List<PortalEntity> portals = PortalEntity.getOpenPortals(world, search, p -> true);
        return new HyperfluidRayCache(search, cubes, portals);
    }

    private static boolean isSegmentInsideCache(HyperfluidRayCache cache, Vector3d start, Vector3d end) {
        return cache != null
                && cache.searchBox.inflate(0.01D).contains(start)
                && cache.searchBox.inflate(0.01D).contains(end);
    }

    private static PortalRay findNearestPortalOnRay(World world, HyperfluidRayCache cache,
                                                    Vector3d start, Vector3d end, Vector3d direction) {
        if (isSegmentInsideCache(cache, start, end)) {
            return findNearestPortalOnRay(cache.portalCandidates, world, start, end, direction);
        }
        return findNearestPortalOnRay(world, start, end, direction);
    }

    private static PortalRay findNearestPortalOnRay(World world, Vector3d start, Vector3d end, Vector3d direction) {
        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)).inflate(1.25D);
        return findNearestPortalOnRay(PortalEntity.getOpenPortals(world, search, p -> true), world, start, end, direction);
    }

    private static PortalRay findNearestPortalOnRay(List<PortalEntity> portals, World world,
                                                    Vector3d start, Vector3d end, Vector3d direction) {
        Vector3d dir = direction.normalize();
        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)).inflate(1.25D);

        PortalRay best = null;
        for (PortalEntity portal : portals) {
            try {
                if (!search.intersects(portal.getBoundingBox())) continue;
            } catch (Throwable ignored) {
                continue;
            }

            Optional<PortalEntity> otherOptional = portal.getOtherPortal();
            if (!otherOptional.isPresent()) continue;
            PortalEntity otherPortal = otherOptional.get();
            if (otherPortal.level != world) continue;

            PortalPlane plane = getPortalPlane(portal);
            Vector3d normal = plane.normal;
            double denom = dir.dot(normal);
            if (Math.abs(denom) <= 0.000001D) continue;

            Vector3d portalPos = plane.center;
            double t = portalPos.subtract(start).dot(normal) / denom;
            double maxDistance = start.distanceTo(end);
            if (t < -PORTAL_HIT_TOLERANCE || t > maxDistance + EPSILON) continue;
            if (t < 0.0D) t = 0.0D;

            Vector3d hit = start.add(dir.scale(t));

            if (!isWithinPortalOpening(portal, hit)) continue;

            Vector3d exitPos = portal.teleportPoint(new Vec3(hit)).to3d();
            Vector3d exitDir = portal.teleportVector(new Vec3(dir)).to3d();
            if (exitDir.lengthSqr() <= 0.000001D) continue;
            exitDir = exitDir.normalize();

            PortalRay ray = new PortalRay(portal, otherPortal, hit, exitPos, exitDir, t);
            if (best == null || ray.distance < best.distance) {
                best = ray;
            }
        }
        return best;
    }

    private static boolean isWithinPortalOpening(PortalEntity portal, Vector3d hit) {
        final Vec3 projected;
        try {
            projected = portal.projectPointOnPortalSurface(new Vec3(hit));
        } catch (Throwable ignored) {
            return false;
        }

        double localX = projected.x;
        double localY = projected.y;
        if (!Double.isFinite(localX) || !Double.isFinite(localY)) {
            return false;
        }

        if (localX < -0.5D - PORTAL_MASK_EDGE_EPSILON
                || localX > 0.5D + PORTAL_MASK_EDGE_EPSILON
                || localY < -1.0D - PORTAL_MASK_EDGE_EPSILON
                || localY > 1.0D + PORTAL_MASK_EDGE_EPSILON) {
            return false;
        }

        double u = Math.max(0.0D, Math.min(1.0D, localX + 0.5D));
        double v = Math.max(0.0D, Math.min(1.0D, (localY + 1.0D) * 0.5D));
        int column = Math.min(PORTAL_MASK_WIDTH - 1, (int) Math.floor(u * PORTAL_MASK_WIDTH));
        int row = Math.min(PORTAL_MASK_HEIGHT - 1, (int) Math.floor(v * PORTAL_MASK_HEIGHT));

        return (PORTAL_MASK_ROWS[row] & (1 << column)) != 0;
    }


    private static Vector3d getPortalExitTraceStart(PortalRay portalHit, Vector3d exitDirection) {
        Vector3d direction = normalizeOrFallback(exitDirection, Direction.NORTH);
        Vector3d start = portalHit.exitPos.add(direction.scale(EPSILON));

        Optional<AperturePropsSlantData> slant = AperturePropsSlantBridge.read(portalHit.otherPortal);
        if (!slant.isPresent()) {
            return start;
        }

        
        Vector3d normal = slant.get().normal;
        double normalDot = direction.dot(normal);
        if (Math.abs(normalDot) <= 0.000001D) {
            return start;
        }

        Vector3d clearNormal = normalDot >= 0.0D ? normal : normal.scale(-1.0D);
        return start.add(clearNormal.scale(APERTUREPROPS_SLANTED_EXIT_CLEARANCE));
    }

    
    private static PortalPlane getPortalPlane(PortalEntity portal) {
        Optional<AperturePropsSlantData> slant = AperturePropsSlantBridge.read(portal);
        Vector3d normal = slant.map(data -> data.normal)
                .orElseGet(() -> normalizeOrFallback(new Vec3(portal.getNormal()).to3d(), portal.getDirection()));
        Vector3d up = slant.map(data -> data.up)
                .orElseGet(() -> Vector3d.atLowerCornerOf(portal.getUpVector().getNormal()).normalize());

        up = up.subtract(normal.scale(up.dot(normal)));
        if (up.lengthSqr() <= 0.000001D) {
            up = Vector3d.atLowerCornerOf(portal.getUpVector().getNormal()).normalize();
            up = up.subtract(normal.scale(up.dot(normal)));
        }
        if (up.lengthSqr() <= 0.000001D) {
            up = Math.abs(normal.y) < 0.90D ? new Vector3d(0.0D, 1.0D, 0.0D) : new Vector3d(0.0D, 0.0D, 1.0D);
            up = up.subtract(normal.scale(up.dot(normal)));
        }
        up = up.normalize();

        Vector3d right = up.cross(normal);
        if (right.lengthSqr() <= 0.000001D) {
            right = normal.cross(new Vector3d(0.0D, 1.0D, 0.0D));
            if (right.lengthSqr() <= 0.000001D) {
                right = normal.cross(new Vector3d(0.0D, 0.0D, 1.0D));
            }
        }
        right = right.normalize();

        return new PortalPlane(portal.position(), normal, right, up);
    }


    private static EntityRay findNearestCubeOnRay(World world, HyperfluidRayCache cache,
                                                   Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        if (isSegmentInsideCache(cache, start, end)) {
            return findNearestCubeOnRay(cache.cubeCandidates, start, end, alreadyHit);
        }
        return findNearestCubeOnRay(world, start, end, alreadyHit);
    }

    private static EntityRay findNearestCubeOnRay(World world, Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)).inflate(0.75D);
        List<Entity> entities = world.getEntities((Entity) null, search, e -> (e instanceof Cube || isAperturePropsRedirectionCube(e))
                && !isLaserPassThroughEntity(e)
                && !IcePickConfig.ignoresLasers(e)
                && !alreadyHit.contains(e));
        return findNearestCubeOnRay(entities, start, end, alreadyHit);
    }

    private static EntityRay findNearestCubeOnRay(List<Entity> entities, Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)).inflate(0.75D);
        EntityRay best = null;
        for (Entity entity : entities) {
            if (entity == null || alreadyHit.contains(entity) || isLaserPassThroughEntity(entity)
                    || IcePickConfig.ignoresLasers(entity)) continue;
            try {
                if (!search.intersects(entity.getBoundingBox().inflate(0.75D))) continue;
            } catch (Throwable ignored) {
                continue;
            }

            Optional<Vector3d> clip = clipCubeVisualModel(entity, start, end);

            if (!clip.isPresent()) continue;
            Vector3d hit = clip.get();
            double dist = start.distanceTo(hit);
            if (best == null || dist < best.distance) {
                best = new EntityRay(entity, hit, dist);
            }
        }
        return best;
    }

    private static Vector3d getVisualCubeEdgeHit(Entity entity, Vector3d start, Vector3d end, Vector3d fallbackHit) {
        
        return clipCubeVisualModel(entity, start, end).orElse(fallbackHit);
    }


    private static Vector3d getVisualCubeExitPoint(Entity entity, Vector3d start, Vector3d end, Vector3d direction, Vector3d fallbackHit) {
        AxisAlignedBB box = entity.getBoundingBox().inflate(0.01D);
        Vector3d dir = direction.lengthSqr() <= 0.000001D ? end.subtract(start).normalize() : direction.normalize();
        Vector3d probeStart = fallbackHit.add(dir.scale(0.02D));
        Vector3d probeEnd = end.add(dir.scale(0.5D));
        Optional<Vector3d> exit = box.clip(probeEnd, probeStart);
        return exit.orElse(fallbackHit.add(dir.scale(Math.max(entity.getBbWidth(), entity.getBbHeight()) + 0.05D)));
    }

    private static Optional<Vector3d> clipCubeVisualModel(Entity entity, Vector3d start, Vector3d end) {
        if (entity instanceof RedirectionCube) {
            return ((RedirectionCube) entity).clipLaserModel(start, end);
        }

        if (isAperturePropsRedirectionCube(entity)) {
            return clipAperturePropsRedirectionCubeModel(entity, start, end);
        }

        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedRedirectionCubeProfile()) {
            return ((CopyCubeBase) entity).clipLaserModel(start, end);
        }

        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedReflectiveGlassCubeProfile()) {
            return ((CopyCubeBase) entity).clipCopiedReflectiveGlassLaserModel(start, end);
        }

        if (entity instanceof ReflectiveGlassCube) {
            return ((ReflectiveGlassCube) entity).clipLaserModel(start, end);
        }

        if (entity instanceof Cube) {
            return clipGenericCubeModel(entity, start, end);
        }

        return entity.getBoundingBox().inflate(0.01D).clip(start, end);
    }

    private static Optional<Vector3d> clipGenericCubeModel(Entity entity, Vector3d worldStart, Vector3d worldEnd) {
        AxisAlignedBB box = entity.getBoundingBox();
        Vector3d localCenterOffset = new Vector3d(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        Vector3d center = entity.position().add(GravityModCompat.localToWorld(entity, localCenterOffset));

        Vector3d gravityLocalStart = GravityModCompat.worldToLocal(entity, worldStart.subtract(center));
        Vector3d gravityLocalEnd = GravityModCompat.worldToLocal(entity, worldEnd.subtract(center));
        Vector3d localStart = rotateY(gravityLocalStart, -Math.toRadians(entity.yRot));
        Vector3d localEnd = rotateY(gravityLocalEnd, -Math.toRadians(entity.yRot));

        AxisAlignedBB gravityLocalBox = box == null
                ? null
                : GravityAwareCubeMotion.toLocalBounds(entity, box, center);
        double localSizeX = gravityLocalBox == null ? 0.0D : gravityLocalBox.maxX - gravityLocalBox.minX;
        double localSizeY = gravityLocalBox == null ? 0.0D : gravityLocalBox.maxY - gravityLocalBox.minY;
        double localSizeZ = gravityLocalBox == null ? 0.0D : gravityLocalBox.maxZ - gravityLocalBox.minZ;

        double halfX = getScaledCubeLaserHalfExtent(localSizeX, entity.getBbWidth());
        double halfY = getScaledCubeLaserHalfExtent(localSizeY, entity.getBbHeight());
        double halfZ = getScaledCubeLaserHalfExtent(localSizeZ, entity.getBbWidth());

        Optional<Vector3d> localHit = clipLocalBox(localStart, localEnd, halfX, halfY, halfZ);
        return localHit.map(local -> {
            Vector3d gravityLocal = rotateY(local, Math.toRadians(entity.yRot));
            return GravityModCompat.localToWorld(entity, gravityLocal).add(center);
        });
    }

    private static double getScaledCubeLaserHalfExtent(double actualBoxSize, double fallbackSize) {
        double size = actualBoxSize;
        if (!Double.isFinite(size) || size <= 0.001D) {
            size = fallbackSize;
        }
        if (!Double.isFinite(size) || size <= 0.001D) {
            size = 0.8D;
        }
        return Math.max(0.01D, Math.min(8.0D, size * 0.5D));
    }

    private static void fizzleIceCubeOnLaserTouch(Entity entity) {
        
        if (entity instanceof IceCube
                && !IcePickConfig.isFunctionalityDisabled(entity)
                && !((Cube) entity).isFizzling()) {
            ((Cube) entity).onTouchingFizzler();
        }
    }

    private static boolean isReflectiveGlassCubeLaserEntity(Entity entity) {
        if (entity instanceof Cube && (((Cube) entity).isFizzling()
                || IcePickConfig.isFunctionalityDisabled(entity))) {
            return false;
        }
        return entity instanceof ReflectiveGlassCube
                || (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedReflectiveGlassCubeProfile());
    }

    private static Vector3d getReflectiveGlassCubeDirection(Entity entity, Vector3d incomingDirection, Vector3d hitPoint) {
        if (entity instanceof ReflectiveGlassCube) {
            return ((ReflectiveGlassCube) entity).reflectLaserDirection(incomingDirection, hitPoint);
        }
        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedReflectiveGlassCubeProfile()) {
            return ((CopyCubeBase) entity).reflectCopiedReflectiveGlassDirection(incomingDirection, hitPoint);
        }
        return incomingDirection.reverse().normalize();
    }

    private static Vector3d getReflectiveGlassCubeOutput(Entity entity, Vector3d reflectedDirection, Vector3d hitPoint) {
        if (entity instanceof ReflectiveGlassCube) {
            return ((ReflectiveGlassCube) entity).getLaserSurfaceStart(reflectedDirection, hitPoint);
        }
        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedReflectiveGlassCubeProfile()) {
            return ((CopyCubeBase) entity).getCopiedReflectiveGlassSurfaceStart(reflectedDirection, hitPoint);
        }
        return hitPoint;
    }

    private static boolean isRedirectionLaserEntity(Entity entity) {
        if (entity instanceof Cube && (((Cube) entity).isFizzling()
                || IcePickConfig.isFunctionalityDisabled(entity))) {
            return false;
        }
        return entity instanceof RedirectionCube
                || isAperturePropsRedirectionCube(entity)
                || (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedRedirectionCubeProfile());
    }

    private static Vector3d getRedirectionLaserDirection(Entity entity) {
        if (entity instanceof RedirectionCube) {
            return ((RedirectionCube) entity).getLaserDirectionVector();
        }
        if (isAperturePropsRedirectionCube(entity)) {
            return getAperturePropsRedirectionLaserDirectionVector(entity);
        }
        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedRedirectionCubeProfile()) {
            return ((CopyCubeBase) entity).getLaserDirectionVector();
        }
        return Vector3d.ZERO;
    }

    private static Vector3d getRedirectionLaserOutput(Entity entity, Vector3d direction) {
        if (entity instanceof RedirectionCube) {
            return ((RedirectionCube) entity).getLaserOutputPosition(direction);
        }
        if (isAperturePropsRedirectionCube(entity)) {
            return getAperturePropsRedirectionLaserOutputPosition(entity, direction);
        }
        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedRedirectionCubeProfile()) {
            return ((CopyCubeBase) entity).getLaserOutputPosition(direction);
        }
        return entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    private static void markRedirectionLaserEntityActive(Entity entity) {
        if (entity instanceof RedirectionCube) {
            ((RedirectionCube) entity).markActive();
        } else if (isAperturePropsRedirectionCube(entity)) {
            tryMarkAperturePropsRedirectionCubeActive(entity);
        } else if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedRedirectionCubeProfile()) {
            ((CopyCubeBase) entity).markRedirectionCopyActive();
        }
    }

    private static boolean isAperturePropsRedirectionCube(Entity entity) {
        if (entity == null || entity.getType() == null) {
            return false;
        }
        ResourceLocation id = entity.getType().getRegistryName();
        return APERTUREPROPS_REDIRECTION_CUBE.equals(id);
    }

    private static Vector3d getAperturePropsRedirectionLaserDirectionVector(Entity entity) {
        double yaw = Math.toRadians(getAperturePropsRedirectionVisualYawDegrees(entity));
        double x = -Math.sin(yaw);
        double z = Math.cos(yaw);
        Vector3d result = new Vector3d(x, 0.0D, z);
        if (result.lengthSqr() < 0.000001D) {
            return Vector3d.atLowerCornerOf(Direction.fromYRot(getAperturePropsRedirectionVisualYawDegrees(entity)).getNormal()).normalize();
        }
        return result.normalize();
    }

    private static Vector3d getAperturePropsRedirectionLaserOutputPosition(Entity entity, Vector3d direction) {
        Vector3d dir = direction.lengthSqr() <= 0.000001D
                ? getAperturePropsRedirectionLaserDirectionVector(entity)
                : direction.normalize();
        return getAperturePropsRedirectionLaserModelSurfacePoint(entity, dir);
    }

    private static Optional<Vector3d> clipAperturePropsRedirectionCubeModel(Entity entity, Vector3d worldStart, Vector3d worldEnd) {
        Vector3d center = getAperturePropsRedirectionLaserVisualCenterPosition(entity);
        Vector3d localStart = rotateY(worldStart.subtract(center), -getAperturePropsRedirectionModelYawRadians(entity));
        Vector3d localEnd = rotateY(worldEnd.subtract(center), -getAperturePropsRedirectionModelYawRadians(entity));

        Optional<Vector3d> localHit = clipLocalBox(localStart, localEnd, 0.405D, 0.405D, 0.405D);
        return localHit.map(local -> {
            Vector3d localDirection = localEnd.subtract(localStart);
            if (localDirection.lengthSqr() > 0.000001D) {
                local = local.add(localDirection.normalize().scale(0.065D));
            }
            return rotateY(local, getAperturePropsRedirectionModelYawRadians(entity)).add(center);
        });
    }

    private static Vector3d getAperturePropsRedirectionLaserModelSurfacePoint(Entity entity, Vector3d worldDirection) {
        Vector3d dir = worldDirection.lengthSqr() <= 0.000001D
                ? getAperturePropsRedirectionLaserDirectionVector(entity)
                : worldDirection.normalize();
        Vector3d localDir = rotateY(dir, -getAperturePropsRedirectionModelYawRadians(entity));

        double t = Double.POSITIVE_INFINITY;
        if (Math.abs(localDir.x) > 0.000001D) {
            t = Math.min(t, 0.405D / Math.abs(localDir.x));
        }
        if (Math.abs(localDir.y) > 0.000001D) {
            t = Math.min(t, 0.405D / Math.abs(localDir.y));
        }
        if (Math.abs(localDir.z) > 0.000001D) {
            t = Math.min(t, 0.405D / Math.abs(localDir.z));
        }

        Vector3d center = getAperturePropsRedirectionLaserVisualCenterPosition(entity);
        if (!Double.isFinite(t)) {
            return center;
        }

        Vector3d localSurface = localDir.scale(Math.max(0.0D, t - 0.065D));
        return center.add(rotateY(localSurface, getAperturePropsRedirectionModelYawRadians(entity)));
    }

    private static Vector3d getAperturePropsRedirectionLaserVisualCenterPosition(Entity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    private static double getAperturePropsRedirectionModelYawRadians(Entity entity) {
        return Math.toRadians(getAperturePropsRedirectionVisualYawDegrees(entity) - 90.0D);
    }

    private static float getAperturePropsRedirectionVisualYawDegrees(Entity entity) {
        if (entity instanceof LivingEntity && Float.isFinite(((LivingEntity) entity).yBodyRot)) {
            return ((LivingEntity) entity).yBodyRot;
        }
        return entity.yRot;
    }

    private static void tryMarkAperturePropsRedirectionCubeActive(Entity entity) {
        try {
            entity.getClass().getMethod("markActive").invoke(entity);
            return;
        } catch (Throwable ignored) {
        }

        try {
            entity.getClass().getMethod("setLaserTouchTimer", int.class).invoke(entity, 3);
        } catch (Throwable ignored) {
        }
    }

    private static boolean isSchrodingerLaserEntity(Entity entity) {
        if (IcePickConfig.isFunctionalityDisabled(entity)) {
            return false;
        }
        if (entity instanceof Cube && ((Cube) entity).isFizzling()) {
            return false;
        }
        if (entity instanceof SchrodingersCube) {
            return true;
        }
        return entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedSchrodingersCubeProfile();
    }

    private static boolean isSchrodingerEntityFizzling(Entity entity) {
        return entity instanceof Cube && ((Cube) entity).isFizzling();
    }

    private static boolean hasSchrodingerChannel(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            return ((SchrodingersCube) entity).hasSchrodingerChannel();
        }
        if (entity instanceof CopyCubeBase) {
            CopyCubeBase copy = (CopyCubeBase) entity;
            return copy.isCopiedSchrodingersCubeProfile() && copy.hasCopiedSchrodingerChannel();
        }
        return false;
    }

    private static String getSchrodingerChannel(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            return ((SchrodingersCube) entity).getSchrodingerChannel();
        }
        if (entity instanceof CopyCubeBase) {
            return ((CopyCubeBase) entity).getCopiedSchrodingerChannel();
        }
        return "";
    }

    private static int getSchrodingerLinkOrder(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            return ((SchrodingersCube) entity).getSchrodingerLinkOrder();
        }
        if (entity instanceof CopyCubeBase) {
            return ((CopyCubeBase) entity).getCopiedSchrodingerLinkOrder();
        }
        return 0;
    }

    private static boolean isSameSchrodingerChannel(Entity a, Entity b) {
        return a != null
                && b != null
                && hasSchrodingerChannel(a)
                && getSchrodingerChannel(a).equals(getSchrodingerChannel(b));
    }

    private static boolean hasWirelessOutputs(Entity entity) {
        return !getWirelessOutputSchrodingerEntities(entity.level, entity).isEmpty();
    }

    private static List<Entity> getWirelessOutputSchrodingerEntities(World world, Entity input) {
        List<Entity> linked = getLoadedLinkedSchrodingerEntitiesIncludingSelf(world, input);
        if (linked.size() <= 1) {
            return new ArrayList<>();
        }

        int ownIndex = -1;
        for (int i = 0; i < linked.size(); i++) {
            if (linked.get(i).getUUID().equals(input.getUUID())) {
                ownIndex = i;
                break;
            }
        }

        if (ownIndex < 0) {
            return new ArrayList<>();
        }

        Entity output = linked.get((ownIndex + 1) % linked.size());
        if (output == input) {
            return new ArrayList<>();
        }

        List<Entity> outputs = new ArrayList<>();
        outputs.add(output);
        return outputs;
    }

    private static List<Entity> getLoadedLinkedSchrodingerEntitiesIncludingSelf(World world, Entity input) {
        List<Entity> result = new ArrayList<>();
        if (world == null || input == null || !hasSchrodingerChannel(input)) {
            if (input != null) {
                result.add(input);
            }
            return result;
        }

        String channel = getSchrodingerChannel(input);
        AxisAlignedBB search = input.getBoundingBox().inflate(512.0D);
        List<Entity> nearby = world.getEntities(input, search, entity ->
                entity != null
                        && entity.isAlive()
                        && isSchrodingerLaserEntity(entity)
                        && channel.equals(getSchrodingerChannel(entity)));

        result.add(input);
        result.addAll(nearby);

        result.sort((left, right) -> {
            int orderCompare = Integer.compare(getSchrodingerLinkOrder(left), getSchrodingerLinkOrder(right));
            if (orderCompare != 0) {
                return orderCompare;
            }
            return left.getUUID().toString().compareTo(right.getUUID().toString());
        });

        int max = GlacierConfig.schrodingerMaxLinkedCubes();
        if (result.size() > max) {
            return new ArrayList<>(result.subList(0, max));
        }

        return result;
    }

    private static void markSchrodingerLaserEntityActive(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            ((SchrodingersCube) entity).markActive();
        } else if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedSchrodingersCubeProfile()) {
            ((CopyCubeBase) entity).markRedirectionCopyActive();
        }
    }

    private static boolean isLaserPassThroughEntity(Entity entity) {
        if (IcePickConfig.isFunctionalityDisabled(entity)) {
            return false;
        }
        return (entity instanceof AbstractLaserPassThroughCube && !(entity instanceof StainedGlassCube))
                || (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedLaserPassThroughProfile());
    }

    private static Vector3d rotateY(Vector3d vector, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double x = vector.x * cos - vector.z * sin;
        double z = vector.x * sin + vector.z * cos;
        return new Vector3d(x, vector.y, z);
    }

    private static Optional<Vector3d> clipLocalBox(Vector3d start, Vector3d end,
                                                   double halfX, double halfY, double halfZ) {
        Vector3d delta = end.subtract(start);
        double[] range = new double[] {0.0D, 1.0D};

        if (!clipSlab(start.x, delta.x, -halfX, halfX, range)) return Optional.empty();
        if (!clipSlab(start.y, delta.y, -halfY, halfY, range)) return Optional.empty();
        if (!clipSlab(start.z, delta.z, -halfZ, halfZ, range)) return Optional.empty();

        return Optional.of(start.add(delta.scale(range[0])));
    }

    private static boolean clipSlab(double start, double delta, double min, double max, double[] range) {
        if (Math.abs(delta) < 0.000001D) {
            return start >= min && start <= max;
        }

        double near = (min - start) / delta;
        double far = (max - start) / delta;
        if (near > far) {
            double swap = near;
            near = far;
            far = swap;
        }

        range[0] = Math.max(range[0], near);
        range[1] = Math.min(range[1], far);
        return range[0] <= range[1];
    }

    private static void emitCoincidentClipbrushWallSparks(World world, BlockRayTraceResult blockHit,
                                                           Vector3d blockHitPos, double blockDist,
                                                           double clipbrushDist, Vector3d incomingDirection) {
        if (blockHit == null || blockHit.getType() != RayTraceResult.Type.BLOCK) return;
        if (Math.abs(blockDist - clipbrushDist) > 0.001D) return;
        emitWallSparks(world, blockHitPos, blockHit.getDirection(), incomingDirection);
    }

    private static void emitWallSparks(World world, Vector3d hitPos, Direction hitSide, Vector3d incomingDirection) {
        if (!world.isClientSide) return;
        if (!net.glacier.GlacierConfig.laserSparkParticlesEnabled()) return;
        Random random = world.random;
        if (random.nextFloat() > 0.72F) return;

        Vector3d normal = Vector3d.atLowerCornerOf(hitSide.getNormal()).normalize();

        Vector3d tangentA = normal.cross(new Vector3d(0.0D, 1.0D, 0.0D));
        if (tangentA.lengthSqr() < 0.0001D) {
            tangentA = normal.cross(new Vector3d(1.0D, 0.0D, 0.0D));
        }
        tangentA = tangentA.normalize();
        Vector3d tangentB = normal.cross(tangentA).normalize();

        Vector3d spawn = hitPos.add(normal.scale(WALL_SPARK_OFFSET));
        int count = 4 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            Vector3d sprayDirection = tangentA.scale(Math.cos(angle) * 0.48D)
                    .add(tangentB.scale(Math.sin(angle)));

            double sideSpeed = 0.070D + random.nextDouble() * 0.060D;
            double outward = 0.045D + random.nextDouble() * 0.055D;

            Vector3d velocity = normal.scale(outward)
                    .add(sprayDirection.scale(sideSpeed));
            world.addParticle(ParticleInit.LASER_SPARK.get(), spawn.x, spawn.y, spawn.z, velocity.x, velocity.y, velocity.z);
        }
    }

    private static void applyServerLaserSegmentEffects(World world, Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        processLaserPassThroughCubesOnSegment(world, start, end);
        damageLivingOnSegment(world, start, end, alreadyHit);
        processItemsOnSegment(world, start, end, alreadyHit);
    }

    private static void processLaserPassThroughCubesOnSegment(World world, Vector3d start, Vector3d end) {
        if (world == null || world.isClientSide) {
            return;
        }

        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z))
                .inflate(0.08D);

        for (AbstractLaserPassThroughCube cube : world.getEntitiesOfClass(AbstractLaserPassThroughCube.class, search, Entity::isAlive)) {
            if (cube.isFizzling() || IcePickConfig.ignoresLasers(cube)) {
                continue;
            }
            if (clipCubeVisualModel(cube, start, end).isPresent() || segmentIntersectsEntityBox(cube, start, end)) {
                cube.markLaserPassingThrough();
            }
        }

        for (CopyCubeBase cube : world.getEntitiesOfClass(CopyCubeBase.class, search, Entity::isAlive)) {
            if (cube.isFizzling() || IcePickConfig.ignoresLasers(cube)
                    || !cube.isCopiedLaserPassThroughProfile()) {
                continue;
            }
            
            if (clipCubeVisualModel(cube, start, end).isPresent() || segmentIntersectsEntityBox(cube, start, end)) {
            }
        }
    }

    private static void processItemsOnSegment(World world, Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        if (world == null || world.isClientSide) {
            return;
        }

        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z))
                .inflate(ITEM_LASER_SEARCH_INFLATE);

        for (ItemEntity itemEntity : world.getEntitiesOfClass(ItemEntity.class, search, Entity::isAlive)) {
            if (alreadyHit.contains(itemEntity)) {
                continue;
            }

            if (!segmentIntersectsItemLaserBox(itemEntity, start, end)) {
                continue;
            }

            alreadyHit.add(itemEntity);

            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty() && stack.getItem() == Items.WET_SPONGE) {
                ItemStack dried = new ItemStack(Items.SPONGE, stack.getCount());
                if (stack.hasTag()) {
                    dried.setTag(stack.getTag().copy());
                }
                itemEntity.setItem(dried);
                itemEntity.clearFire();
                continue;
            }

            if (world.getGameRules().getBoolean(GameRuleInit.DO_LASER_ITEM_BURNING)) {
                igniteItemLikeLava(world, itemEntity);
            }
        }
    }

    private static boolean segmentIntersectsItemLaserBox(ItemEntity itemEntity, Vector3d start, Vector3d end) {
        AxisAlignedBB box = itemEntity.getBoundingBox().inflate(ITEM_LASER_CONTACT_INFLATE);
        return box.contains(start) || box.contains(end) || box.clip(start, end).isPresent();
    }

    private static void igniteItemLikeLava(World world, ItemEntity itemEntity) {
        boolean wasOnFire = itemEntity.isOnFire();
        itemEntity.setSecondsOnFire(5);

        if (!wasOnFire) {
            world.playSound((PlayerEntity) null,
                    itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(),
                    SoundEvents.GENERIC_BURN,
                    SoundCategory.NEUTRAL,
                    0.65F,
                    0.9F + world.random.nextFloat() * 0.25F);
        }

        itemEntity.hurt(DamageSource.IN_FIRE, 1.0F);
    }


    private static void damageLivingOnSegment(World world, Vector3d start, Vector3d end, Set<Entity> alreadyHit) {
        if (world.isClientSide) return;

        boolean doEntityDamage = world.getGameRules().getBoolean(GameRuleInit.DO_LASER_DAMAGE);

        AxisAlignedBB search = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z)).inflate(BEAM_DAMAGE_SEARCH_INFLATE);

        for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class, search, LivingEntity::isAlive)) {
            if (entity instanceof PlayerEntity && ((PlayerEntity) entity).isCreative()) continue;
            if (entity instanceof PlayerEntity && isStandingOnLaserDevice(world, entity)) continue;
            if (entity instanceof Cube || alreadyHit.contains(entity)) continue;

            if (segmentIntersectsEntityDamageBox(entity, start, end)) {
                alreadyHit.add(entity);

                
                if (entity instanceof TurretEntity) {
                    GlacierTurretInteractions.onLaserContact((TurretEntity) entity);
                    continue;
                }

                if (!doEntityDamage) continue;
                entity.hurt(GlacierDamageSources.LASER, 4.0F);
                entity.setSecondsOnFire(1);
            }
        }
    }

    private static boolean segmentIntersectsEntityDamageBox(LivingEntity entity, Vector3d start, Vector3d end) {
        AxisAlignedBB box = entity.getBoundingBox();

        if (!(entity instanceof TurretEntity)) {
            double xDeflate = Math.min(BEAM_DAMAGE_HITBOX_DEFLATE_XZ, Math.max(0.0D, (box.maxX - box.minX) * 0.30D));
            double zDeflate = Math.min(BEAM_DAMAGE_HITBOX_DEFLATE_XZ, Math.max(0.0D, (box.maxZ - box.minZ) * 0.30D));
            double yDeflate = Math.min(BEAM_DAMAGE_HITBOX_DEFLATE_Y, Math.max(0.0D, (box.maxY - box.minY) * 0.08D));
            AxisAlignedBB tightened = box.inflate(-xDeflate, -yDeflate, -zDeflate);
            if (tightened.maxX > tightened.minX && tightened.maxY > tightened.minY && tightened.maxZ > tightened.minZ) {
                box = tightened;
            }
        }

        return box.contains(start) || box.contains(end) || box.clip(start, end).isPresent();
    }

    private static boolean segmentIntersectsEntityBox(Entity entity, Vector3d start, Vector3d end) {
        AxisAlignedBB box = entity.getBoundingBox();
        return box.contains(start) || box.contains(end) || box.clip(start, end).isPresent();
    }

    private static boolean isStandingOnLaserDevice(World world, LivingEntity entity) {
        AxisAlignedBB feet = entity.getBoundingBox()
                .move(0.0D, -0.10D, 0.0D)
                .inflate(0.03D, 0.02D, 0.03D);

        List<Entity> cubes = world.getEntities((Entity) null, feet.inflate(0.20D),
                e -> isRedirectionLaserEntity(e) && e.getBoundingBox().intersects(feet));
        if (!cubes.isEmpty()) {
            return true;
        }

        int minX = (int)Math.floor(feet.minX);
        int maxX = (int)Math.floor(feet.maxX);
        int minY = (int)Math.floor(feet.minY);
        int maxY = (int)Math.floor(feet.maxY);
        int minZ = (int)Math.floor(feet.minZ);
        int maxZ = (int)Math.floor(feet.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockState state = world.getBlockState(new BlockPos(x, y, z));
                    if (state.getBlock() instanceof LaserRelayBlock || state.getBlock() instanceof LaserCatcherBlock) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static void igniteTnt(World world, BlockPos pos) {
        if (world == null || world.isClientSide || world.getBlockState(pos).getBlock() != Blocks.TNT) {
            return;
        }

        world.removeBlock(pos, false);
        TNTEntity tnt = new TNTEntity(world,
                pos.getX() + 0.5D,
                pos.getY(),
                pos.getZ() + 0.5D,
                null);
        world.addFreshEntity(tnt);
        world.playSound((PlayerEntity) null, pos, SoundEvents.TNT_PRIMED, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    private void applyTargetChanges(World world, Set<Target> newTargets) {
        for (Target target : new HashSet<>(this.targets)) {
            if (!newTargets.contains(target)) {
                removeTarget(world, target);
            }
        }
        for (Target target : newTargets) {
            if (!this.targets.contains(target)) {
                addTarget(world, target);
            } else {
                touchTarget(world, target);
            }
        }
        this.targets.clear();
        this.targets.addAll(newTargets);
    }

    private static void addTarget(World world, Target target) {
        TileEntity tile = world.getBlockEntity(target.pos);
        if (tile instanceof LaserCatcherTileEntity) {
            ((LaserCatcherTileEntity) tile).addLaser();
        } else if (tile instanceof LaserRelayTileEntity) {
            ((LaserRelayTileEntity) tile).addLaser();
        }
    }

    private static void removeTarget(World world, Target target) {
        TileEntity tile = world.getBlockEntity(target.pos);
        if (tile instanceof LaserCatcherTileEntity) {
            ((LaserCatcherTileEntity) tile).removeLaser();
        } else if (tile instanceof LaserRelayTileEntity) {
            ((LaserRelayTileEntity) tile).removeLaser();
        }
    }

    private static void touchTarget(World world, Target target) {
        TileEntity tile = world.getBlockEntity(target.pos);
        if (tile instanceof LaserCatcherTileEntity) {
            ((LaserCatcherTileEntity) tile).touchLaser();
        } else if (tile instanceof LaserRelayTileEntity) {
            ((LaserRelayTileEntity) tile).touchLaser();
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ListNBT list = new ListNBT();
        for (Target target : this.targets) {
            CompoundNBT entry = new CompoundNBT();
            entry.putInt("x", target.pos.getX());
            entry.putInt("y", target.pos.getY());
            entry.putInt("z", target.pos.getZ());
            if (target.side != null) entry.putString("side", target.side.getSerializedName());
            list.add(entry);
        }
        tag.put("LaserTargets", list);
        tag.putBoolean("ManualEnabled", this.manualEnabled);
        tag.putBoolean("DirectAntlinePowerOff", this.directAntlinePowerOff);
        tag.putBoolean("IndicatorPowerOff", this.indicatorPowerOff);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.targets.clear();
        if (tag.contains("ManualEnabled")) {
            this.manualEnabled = tag.getBoolean("ManualEnabled");
        }
        this.directAntlinePowerOff = tag.getBoolean("DirectAntlinePowerOff");
        this.indicatorPowerOff = tag.getBoolean("IndicatorPowerOff");
        this.sendificatorVisualTicks = tag.contains("SendificatorVisualTicks")
                ? Math.max(0, tag.getInt("SendificatorVisualTicks"))
                : 0;
        this.refreshPowerControls = true;
        ListNBT list = tag.getList("LaserTargets", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            Direction side = Direction.byName(entry.getString("side"));
            this.targets.add(new Target(new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z")), side));
        }
    }

    private static String traceLoopKey(Vector3d start, Vector3d direction, int colorRgb, boolean hyperfluidBeam) {
        int x = (int) Math.floor(start.x * TRACE_LOOP_KEY_GRID);
        int y = (int) Math.floor(start.y * TRACE_LOOP_KEY_GRID);
        int z = (int) Math.floor(start.z * TRACE_LOOP_KEY_GRID);
        int dx = (int) Math.round(direction.x * 1000.0D);
        int dy = (int) Math.round(direction.y * 1000.0D);
        int dz = (int) Math.round(direction.z * 1000.0D);
        return x + ":" + y + ":" + z + ":" + dx + ":" + dy + ":" + dz + ":" + (colorRgb & 0xFFFFFF) + ":" + hyperfluidBeam;
    }

    private static Vector3d normalizeOrFallback(Vector3d vector, Direction fallback) {
        if (vector == null || vector.lengthSqr() <= 0.000001D) {
            return Vector3d.atLowerCornerOf(fallback.getNormal()).normalize();
        }
        return vector.normalize();
    }

    
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.worldPosition).inflate(LASER_CLIENT_RENDER_VIEW_DISTANCE);
    }



    public double getViewDistance() {
        return LASER_CLIENT_RENDER_VIEW_DISTANCE;
    }

    public double getMaxRenderDistanceSquared() {
        return LASER_CLIENT_RENDER_VIEW_DISTANCE * LASER_CLIENT_RENDER_VIEW_DISTANCE;
    }

    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 0, this.getUpdateTag());
    }

    public CompoundNBT getUpdateTag() {
        CompoundNBT tag = this.save(new CompoundNBT());
        tag.putInt("SendificatorVisualTicks", this.sendificatorVisualTicks);
        return tag;
    }

    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        this.load(this.getBlockState(), pkt.getTag());
        this.refreshNow();
    }


    private static final class AperturePropsSlantData {
        final Vector3d normal;
        final Vector3d up;

        AperturePropsSlantData(Vector3d normal, Vector3d up) {
            this.normal = normal;
            this.up = up;
        }
    }

    
    private static final class AperturePropsSlantBridge {
        private static final Class<?> PORTAL_INTERFACE;
        private static final Method IS_SLANTED;
        private static final Method GET_NORMAL;
        private static final Method GET_UP;
        private static final Method IN_OPENING;

        static {
            Class<?> portalInterface = null;
            Method isSlanted = null;
            Method getNormal = null;
            Method getUp = null;
            Method inOpening = null;

            try {
                portalInterface = Class.forName("org.lex.apertureprops.slant.ISlantedPortal");
                isSlanted = portalInterface.getMethod("apertureprops$isSlanted");
                getNormal = portalInterface.getMethod("apertureprops$getSlantNormal");
                getUp = portalInterface.getMethod("apertureprops$getSlantUp");
            } catch (Throwable ignored) {
                portalInterface = null;
                isSlanted = null;
                getNormal = null;
                getUp = null;
            }

            try {
                Class<?> slopePortals = Class.forName("org.lex.apertureprops.slant.SlopePortals");
                inOpening = slopePortals.getMethod("inOpening", PortalEntity.class, BlockPos.class);
            } catch (Throwable ignored) {
                inOpening = null;
            }

            PORTAL_INTERFACE = portalInterface;
            IS_SLANTED = isSlanted;
            GET_NORMAL = getNormal;
            GET_UP = getUp;
            IN_OPENING = inOpening;
        }

        static Optional<AperturePropsSlantData> read(PortalEntity portal) {
            if (portal == null || PORTAL_INTERFACE == null || IS_SLANTED == null
                    || GET_NORMAL == null || GET_UP == null || !PORTAL_INTERFACE.isInstance(portal)) {
                return Optional.empty();
            }

            try {
                Object slanted = IS_SLANTED.invoke(portal);
                if (!(slanted instanceof Boolean) || !((Boolean) slanted)) {
                    return Optional.empty();
                }

                Object normalObject = GET_NORMAL.invoke(portal);
                Object upObject = GET_UP.invoke(portal);
                if (!(normalObject instanceof Vec3) || !(upObject instanceof Vec3)) {
                    return Optional.empty();
                }

                Vector3d normal = ((Vec3) normalObject).to3d();
                Vector3d up = ((Vec3) upObject).to3d();
                if (normal.lengthSqr() <= 0.000001D || up.lengthSqr() <= 0.000001D) {
                    return Optional.empty();
                }

                return Optional.of(new AperturePropsSlantData(normal.normalize(), up.normalize()));
            } catch (Throwable ignored) {
                return Optional.empty();
            }
        }

        static boolean isOpeningBlock(PortalEntity portal, BlockPos pos) {
            if (IN_OPENING == null || pos == null || !read(portal).isPresent()) {
                return false;
            }

            try {
                Object result = IN_OPENING.invoke(null, portal, pos);
                return result instanceof Boolean && (Boolean) result;
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    private static final class HyperfluidRayCache {
        private final AxisAlignedBB searchBox;
        private final List<Entity> cubeCandidates;
        private final List<PortalEntity> portalCandidates;

        private HyperfluidRayCache(AxisAlignedBB searchBox, List<Entity> cubeCandidates, List<PortalEntity> portalCandidates) {
            this.searchBox = searchBox;
            this.cubeCandidates = cubeCandidates;
            this.portalCandidates = portalCandidates;
        }
    }


    private static final class PortalPlane {
        private final Vector3d center;
        private final Vector3d normal;
        private final Vector3d right;
        private final Vector3d up;

        private PortalPlane(Vector3d center, Vector3d normal, Vector3d right, Vector3d up) {
            this.center = center;
            this.normal = normal;
            this.right = right;
            this.up = up;
        }
    }

    private static final class ImmediateBlockHit {
        private final BlockPos pos;
        private final BlockState state;
        private final Block block;
        private final Direction side;

        private ImmediateBlockHit(BlockPos pos, BlockState state, Block block, Direction side) {
            this.pos = pos;
            this.state = state;
            this.block = block;
            this.side = side;
        }
    }

    private static class PortalRay {
        final PortalEntity portal;
        final PortalEntity otherPortal;
        final Vector3d hitPos;
        final Vector3d exitPos;
        final Vector3d exitDirection;
        final double distance;
        PortalRay(PortalEntity portal, PortalEntity otherPortal, Vector3d hitPos, Vector3d exitPos, Vector3d exitDirection, double distance) {
            this.portal = portal;
            this.otherPortal = otherPortal;
            this.hitPos = hitPos;
            this.exitPos = exitPos;
            this.exitDirection = exitDirection;
            this.distance = distance;
        }
    }

    private static class ConfiguredBlockHit {
        final BlockPos pos;
        final Vector3d hitPos;
        final Direction side;
        final double distance;

        ConfiguredBlockHit(BlockPos pos, Vector3d hitPos, Direction side, double distance) {
            this.pos = pos.immutable();
            this.hitPos = hitPos;
            this.side = side;
            this.distance = distance;
        }
    }

    private static class EntityRay {
        final Entity entity;
        final Vector3d hitPos;
        final double distance;
        EntityRay(Entity entity, Vector3d hitPos, double distance) {
            this.entity = entity;
            this.hitPos = hitPos;
            this.distance = distance;
        }
    }

    private static class Target {
        final BlockPos pos;
        final Direction side;
        Target(BlockPos pos, Direction side) {
            this.pos = pos.immutable();
            this.side = side;
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Target)) return false;
            Target target = (Target) o;
            return Objects.equals(pos, target.pos) && side == target.side;
        }
        @Override public int hashCode() {
            return Objects.hash(pos, side);
        }
    }
}
