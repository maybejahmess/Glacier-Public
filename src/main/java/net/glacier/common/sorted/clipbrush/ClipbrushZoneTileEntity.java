package net.glacier.common.sorted.clipbrush;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.AperturePropsPowerCompatibility;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.antline.indicator.TestElementActivator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Stores up to six independent Clipbrush boundaries and all Hammer-configurable controller filters. */
public class ClipbrushZoneTileEntity extends TileEntity implements ITickableTileEntity, IndicatorActivated {
    public static final int MAX_BOUNDARIES = 6;
    public static final String BOUNDARY_COUNT_NBT = "ClipbrushBoundaryCount";
    public static final String BOUNDARIES_NBT = "ClipbrushBoundaries";

    /** Relative boundary anchors in quarter-block units. */
    private int boundaryCount = 1;
    private final boolean[] hasFields = new boolean[MAX_BOUNDARIES];
    private final int[] startQx = new int[MAX_BOUNDARIES];
    private final int[] startQy = new int[MAX_BOUNDARIES];
    private final int[] startQz = new int[MAX_BOUNDARIES];
    private final int[] endQx = new int[MAX_BOUNDARIES];
    private final int[] endQy = new int[MAX_BOUNDARIES];
    private final int[] endQz = new int[MAX_BOUNDARIES];
    private final boolean[] solidVolumes = new boolean[MAX_BOUNDARIES];
    @SuppressWarnings("unchecked")
    private final List<ClipbrushPassage>[] passages = (List<ClipbrushPassage>[]) new List<?>[MAX_BOUNDARIES];
    /** Per-numbered-brush options. */
    private final CompoundNBT[] brushProfiles = new CompoundNBT[MAX_BOUNDARIES];
    private final transient AxisAlignedBB[] cachedFields = new AxisAlignedBB[MAX_BOUNDARIES];
    private final transient AxisAlignedBB[] cachedWorldFields = new AxisAlignedBB[MAX_BOUNDARIES];

    private boolean blockPlayers = true;
    private boolean blockCubes;
    private boolean blockMobs;
    private boolean blockItems;
    private boolean blockLasers;
    private boolean blockProjectiles;
    private boolean blockBullets;
    private boolean blockBoats;
    private boolean blockMinecarts;
    private boolean blockArmorStands;
    private boolean blockTnt;
    private boolean blockXpOrbs;
    private boolean blockTurrets;
    private boolean blockItemFrames;
    private boolean blockFallingBlocks;
    private boolean blockMiscEntities;

    private boolean fizzleBlockedCubes;
    private int resetPortalMask;

    private boolean killPlayers;
    private boolean killCubes;
    private boolean killMobs;
    private boolean killTestElements;
    private boolean killItems;
    private boolean killProjectiles;
    private boolean killVehicles;
    private boolean killMiscEntities;
    private boolean blockPrimaryPortalShots;
    private boolean blockSecondaryPortalShots;
    private boolean blockTertiaryPortalShots;
    private boolean blockPrimaryPortalPlacement;
    private boolean blockSecondaryPortalPlacement;
    private boolean blockTertiaryPortalPlacement;
    private int portalGunLockMode = ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NONE;
    private int portalGunLockMask;
    private int portalGunUnlockMask;
    private boolean defaultOff;
    private boolean inverted;
    private boolean darkness;
    private boolean lightingEnabled;
    private int lightLevel = 15;
    private boolean forceEnabled;
    private double forceStrength = 0.08D;
    private int forceDirection = Direction.NORTH.get3DDataValue();
    private double forceMaxVelocity = 10.0D;
    private boolean forcePlayers = true;
    private boolean forceCubes;
    private boolean forceMobs;
    private boolean forceTestElements;
    private boolean forceItems;
    private boolean forceProjectiles;
    private boolean forceVehicles;
    private boolean forceMiscEntities;
    private boolean airDrain;
    private boolean removeAirResistance;
    private boolean gravityDirectionEnabled;
    private int gravityDirection = Direction.DOWN.get3DDataValue();
    private boolean gravityStrengthEnabled;
    private double gravityStrength = 1.0D;
    private boolean smoke;
    private int smokeColor = 0x5C5752;
    private double smokeDensity = 35.0D;
    private double smokeVisibility = 0.0D;
    private boolean smokeFade;
    private double smokeFadeMin = 25.0D;
    private double smokeFadeMax = 100.0D;
    private double smokeFadeSpeedMin = 2.0D;
    private double smokeFadeSpeedMax = 5.0D;
    private boolean smokeTransition;
    private double smokeFadeInTime = 1.0D;
    private double smokeFadeOutTime = 1.0D;
    private boolean activationSignal;
    private boolean zoneEnabled = true;
    /** True only after TileEntity#onLoad has attached this controller to a live world runtime. */
    private boolean glacierRuntimeRegistered;

    public ClipbrushZoneTileEntity(TileEntityType<?> type) {
        super(type);
        for (int i=0;i<MAX_BOUNDARIES;i++) this.passages[i] = new ArrayList<>();
    }
    public ClipbrushZoneTileEntity() { this(TileEntityTypeInit.CLIPBRUSH_ZONE.get()); }

    @Override public void onLoad() {
        super.onLoad();
        this.glacierRuntimeRegistered = true;
        ClipbrushZoneManager.register(this);
    }
    @Override public void setRemoved() {
        this.glacierRuntimeRegistered = false;
        ClipbrushZoneManager.unregister(this);
        super.setRemoved();
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        BlockState state = this.getBlockState();
        boolean configured = this.hasField();
        if (state.getBlock() instanceof ClipbrushZoneBlock && state.hasProperty(ClipbrushZoneBlock.CONFIGURED)
                && state.getValue(ClipbrushZoneBlock.CONFIGURED) != configured) {
            this.level.setBlockAndUpdate(this.worldPosition, state.setValue(ClipbrushZoneBlock.CONFIGURED, configured));
            state = this.level.getBlockState(this.worldPosition);
        }
        IndicatorInfo indicators = this.checkWholeBoundaryIndicators(state);
        boolean signalActive = this.level.hasNeighborSignal(this.worldPosition)
                || (indicators.hasIndicators && indicators.allIndicatorsActivated);
        boolean enabled = computeAnyBoundaryEnabled(signalActive);
        if (signalActive != this.activationSignal || enabled != this.zoneEnabled) {
            this.activationSignal = signalActive;
            this.zoneEnabled = enabled;
            ClipbrushZoneManager.refreshIndexes(this);
            this.setChangedAndSync();
            syncControllerEnabledTexture(enabled);
        }
        if (enabled) {
            ClipbrushZoneManager.applyServerForces(this);
        }
    }

    private IndicatorInfo checkWholeBoundaryIndicators(BlockState state) {
        if (this.level == null) return new IndicatorInfo(0, 0);
        int total = 0;
        int active = 0;
        for (BlockPos indicatorPos : getIndicatorPositions(state, this.level, this.worldPosition)) {
            BlockState indicatorState = this.level.getBlockState(indicatorPos);
            if (!(indicatorState.getBlock() instanceof TestElementActivator)) continue;
            if (TestElementDisableConfiguration.isDisabled(indicatorState)) continue;
            if (!AntlineIndicatorOutputConfiguration.allows(this.level, indicatorPos, AntlineIndicatorOutputConfiguration.Category.CLIPBRUSH_ZONES)) continue;
            if (AntlineIndicatorOutputConfiguration.getClipbrushToggleMask(this.level, indicatorPos) != 0) continue;
            total++;
            if (((TestElementActivator) indicatorState.getBlock()).isActive(indicatorState)) active++;
        }
        return AperturePropsPowerCompatibility.fold(new IndicatorInfo(total, active), this.level,
                getIndicatorPositions(state, this.level, this.worldPosition), state, this.worldPosition);
    }

    private boolean selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle) {
        return selectiveFeatureGate(toggle, 0L);
    }

    private boolean selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle toggle, long optionBit) {
        if (toggle == null || this.level == null) return true;
        BlockState state = getBlockState();
        int total = 0;
        int active = 0;
        for (BlockPos indicatorPos : getIndicatorPositions(state, this.level, this.worldPosition)) {
            BlockState indicatorState = this.level.getBlockState(indicatorPos);
            if (!(indicatorState.getBlock() instanceof TestElementActivator)) continue;
            if (TestElementDisableConfiguration.isDisabled(indicatorState)) continue;
            if (!AntlineIndicatorOutputConfiguration.allows(this.level, indicatorPos, AntlineIndicatorOutputConfiguration.Category.CLIPBRUSH_ZONES)) continue;
            int mask = AntlineIndicatorOutputConfiguration.getClipbrushToggleMask(this.level, indicatorPos);
            if ((mask & toggle.bit) == 0) continue;
            if (optionBit != 0L && !AntlineIndicatorOutputConfiguration.controlsClipbrushSubToggle(this.level, indicatorPos, toggle, optionBit)) continue;
            total++;
            if (((TestElementActivator) indicatorState.getBlock()).isActive(indicatorState)) active++;
        }
        return total == 0 || total == active;
    }

    private boolean computeAnyBoundaryEnabled(boolean signalActive) {
        boolean configured = false;
        for (int boundary = 0; boundary < this.boundaryCount; boundary++) {
            if (!this.hasFields[boundary]) continue;
            configured = true;
            if (isBoundaryEnabledForSignal(boundary, signalActive)) return true;
        }
        // Keep an unconfigured controller visually enabled until its first boundary is placed.
        return !configured;
    }

    private void syncControllerEnabledTexture(boolean enabled) {
        if (this.level == null || this.level.isClientSide) return;
        BlockState current = this.level.getBlockState(this.worldPosition);
        if (current.getBlock() instanceof ClipbrushZoneBlock
                && current.hasProperty(ClipbrushZoneBlock.ENABLED)
                && current.getValue(ClipbrushZoneBlock.ENABLED) != enabled) {
            this.level.setBlockAndUpdate(this.worldPosition, current.setValue(ClipbrushZoneBlock.ENABLED, enabled));
        }
    }

    private boolean isBoundaryEnabledForSignal(int boundary, boolean signalActive) {
        boolean startsOff = isDefaultOff(boundary);
        return startsOff ? signalActive : !signalActive;
    }

    private static int clampBoundaryCount(int count) {
        return Math.max(1, Math.min(MAX_BOUNDARIES, count));
    }

    private static int clampBoundaryIndex(int index) {
        return Math.max(0, Math.min(MAX_BOUNDARIES - 1, index));
    }

    public int getBoundaryCount() { return this.boundaryCount; }

    /** Increasing creates empty slots; decreasing permanently removes the trailing boundaries. */
    public void setBoundaryCount(int count) {
        int next = clampBoundaryCount(count);
        if (next == this.boundaryCount) return;
        if (next < this.boundaryCount) {
            for (int i = next; i < MAX_BOUNDARIES; i++) {
                this.hasFields[i] = false;
                this.solidVolumes[i] = false;
                this.passages[i].clear();
                this.brushProfiles[i] = null;
                this.cachedFields[i] = null;
                this.cachedWorldFields[i] = null;
            }
        }
        this.boundaryCount = next;
        invalidateFieldCache();
        syncConfiguredState(hasField());
        setChangedAndSync();
    }

    public void setField(BlockPos start, BlockPos end) {
        if (start == null || end == null) { clearField(0); return; }
        setQuarterField(0, start.getX() * 4, start.getY() * 4, start.getZ() * 4,
                end.getX() * 4, end.getY() * 4, end.getZ() * 4);
    }

    public void setQuarterField(int sx, int sy, int sz, int ex, int ey, int ez) {
        setQuarterField(0, sx, sy, sz, ex, ey, ez);
    }

    public void setQuarterField(int boundary, int sx, int sy, int sz, int ex, int ey, int ez) {
        boundary = clampBoundaryIndex(boundary);
        if (boundary >= this.boundaryCount) this.boundaryCount = clampBoundaryCount(boundary + 1);
        this.hasFields[boundary] = true;
        this.startQx[boundary] = sx; this.startQy[boundary] = sy; this.startQz[boundary] = sz;
        this.endQx[boundary] = ex; this.endQy[boundary] = ey; this.endQz[boundary] = ez;
        invalidateFieldCache(boundary);
        this.syncConfiguredState(true);
        this.setChangedAndSync();
    }

    public void clearField(int boundary) {
        boundary = clampBoundaryIndex(boundary);
        this.hasFields[boundary] = false;
        invalidateFieldCache(boundary);
        this.syncConfiguredState(hasField());
        this.setChangedAndSync();
    }

    private void invalidateFieldCache() {
        Arrays.fill(this.cachedFields, null);
        Arrays.fill(this.cachedWorldFields, null);
        ClipbrushZoneManager.invalidateGeometry(this);
    }

    private void invalidateFieldCache(int boundary) {
        if (boundary >= 0 && boundary < MAX_BOUNDARIES) {
            this.cachedFields[boundary] = null;
            this.cachedWorldFields[boundary] = null;
        }
        ClipbrushZoneManager.invalidateGeometry(this);
    }

    private void syncConfiguredState(boolean configured) {
        if (this.level == null || this.level.isClientSide) return;
        BlockState state = this.level.getBlockState(this.worldPosition);
        if (state.getBlock() instanceof ClipbrushZoneBlock && state.hasProperty(ClipbrushZoneBlock.CONFIGURED)
                && state.getValue(ClipbrushZoneBlock.CONFIGURED) != configured) {
            this.level.setBlockAndUpdate(this.worldPosition, state.setValue(ClipbrushZoneBlock.CONFIGURED, configured));
        }
    }

    /** Legacy compatibility: true when any configured boundary exists. */
    public boolean hasField() {
        for (int i = 0; i < this.boundaryCount; i++) if (this.hasFields[i]) return true;
        return false;
    }
    public boolean hasField(int boundary) {
        return boundary >= 0 && boundary < this.boundaryCount && this.hasFields[boundary];
    }
    public boolean hasFractionalField() {
        for (int i = 0; i < this.boundaryCount; i++) if (hasFractionalField(i)) return true;
        return false;
    }
    public boolean hasFractionalField(int boundary) {
        return hasField(boundary) && ((startQx[boundary] | startQy[boundary] | startQz[boundary]
                | endQx[boundary] | endQy[boundary] | endQz[boundary]) & 3) != 0;
    }
    public int[] getQuarterField() { return getQuarterField(0); }
    public int[] getQuarterField(int boundary) {
        if (!hasField(boundary)) return null;
        return new int[]{startQx[boundary], startQy[boundary], startQz[boundary],
                endQx[boundary], endQy[boundary], endQz[boundary]};
    }

    /** Legacy compatibility returns boundary #1. */
    public AxisAlignedBB getField() { return getField(0); }
    public AxisAlignedBB getField(int boundary) {
        if (!hasField(boundary)) return null;
        if (this.cachedFields[boundary] != null) return this.cachedFields[boundary];
        double minX = Math.min(startQx[boundary], endQx[boundary]) / 4.0D;
        double minY = Math.min(startQy[boundary], endQy[boundary]) / 4.0D;
        double minZ = Math.min(startQz[boundary], endQz[boundary]) / 4.0D;
        double maxX = Math.max(startQx[boundary], endQx[boundary]) / 4.0D + 1.0D;
        double maxY = Math.max(startQy[boundary], endQy[boundary]) / 4.0D + 1.0D;
        double maxZ = Math.max(startQz[boundary], endQz[boundary]) / 4.0D + 1.0D;
        this.cachedFields[boundary] = new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
        return this.cachedFields[boundary];
    }
    public AxisAlignedBB getWorldField() { return getWorldField(0); }
    public AxisAlignedBB getWorldField(int boundary) {
        if (!hasField(boundary)) return null;
        if (this.cachedWorldFields[boundary] != null) return this.cachedWorldFields[boundary];
        AxisAlignedBB field = getField(boundary);
        this.cachedWorldFields[boundary] = field == null ? null : field.move(this.worldPosition);
        return this.cachedWorldFields[boundary];
    }

    private CompoundNBT legacyProfile() {
        CompoundNBT p = ClipbrushZoneConfiguration.defaultBrushProfile();
        p.putBoolean("BlockPlayers",blockPlayers); p.putBoolean("BlockCubes",blockCubes); p.putBoolean("BlockMobs",blockMobs);
        p.putBoolean("BlockOtherEntities",blocksAnyLegacyOther());
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT,blockItems); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_LASERS_NBT,blockLasers);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT,blockProjectiles); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT,blockBullets);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_BOATS_NBT,blockBoats); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT,blockMinecarts);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT,blockArmorStands); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_TNT_NBT,blockTnt);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_XP_NBT,blockXpOrbs); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT,blockTurrets);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT,blockItemFrames); p.putBoolean(ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT,blockFallingBlocks);
        p.putBoolean(ClipbrushZoneConfiguration.BLOCK_MISC_NBT,blockMiscEntities);
        p.putBoolean(ClipbrushZoneConfiguration.OFF_NBT,defaultOff);
        p.putBoolean(ClipbrushZoneConfiguration.INVERTED_NBT,inverted);
        p.putBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT,darkness);
        p.putBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT,lightingEnabled);
        p.putInt(ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT,ClipbrushZoneConfiguration.clampLightLevel(lightLevel));
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT,forceEnabled);
        p.putDouble(ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT,ClipbrushZoneConfiguration.clampForce(forceStrength));
        p.putInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,ClipbrushZoneConfiguration.sanitizeDirection(forceDirection));
        p.putDouble(ClipbrushZoneConfiguration.FORCE_MAX_VELOCITY_NBT,ClipbrushZoneConfiguration.clampMaxVelocity(forceMaxVelocity));
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT,forcePlayers);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_CUBES_NBT,forceCubes);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_MOBS_NBT,forceMobs);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT,forceTestElements);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT,forceItems);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT,forceProjectiles);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT,forceVehicles);
        p.putBoolean(ClipbrushZoneConfiguration.FORCE_MISC_NBT,forceMiscEntities);
        p.putBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT,airDrain);
        p.putBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT,removeAirResistance);
        p.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT, ClipbrushZoneConfiguration.sanitizePortalGunLockMode(portalGunLockMode));
        p.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT, ClipbrushZoneConfiguration.sanitizeMask(portalGunLockMask));
        p.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT, ClipbrushZoneConfiguration.sanitizeMask(portalGunUnlockMask) & ~ClipbrushZoneConfiguration.sanitizeMask(portalGunLockMask));
        p.putBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT,gravityDirectionEnabled);
        p.putInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,ClipbrushZoneConfiguration.sanitizeGravityDirection(gravityDirection));
        p.putBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT,gravityStrengthEnabled);
        p.putDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,ClipbrushZoneConfiguration.clampGravityStrength(gravityStrength));
        p.putBoolean(ClipbrushZoneConfiguration.SMOKE_NBT,smoke);
        p.putInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT,ClipbrushZoneConfiguration.sanitizeSmokeColor(smokeColor));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT,ClipbrushZoneConfiguration.clampPercent(smokeDensity));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT,ClipbrushZoneConfiguration.clampPercent(smokeVisibility));
        p.putBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT,smokeFade);
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT,ClipbrushZoneConfiguration.clampPercent(smokeFadeMin));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT,ClipbrushZoneConfiguration.clampPercent(smokeFadeMax));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT,ClipbrushZoneConfiguration.clampFadeSpeed(smokeFadeSpeedMin));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT,ClipbrushZoneConfiguration.clampFadeSpeed(smokeFadeSpeedMax));
        p.putBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT,smokeTransition);
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT,ClipbrushZoneConfiguration.clampFadeSpeed(smokeFadeInTime));
        p.putDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT,ClipbrushZoneConfiguration.clampFadeSpeed(smokeFadeOutTime));
        p.putBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT,fizzleBlockedCubes);
        ClipbrushZoneConfiguration.writeResetPortalMask(p,resetPortalMask);
        p.putBoolean(ClipbrushZoneConfiguration.KILL_PLAYERS_NBT,killPlayers); p.putBoolean(ClipbrushZoneConfiguration.KILL_CUBES_NBT,killCubes);
        p.putBoolean(ClipbrushZoneConfiguration.KILL_MOBS_NBT,killMobs); p.putBoolean(ClipbrushZoneConfiguration.KILL_TEST_ELEMENTS_NBT,killTestElements);
        p.putBoolean(ClipbrushZoneConfiguration.KILL_ITEMS_NBT,killItems); p.putBoolean(ClipbrushZoneConfiguration.KILL_PROJECTILES_NBT,killProjectiles);
        p.putBoolean(ClipbrushZoneConfiguration.KILL_VEHICLES_NBT,killVehicles); p.putBoolean(ClipbrushZoneConfiguration.KILL_MISC_NBT,killMiscEntities);
        ClipbrushZoneConfiguration.writePortalMask(p,true,ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalShots,blockSecondaryPortalShots,blockTertiaryPortalShots));
        ClipbrushZoneConfiguration.writePortalMask(p,false,ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalPlacement,blockSecondaryPortalPlacement,blockTertiaryPortalPlacement));
        return p;
    }

    private void applyLegacyProfile(CompoundNBT p) {
        if(p==null)p=ClipbrushZoneConfiguration.defaultBrushProfile();
        blockPlayers=p.contains("BlockPlayers",1)?p.getBoolean("BlockPlayers"):true; blockCubes=p.getBoolean("BlockCubes"); blockMobs=p.getBoolean("BlockMobs");
        boolean oldOther=p.getBoolean("BlockOtherEntities");
        blockItems=p.contains(ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT):oldOther;
        blockLasers=p.contains(ClipbrushZoneConfiguration.BLOCK_LASERS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_LASERS_NBT):oldOther;
        blockProjectiles=p.contains(ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT):oldOther;
        blockBullets=p.contains(ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT):oldOther;
        blockBoats=p.contains(ClipbrushZoneConfiguration.BLOCK_BOATS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_BOATS_NBT):oldOther;
        blockMinecarts=p.contains(ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT):oldOther;
        blockArmorStands=p.contains(ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT):oldOther;
        blockTnt=p.contains(ClipbrushZoneConfiguration.BLOCK_TNT_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_TNT_NBT):oldOther;
        blockXpOrbs=p.contains(ClipbrushZoneConfiguration.BLOCK_XP_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_XP_NBT):oldOther;
        blockTurrets=p.contains(ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT):oldOther;
        blockItemFrames=p.contains(ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT):oldOther;
        blockFallingBlocks=p.contains(ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT):oldOther;
        blockMiscEntities=p.contains(ClipbrushZoneConfiguration.BLOCK_MISC_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.BLOCK_MISC_NBT):oldOther;
        defaultOff=p.getBoolean(ClipbrushZoneConfiguration.OFF_NBT);
        inverted=p.getBoolean(ClipbrushZoneConfiguration.INVERTED_NBT);
        darkness=p.getBoolean(ClipbrushZoneConfiguration.DARKNESS_NBT);
        lightingEnabled=p.getBoolean(ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT);
        lightLevel=ClipbrushZoneConfiguration.clampLightLevel(p.contains(ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT,3)?p.getInt(ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT):15);
        forceEnabled=p.getBoolean(ClipbrushZoneConfiguration.FORCE_ENABLED_NBT);
        forceStrength=ClipbrushZoneConfiguration.clampForce(p.contains(ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT):0.08D);
        forceDirection=ClipbrushZoneConfiguration.sanitizeDirection(p.contains(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,3)?p.getInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT):Direction.NORTH.get3DDataValue());
        forceMaxVelocity=ClipbrushZoneConfiguration.clampMaxVelocity(p.contains(ClipbrushZoneConfiguration.FORCE_MAX_VELOCITY_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.FORCE_MAX_VELOCITY_NBT):10.0D);
        CompoundNBT forceDefaults=ClipbrushZoneConfiguration.defaultBrushProfile();
        forcePlayers=p.contains(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT);
        forceCubes=p.contains(ClipbrushZoneConfiguration.FORCE_CUBES_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_CUBES_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_CUBES_NBT);
        forceMobs=p.contains(ClipbrushZoneConfiguration.FORCE_MOBS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_MOBS_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_MOBS_NBT);
        forceTestElements=p.contains(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT);
        forceItems=p.contains(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_ITEMS_NBT);
        forceProjectiles=p.contains(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT);
        forceVehicles=p.contains(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT);
        forceMiscEntities=p.contains(ClipbrushZoneConfiguration.FORCE_MISC_NBT,1)?p.getBoolean(ClipbrushZoneConfiguration.FORCE_MISC_NBT):forceDefaults.getBoolean(ClipbrushZoneConfiguration.FORCE_MISC_NBT);
        airDrain=p.getBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT);
        removeAirResistance=p.getBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT);
        portalGunLockMode=ClipbrushZoneConfiguration.sanitizePortalGunLockMode(p.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT));
        portalGunLockMask=ClipbrushZoneConfiguration.sanitizeMask(p.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT));
        portalGunUnlockMask=ClipbrushZoneConfiguration.sanitizeMask(p.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT)) & ~portalGunLockMask;
        gravityDirectionEnabled=p.getBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT);
        gravityDirection=ClipbrushZoneConfiguration.sanitizeGravityDirection(p.contains(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,3)?p.getInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT):Direction.DOWN.get3DDataValue());
        gravityStrengthEnabled=p.getBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT);
        gravityStrength=ClipbrushZoneConfiguration.clampGravityStrength(p.contains(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT):1.0D);
        smoke=p.getBoolean(ClipbrushZoneConfiguration.SMOKE_NBT);
        CompoundNBT smokeDefaults=ClipbrushZoneConfiguration.defaultBrushProfile();
        smokeColor=ClipbrushZoneConfiguration.sanitizeSmokeColor(p.contains(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT,3)?p.getInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT):smokeDefaults.getInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT));
        smokeDensity=ClipbrushZoneConfiguration.clampPercent(p.contains(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT));
        smokeVisibility=ClipbrushZoneConfiguration.clampPercent(p.contains(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT));
        smokeFade=p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_NBT,1)&&p.getBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT);
        smokeFadeMin=ClipbrushZoneConfiguration.clampPercent(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT));
        smokeFadeMax=ClipbrushZoneConfiguration.clampPercent(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT));
        smokeFadeSpeedMin=ClipbrushZoneConfiguration.clampFadeSpeed(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT));
        smokeFadeSpeedMax=ClipbrushZoneConfiguration.clampFadeSpeed(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT));
        smokeTransition=p.contains(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT,1)&&p.getBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT);
        smokeFadeInTime=ClipbrushZoneConfiguration.clampFadeSpeed(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT));
        smokeFadeOutTime=ClipbrushZoneConfiguration.clampFadeSpeed(p.contains(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT,6)?p.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT):smokeDefaults.getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT));
        if(inverted) { /* Solid Volume wins on migration; GUI prevents this combination. */ }
        fizzleBlockedCubes=p.getBoolean(ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT); resetPortalMask=ClipbrushZoneConfiguration.readResetPortalMask(p);
        killPlayers=p.getBoolean(ClipbrushZoneConfiguration.KILL_PLAYERS_NBT); killCubes=p.getBoolean(ClipbrushZoneConfiguration.KILL_CUBES_NBT);
        killMobs=p.getBoolean(ClipbrushZoneConfiguration.KILL_MOBS_NBT); killTestElements=p.getBoolean(ClipbrushZoneConfiguration.KILL_TEST_ELEMENTS_NBT);
        killItems=p.getBoolean(ClipbrushZoneConfiguration.KILL_ITEMS_NBT); killProjectiles=p.getBoolean(ClipbrushZoneConfiguration.KILL_PROJECTILES_NBT);
        killVehicles=p.getBoolean(ClipbrushZoneConfiguration.KILL_VEHICLES_NBT); killMiscEntities=p.getBoolean(ClipbrushZoneConfiguration.KILL_MISC_NBT);
        int sm=ClipbrushZoneConfiguration.readPortalMask(p,true),pm=ClipbrushZoneConfiguration.readPortalMask(p,false);
        blockPrimaryPortalShots=(sm&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0;
        blockSecondaryPortalShots=(sm&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0;
        blockTertiaryPortalShots=(sm&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0;
        blockPrimaryPortalPlacement=(pm&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0;
        blockSecondaryPortalPlacement=(pm&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0;
        blockTertiaryPortalPlacement=(pm&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0;
    }

    public CompoundNBT getBoundaryProfile(int boundary){
        if(boundary<0||boundary>=this.boundaryCount)return ClipbrushZoneConfiguration.defaultBrushProfile();
        if(boundary==0)return legacyProfile();
        return this.brushProfiles[boundary]==null?ClipbrushZoneConfiguration.defaultBrushProfile():this.brushProfiles[boundary].copy();
    }
    public void setBoundaryProfile(int boundary,CompoundNBT profile){
        if(boundary<0||boundary>=this.boundaryCount)return;
        CompoundNBT copy=profile==null?ClipbrushZoneConfiguration.defaultBrushProfile():profile.copy();
        this.brushProfiles[boundary]=copy;
        if(boundary==0)applyLegacyProfile(copy);
        this.zoneEnabled = computeAnyBoundaryEnabled(this.activationSignal);
        ClipbrushZoneManager.refreshIndexes(this);
        setChangedAndSync();
        syncControllerEnabledTexture(this.zoneEnabled);
    }
    private boolean profileBoolRaw(int boundary,String key,boolean legacy){
        if(boundary<=0)return legacy;
        CompoundNBT p=this.brushProfiles[boundary];
        CompoundNBT defaults=ClipbrushZoneConfiguration.defaultBrushProfile();
        return p==null||!p.contains(key,1)?defaults.getBoolean(key):p.getBoolean(key);
    }
    private int profileMask(int boundary,String key,int legacy){
        if(boundary<=0)return ClipbrushZoneConfiguration.sanitizeMask(legacy);
        CompoundNBT p=this.brushProfiles[boundary];
        if(p==null)return 0;
        if(key.equals(ClipbrushZoneConfiguration.RESET_PORTAL_MASK_NBT))return ClipbrushZoneConfiguration.readResetPortalMask(p);
        return ClipbrushZoneConfiguration.readPortalMask(p,key.equals(ClipbrushZoneConfiguration.PORTAL_SHOT_MASK_NBT));
    }
    private int profileInt(int boundary,String key,int legacy){
        if(boundary<=0)return legacy;
        CompoundNBT p=this.brushProfiles[boundary];
        return p==null?ClipbrushZoneConfiguration.defaultBrushProfile().getInt(key):p.getInt(key);
    }
    private double profileDouble(int boundary,String key,double legacy){
        if(boundary<=0)return legacy;
        CompoundNBT p=this.brushProfiles[boundary];
        return p==null?ClipbrushZoneConfiguration.defaultBrushProfile().getDouble(key):p.getDouble(key);
    }

    public boolean blocksPlayers(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_PLAYERS)&&profileBoolRaw(b,"BlockPlayers",blockPlayers);} public boolean blocksCubes(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_CUBES)&&profileBoolRaw(b,"BlockCubes",blockCubes);} public boolean blocksMobs(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_MOBS)&&profileBoolRaw(b,"BlockMobs",blockMobs);}
    public boolean blocksItems(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_ITEMS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_ITEMS_NBT,blockItems);} public boolean blocksLasers(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_LASERS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_LASERS_NBT,blockLasers);}
    public boolean blocksProjectiles(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_PROJECTILES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_PROJECTILES_NBT,blockProjectiles);} public boolean blocksBullets(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_BULLETS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_BULLETS_NBT,blockBullets);}
    public boolean blocksBoats(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_BOATS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_BOATS_NBT,blockBoats);} public boolean blocksMinecarts(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_MINECARTS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_MINECARTS_NBT,blockMinecarts);}
    public boolean blocksArmorStands(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_ARMOR_STANDS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_ARMOR_STANDS_NBT,blockArmorStands);} public boolean blocksTnt(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_TNT)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_TNT_NBT,blockTnt);}
    public boolean blocksXpOrbs(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_XP)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_XP_NBT,blockXpOrbs);} public boolean blocksTurrets(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_TURRETS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_TURRETS_NBT,blockTurrets);}
    public boolean blocksItemFrames(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_ITEM_FRAMES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_ITEM_FRAMES_NBT,blockItemFrames);} public boolean blocksFallingBlocks(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_FALLING_BLOCKS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_FALLING_BLOCKS_NBT,blockFallingBlocks);}
    public boolean blocksMiscEntities(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.COLLISION,AntlineIndicatorOutputConfiguration.COLLISION_OTHER)&&profileBoolRaw(b,ClipbrushZoneConfiguration.BLOCK_MISC_NBT,blockMiscEntities);}
    public boolean isInverted(int b){return isBoundaryEnabled(b)&&!isSolidVolume(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.INVERTED_NBT,inverted);}
    public boolean isDarkness(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.DARKNESS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.DARKNESS_NBT,darkness);}
    public boolean isLightingEnabled(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.LIGHTING)&&!isDarkness(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.LIGHTING_ENABLED_NBT,lightingEnabled);}
    public int getLightLevel(int b){return ClipbrushZoneConfiguration.clampLightLevel(profileInt(b,ClipbrushZoneConfiguration.LIGHT_LEVEL_NBT,lightLevel));}
    public boolean isForceEnabled(int b){return isBoundaryEnabled(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_ENABLED_NBT,forceEnabled);}
    public double getForceStrength(int b){return ClipbrushZoneConfiguration.clampForce(profileDouble(b,ClipbrushZoneConfiguration.FORCE_STRENGTH_NBT,forceStrength));}
    public int getForceDirectionMode(int b){return ClipbrushZoneConfiguration.sanitizeDirection(profileInt(b,ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,forceDirection));}
    public boolean isForceAllDirections(int b){return getForceDirectionMode(b)==ClipbrushZoneConfiguration.FORCE_DIRECTION_ALL;}
    public Direction getForceDirection(int b){int mode=getForceDirectionMode(b);return mode==ClipbrushZoneConfiguration.FORCE_DIRECTION_ALL?Direction.NORTH:Direction.from3DDataValue(mode);}
    public double getForceMaxVelocity(int b){return ClipbrushZoneConfiguration.clampMaxVelocity(profileDouble(b,ClipbrushZoneConfiguration.FORCE_MAX_VELOCITY_NBT,forceMaxVelocity));}
    public boolean forceAffectsPlayers(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_PLAYERS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_PLAYERS_NBT,forcePlayers);}
    public boolean forceAffectsCubes(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_CUBES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_CUBES_NBT,forceCubes);}
    public boolean forceAffectsMobs(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_MOBS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_MOBS_NBT,forceMobs);}
    public boolean forceAffectsTestElements(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_TEST_ELEMENTS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_TEST_ELEMENTS_NBT,forceTestElements);}
    public boolean forceAffectsItems(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_ITEMS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_ITEMS_NBT,forceItems);}
    public boolean forceAffectsProjectiles(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_PROJECTILES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_PROJECTILES_NBT,forceProjectiles);}
    public boolean forceAffectsVehicles(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_VEHICLES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_VEHICLES_NBT,forceVehicles);}
    public boolean forceAffectsMiscEntities(int b){return selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FORCE,AntlineIndicatorOutputConfiguration.FORCE_OTHER)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FORCE_MISC_NBT,forceMiscEntities);}
    public boolean isAirDrainEnabled(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.AIR_DRAIN)&&profileBoolRaw(b,ClipbrushZoneConfiguration.AIR_DRAIN_NBT,airDrain);}
    public boolean removesAirResistance(int b){return isBoundaryEnabled(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT,removeAirResistance);}
    public int getPortalGunLockMode(int b){return isBoundaryEnabled(b)?ClipbrushZoneConfiguration.sanitizePortalGunLockMode(profileInt(b,ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT,portalGunLockMode)):ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NONE;}
    public int getPortalGunLockMask(int b){return ClipbrushZoneConfiguration.sanitizeMask(profileInt(b,ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT,portalGunLockMask));}
    public int getPortalGunUnlockMask(int b){return ClipbrushZoneConfiguration.sanitizeMask(profileInt(b,ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT,portalGunUnlockMask)) & ~getPortalGunLockMask(b);}
    public int getGravityBoundaryMode(int b){return isBoundaryEnabled(b)
            ? ClipbrushZoneConfiguration.clampBoundaryMode(
                    getBoundaryProfile(b).getInt(ClipbrushZoneConfiguration.GRAVITY_BOUNDARY_MODE_NBT))
            : ClipbrushZoneConfiguration.BOUNDARY_INSIDE;}
    public int getFogBoundaryMode(int b){return isBoundaryEnabled(b)
            ? ClipbrushZoneConfiguration.clampBoundaryMode(
                    getBoundaryProfile(b).getInt(ClipbrushZoneConfiguration.FOG_BOUNDARY_MODE_NBT))
            : ClipbrushZoneConfiguration.BOUNDARY_INSIDE;}
    public boolean changesGravityDirection(int b){return isBoundaryEnabled(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT,gravityDirectionEnabled);}
    public Direction getGravityDirection(int b){return Direction.from3DDataValue(ClipbrushZoneConfiguration.sanitizeGravityDirection(profileInt(b,ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,gravityDirection)));}
    public boolean changesGravityStrength(int b){return isBoundaryEnabled(b)&&profileBoolRaw(b,ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT,gravityStrengthEnabled);}
    public double getGravityStrength(int b){return ClipbrushZoneConfiguration.clampGravityStrength(profileDouble(b,ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,gravityStrength));}
    public boolean isSmokeEnabled(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FOG)&&profileBoolRaw(b,ClipbrushZoneConfiguration.SMOKE_NBT,smoke);}
    private CompoundNBT smokeProfile(int b){return getBoundaryProfile(b);}
    public int getSmokeColor(int b){CompoundNBT p=smokeProfile(b);return ClipbrushZoneConfiguration.sanitizeSmokeColor(p.getInt(ClipbrushZoneConfiguration.SMOKE_COLOR_NBT));}
    public double getSmokeDensity(int b){CompoundNBT p=smokeProfile(b);return ClipbrushZoneConfiguration.clampPercent(p.getDouble(ClipbrushZoneConfiguration.SMOKE_DENSITY_NBT));}
    public double getSmokeVisibility(int b){CompoundNBT p=smokeProfile(b);return ClipbrushZoneConfiguration.clampPercent(p.getDouble(ClipbrushZoneConfiguration.SMOKE_VISIBILITY_NBT));}
    public boolean isSmokeFadeEnabled(int b){return smokeProfile(b).getBoolean(ClipbrushZoneConfiguration.SMOKE_FADE_NBT);}
    public double getSmokeFadeMin(int b){return ClipbrushZoneConfiguration.clampPercent(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MIN_NBT));}
    public double getSmokeFadeMax(int b){return ClipbrushZoneConfiguration.clampPercent(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_MAX_NBT));}
    public double getSmokeFadeSpeedMin(int b){return ClipbrushZoneConfiguration.clampFadeSpeed(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MIN_NBT));}
    public double getSmokeFadeSpeedMax(int b){return ClipbrushZoneConfiguration.clampFadeSpeed(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_SPEED_MAX_NBT));}
    public boolean isSmokeTransitionEnabled(int b){return smokeProfile(b).getBoolean(ClipbrushZoneConfiguration.SMOKE_TRANSITION_NBT);}
    public double getSmokeFadeInTime(int b){return ClipbrushZoneConfiguration.clampFadeSpeed(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_IN_TIME_NBT));}
    public double getSmokeFadeOutTime(int b){return ClipbrushZoneConfiguration.clampFadeSpeed(smokeProfile(b).getDouble(ClipbrushZoneConfiguration.SMOKE_FADE_OUT_TIME_NBT));}
    public boolean fizzlesBlockedCubes(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.FIZZLE,AntlineIndicatorOutputConfiguration.FIZZLE_CUBES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.FIZZLE_CUBES_NBT,fizzleBlockedCubes);}
    public boolean killsPlayers(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_PLAYERS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_PLAYERS_NBT,killPlayers);} public boolean killsCubes(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_CUBES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_CUBES_NBT,killCubes);}
    public boolean killsMobs(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_MOBS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_MOBS_NBT,killMobs);} public boolean killsTestElements(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_TEST_ELEMENTS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_TEST_ELEMENTS_NBT,killTestElements);}
    public boolean killsItems(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_ITEMS)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_ITEMS_NBT,killItems);} public boolean killsProjectiles(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_PROJECTILES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_PROJECTILES_NBT,killProjectiles);}
    public boolean killsVehicles(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_VEHICLES)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_VEHICLES_NBT,killVehicles);} public boolean killsMiscEntities(int b){return isBoundaryEnabled(b)&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.KILL,AntlineIndicatorOutputConfiguration.KILL_OTHER)&&profileBoolRaw(b,ClipbrushZoneConfiguration.KILL_MISC_NBT,killMiscEntities);}
    public int getResetPortalMask(int b){
        if(!isBoundaryEnabled(b))return 0;
        int configured=profileMask(b,ClipbrushZoneConfiguration.RESET_PORTAL_MASK_NBT,resetPortalMask);
        int live=0;
        if((configured&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.RESET_PORTALS,AntlineIndicatorOutputConfiguration.RESET_PRIMARY))live|=ClipbrushZoneConfiguration.PRIMARY_MASK;
        if((configured&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.RESET_PORTALS,AntlineIndicatorOutputConfiguration.RESET_SECONDARY))live|=ClipbrushZoneConfiguration.SECONDARY_MASK;
        if((configured&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.RESET_PORTALS,AntlineIndicatorOutputConfiguration.RESET_TERTIARY))live|=ClipbrushZoneConfiguration.TERTIARY_MASK;
        return live;
    } public boolean resetsPortals(int b){return getResetPortalMask(b)!=0;}
    public boolean blocksPortalShots(int b,net.portalmod.common.sorted.portal.PortalEnd e){
        return blocksPortalShotsMask(b, e==net.portalmod.common.sorted.portal.PortalEnd.PRIMARY
                ? ClipbrushZoneConfiguration.PRIMARY_MASK
                : e==net.portalmod.common.sorted.portal.PortalEnd.SECONDARY
                ? ClipbrushZoneConfiguration.SECONDARY_MASK : 0);
    }
    public boolean blocksPortalShotsMask(int b,int portalBit){
        if(!isBoundaryEnabled(b))return false;
        int m=profileMask(b,ClipbrushZoneConfiguration.PORTAL_SHOT_MASK_NBT,ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalShots,blockSecondaryPortalShots,blockTertiaryPortalShots));
        if(portalBit==ClipbrushZoneConfiguration.PRIMARY_MASK)return (m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_SHOT_PRIMARY);
        if(portalBit==ClipbrushZoneConfiguration.SECONDARY_MASK)return (m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_SHOT_SECONDARY);
        return portalBit==ClipbrushZoneConfiguration.TERTIARY_MASK&&(m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_SHOT_TERTIARY);
    }
    public boolean blocksPortalPlacement(int b,net.portalmod.common.sorted.portal.PortalEnd e){
        return blocksPortalPlacementMask(b, e==net.portalmod.common.sorted.portal.PortalEnd.PRIMARY
                ? ClipbrushZoneConfiguration.PRIMARY_MASK
                : e==net.portalmod.common.sorted.portal.PortalEnd.SECONDARY
                ? ClipbrushZoneConfiguration.SECONDARY_MASK : 0);
    }
    public boolean blocksPortalPlacementMask(int b,int portalBit){
        if(!isBoundaryEnabled(b))return false;
        int m=profileMask(b,ClipbrushZoneConfiguration.PORTAL_PLACEMENT_MASK_NBT,ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalPlacement,blockSecondaryPortalPlacement,blockTertiaryPortalPlacement));
        if(portalBit==ClipbrushZoneConfiguration.PRIMARY_MASK)return (m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_PLACE_PRIMARY);
        if(portalBit==ClipbrushZoneConfiguration.SECONDARY_MASK)return (m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_PLACE_SECONDARY);
        return portalBit==ClipbrushZoneConfiguration.TERTIARY_MASK&&(m&portalBit)!=0&&selectiveFeatureGate(AntlineIndicatorOutputConfiguration.ClipbrushToggle.PORTAL_BLOCKING,AntlineIndicatorOutputConfiguration.PORTAL_PLACE_TERTIARY);
    }

    public List<ClipbrushPassage> getPassages(int boundary) {
        if (boundary < 0 || boundary >= this.boundaryCount) return Collections.emptyList();
        return Collections.unmodifiableList(this.passages[boundary]);
    }
    public List<ClipbrushPassage> getPassages(int boundary, ClipbrushPassage.Type type) {
        if (boundary < 0 || boundary >= this.boundaryCount || type == null) return Collections.emptyList();
        ArrayList<ClipbrushPassage> out = new ArrayList<>();
        for (ClipbrushPassage p : this.passages[boundary]) if (p != null && p.getType() == type) out.add(p);
        return out;
    }
    public int getPassageCount(int boundary, ClipbrushPassage.Type type) { return getPassages(boundary,type).size(); }
    public void setPassage(int boundary, ClipbrushPassage.Type type, int index, ClipbrushPassage passage) {
        if (boundary < 0 || boundary >= this.boundaryCount || type == null || passage == null || passage.getType()!=type) return;
        int seen=0;
        for (int i=0;i<this.passages[boundary].size();i++) {
            ClipbrushPassage current=this.passages[boundary].get(i);
            if (current.getType()!=type) continue;
            if (seen++==index) { this.passages[boundary].set(i,passage); ClipbrushZoneManager.invalidateGeometry(this); setChangedAndSync(); return; }
        }
        if (index==seen && seen<ClipbrushZoneConfiguration.MAX_PASSAGES_PER_TYPE) {
            this.passages[boundary].add(passage); ClipbrushZoneManager.invalidateGeometry(this); setChangedAndSync();
        }
    }
    public void removeLastPassage(int boundary, ClipbrushPassage.Type type) {
        if (boundary < 0 || boundary >= this.boundaryCount || type == null) return;
        for (int i=this.passages[boundary].size()-1;i>=0;i--) if (this.passages[boundary].get(i).getType()==type) {
            this.passages[boundary].remove(i); ClipbrushZoneManager.invalidateGeometry(this); setChangedAndSync(); return;
        }
    }
    public void clearPassages(int boundary) {
        if (boundary < 0 || boundary >= this.boundaryCount || this.passages[boundary].isEmpty()) return;
        this.passages[boundary].clear();
        ClipbrushZoneManager.invalidateGeometry(this);
        setChangedAndSync();
    }
    public ListNBT savePassages(int boundary) {
        ListNBT out=new ListNBT();
        if(boundary<0||boundary>=this.boundaryCount)return out;
        for(ClipbrushPassage p:this.passages[boundary])if(p!=null)out.add(p.save());
        return out;
    }

    public boolean isZoneEnabled(){return zoneEnabled;}
    public boolean isActivationSignalActive(){return activationSignal;}
    public boolean isDefaultOff(int boundary){return profileBoolRaw(boundary,ClipbrushZoneConfiguration.OFF_NBT,defaultOff);}
    public boolean isBoundaryEnabled(int boundary){return boundary>=0&&boundary<this.boundaryCount&&isBoundaryEnabledForSignal(boundary,this.activationSignal);}
    public boolean blocksPlayers(){return blockPlayers;}
    public boolean blocksCubes(){return blockCubes;} public boolean blocksMobs(){return blockMobs;}
    public boolean blocksItems(){return blockItems;} public boolean blocksLasers(){return blockLasers;}
    public boolean blocksProjectiles(){return blockProjectiles;} public boolean blocksBullets(){return blockBullets;} public boolean blocksBoats(){return blockBoats;}
    public boolean blocksMinecarts(){return blockMinecarts;} public boolean blocksArmorStands(){return blockArmorStands;}
    public boolean blocksTnt(){return blockTnt;} public boolean blocksXpOrbs(){return blockXpOrbs;}
    public boolean blocksTurrets(){return blockTurrets;}
    public boolean blocksItemFrames(){return blockItemFrames;} public boolean blocksFallingBlocks(){return blockFallingBlocks;}
    public boolean blocksMiscEntities(){return blockMiscEntities;}
    public boolean blocksAnyLegacyOther(){return blockItems||blockProjectiles||blockBullets||blockBoats||blockMinecarts||blockArmorStands||blockTnt||blockXpOrbs||blockTurrets||blockItemFrames||blockFallingBlocks||blockMiscEntities;}
    /** Compatibility alias retained for older Glacier code. */ public boolean blocksOtherEntities(){return blocksAnyLegacyOther();}
    public boolean isSolidVolume(){return isSolidVolume(0);}
    public boolean isSolidVolume(int boundary){return boundary>=0&&boundary<this.boundaryCount&&solidVolumes[boundary];}
    public boolean fizzlesBlockedCubes(){return fizzleBlockedCubes;}
    public boolean killsPlayers(){return killPlayers;} public boolean killsCubes(){return killCubes;}
    public boolean killsMobs(){return killMobs;} public boolean killsTestElements(){return killTestElements;}
    public boolean killsItems(){return killItems;} public boolean killsProjectiles(){return killProjectiles;}
    public boolean killsVehicles(){return killVehicles;} public boolean killsMiscEntities(){return killMiscEntities;}
    public boolean resetsPortals(){return resetPortalMask != 0;}
    public int getResetPortalMask(){return ClipbrushZoneConfiguration.sanitizeMask(resetPortalMask);}
    public boolean resetsPortal(net.portalmod.common.sorted.portal.PortalEnd end){
        if(end==net.portalmod.common.sorted.portal.PortalEnd.PRIMARY)return (getResetPortalMask()&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0;
        if(end==net.portalmod.common.sorted.portal.PortalEnd.SECONDARY)return (getResetPortalMask()&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0;
        return false;
    }
    public boolean blocksPrimaryPortalShots(){return blockPrimaryPortalShots;} public boolean blocksSecondaryPortalShots(){return blockSecondaryPortalShots;} public boolean blocksTertiaryPortalShots(){return blockTertiaryPortalShots;}
    public boolean blocksPrimaryPortalPlacement(){return blockPrimaryPortalPlacement;} public boolean blocksSecondaryPortalPlacement(){return blockSecondaryPortalPlacement;} public boolean blocksTertiaryPortalPlacement(){return blockTertiaryPortalPlacement;}
    public boolean blocksPortalShots(net.portalmod.common.sorted.portal.PortalEnd e){if(e==net.portalmod.common.sorted.portal.PortalEnd.PRIMARY)return blockPrimaryPortalShots;if(e==net.portalmod.common.sorted.portal.PortalEnd.SECONDARY)return blockSecondaryPortalShots;return false;}
    public boolean blocksPortalPlacement(net.portalmod.common.sorted.portal.PortalEnd e){if(e==net.portalmod.common.sorted.portal.PortalEnd.PRIMARY)return blockPrimaryPortalPlacement;if(e==net.portalmod.common.sorted.portal.PortalEnd.SECONDARY)return blockSecondaryPortalPlacement;return false;}

    public void setCollisionFilters(boolean players, boolean cubes, boolean mobs, boolean items, boolean lasers,
                                    boolean projectiles, boolean bullets, boolean boats, boolean minecarts, boolean armorStands,
                                    boolean tnt, boolean xp, boolean turrets,
                                    boolean itemFrames, boolean fallingBlocks, boolean misc) {
        blockPlayers=players; blockCubes=cubes; blockMobs=mobs; blockItems=items; blockLasers=lasers;
        blockProjectiles=projectiles; blockBullets=bullets; blockBoats=boats; blockMinecarts=minecarts; blockArmorStands=armorStands;
        blockTnt=tnt; blockXpOrbs=xp; blockTurrets=turrets;
        blockItemFrames=itemFrames; blockFallingBlocks=fallingBlocks; blockMiscEntities=misc; setChangedAndSync();
    }
    /** Old four-filter writer migrates Other into all legacy catches. */
    public void setCollisionFilters(boolean players, boolean cubes, boolean mobs, boolean other) {
        setCollisionFilters(players,cubes,mobs,other,other,other,other,other,other,other,other,other,other,other,other,other);
    }
    public void setPortalBlockOptions(boolean ps,boolean ss,boolean pp,boolean sp){setPortalBlockOptions(ps,ss,false,pp,sp,false);}
    public void setPortalBlockOptions(boolean ps,boolean ss,boolean ts,boolean pp,boolean sp,boolean tp){blockPrimaryPortalShots=ps;blockSecondaryPortalShots=ss;blockTertiaryPortalShots=ts;blockPrimaryPortalPlacement=pp;blockSecondaryPortalPlacement=sp;blockTertiaryPortalPlacement=tp;setChangedAndSync();}
    /** Legacy writer targets boundary #1 and keeps the controller-wide fizzle/reset options. */
    public void setBoundaryOptions(boolean solid,boolean fizzle,int resetMask){setBoundarySolidVolume(0,solid,false);fizzleBlockedCubes=fizzle;resetPortalMask=ClipbrushZoneConfiguration.sanitizeMask(resetMask);setChangedAndSync();}
    public void setBoundarySolidVolume(int boundary, boolean solid){setBoundarySolidVolume(boundary,solid,true);}
    private void setBoundarySolidVolume(int boundary, boolean solid, boolean sync){
        if(boundary<0||boundary>=this.boundaryCount)return;
        if(this.solidVolumes[boundary]==solid)return;
        this.solidVolumes[boundary]=solid;
        invalidateFieldCache(boundary);
        if(sync)setChangedAndSync();
    }
    public void setKillOptions(boolean players,boolean cubes,boolean mobs,boolean testElements,boolean items,boolean projectiles,boolean vehicles,boolean misc){
        killPlayers=players;killCubes=cubes;killMobs=mobs;killTestElements=testElements;
        killItems=items;killProjectiles=projectiles;killVehicles=vehicles;killMiscEntities=misc;setChangedAndSync();
    }
    public void setBoundaryOptions(boolean solid,boolean fizzle,boolean reset){setBoundaryOptions(solid,fizzle,reset?ClipbrushZoneConfiguration.ALL_PORTALS_MASK:0);}
    public void setPortalBlockOptions(boolean shots,boolean placement){setPortalBlockOptions(shots,shots,placement,placement);}

    private void setChangedAndSync(){setChanged();if(level!=null){BlockState s=level.getBlockState(worldPosition);level.sendBlockUpdated(worldPosition,s,s,3);}}

    @Override public CompoundNBT save(CompoundNBT nbt) {
        // Preserve the original single-boundary keys for old Glacier readers/world tools.
        if (hasField(0)) {
            nbt.putInt("ClipbrushStartQX",startQx[0]); nbt.putInt("ClipbrushStartQY",startQy[0]); nbt.putInt("ClipbrushStartQZ",startQz[0]);
            nbt.putInt("ClipbrushEndQX",endQx[0]); nbt.putInt("ClipbrushEndQY",endQy[0]); nbt.putInt("ClipbrushEndQZ",endQz[0]);
            BlockPos legacyStart=new BlockPos(Math.floorDiv(startQx[0],4),Math.floorDiv(startQy[0],4),Math.floorDiv(startQz[0],4));
            BlockPos legacyEnd=new BlockPos(Math.floorDiv(endQx[0],4),Math.floorDiv(endQy[0],4),Math.floorDiv(endQz[0],4));
            nbt.putLong("ClipbrushStart",legacyStart.asLong()); nbt.putLong("ClipbrushEnd",legacyEnd.asLong());
        } else {
            nbt.remove("ClipbrushStartQX"); nbt.remove("ClipbrushStartQY"); nbt.remove("ClipbrushStartQZ");
            nbt.remove("ClipbrushEndQX"); nbt.remove("ClipbrushEndQY"); nbt.remove("ClipbrushEndQZ");
            nbt.remove("ClipbrushStart"); nbt.remove("ClipbrushEnd");
        }

        nbt.putInt(BOUNDARY_COUNT_NBT, this.boundaryCount);
        ListNBT boundaries = new ListNBT();
        // The legacy root NBT is intentionally only a compatibility subset; it does NOT contain
        // every per-boundary setting (fog transition/times, lighting/force options, etc.).  v428
        // incorrectly omitted boundary #1's Profile under the assumption that the root was complete,
        // which made those settings fall back to defaults after a world save/reload.  Keep exactly
        // one authoritative full profile for boundary #1.  Additional boundaries may still omit an
        // identical profile and inherit boundary #1 safely, preserving most of the v428 NBT savings.
        CompoundNBT firstProfile = getBoundaryProfile(0);
        for (int i = 0; i < this.boundaryCount; i++) {
            CompoundNBT entry = new CompoundNBT();
            entry.putBoolean("HasField", this.hasFields[i]);
            entry.putBoolean("SolidVolume", this.solidVolumes[i]);
            CompoundNBT profile = getBoundaryProfile(i);
            if (i == 0 || !profile.equals(firstProfile)) {
                entry.put(ClipbrushZoneConfiguration.PROFILE_NBT, profile);
            }
            ListNBT savedPassages = savePassages(i);
            if (!savedPassages.isEmpty()) {
                entry.put(ClipbrushZoneConfiguration.PASSAGES_NBT, savedPassages);
            }
            if (this.hasFields[i]) {
                entry.putInt("SX", this.startQx[i]); entry.putInt("SY", this.startQy[i]); entry.putInt("SZ", this.startQz[i]);
                entry.putInt("EX", this.endQx[i]); entry.putInt("EY", this.endQy[i]); entry.putInt("EZ", this.endQz[i]);
            }
            boundaries.add(entry);
        }
        nbt.put(BOUNDARIES_NBT, boundaries);

        nbt.putBoolean("ClipbrushPlayers",blockPlayers); nbt.putBoolean("ClipbrushCubes",blockCubes); nbt.putBoolean("ClipbrushMobs",blockMobs);
        nbt.putBoolean("ClipbrushOtherEntities",blocksAnyLegacyOther());
        nbt.putBoolean("ClipbrushItems",blockItems); nbt.putBoolean("ClipbrushLasers",blockLasers); nbt.putBoolean("ClipbrushProjectiles",blockProjectiles); nbt.putBoolean("ClipbrushBullets",blockBullets);
        nbt.putBoolean("ClipbrushBoats",blockBoats); nbt.putBoolean("ClipbrushMinecarts",blockMinecarts); nbt.putBoolean("ClipbrushArmorStands",blockArmorStands);
        nbt.putBoolean("ClipbrushTNT",blockTnt); nbt.putBoolean("ClipbrushXPOrbs",blockXpOrbs); nbt.putBoolean("ClipbrushTurrets",blockTurrets);
        nbt.putBoolean("ClipbrushItemFrames",blockItemFrames);
        nbt.putBoolean("ClipbrushFallingBlocks",blockFallingBlocks); nbt.putBoolean("ClipbrushMiscEntities",blockMiscEntities);
        nbt.putBoolean("ClipbrushSolidVolume",isSolidVolume(0)); nbt.putBoolean("ClipbrushFizzleCubes",fizzleBlockedCubes); nbt.putInt("ClipbrushResetPortalMask",getResetPortalMask()); nbt.putBoolean("ClipbrushResetPortals",resetsPortals());
        nbt.putBoolean("ClipbrushKillPlayers",killPlayers); nbt.putBoolean("ClipbrushKillCubes",killCubes);
        nbt.putBoolean("ClipbrushKillMobs",killMobs); nbt.putBoolean("ClipbrushKillTestElements",killTestElements);
        nbt.putBoolean("ClipbrushKillItems",killItems); nbt.putBoolean("ClipbrushKillProjectiles",killProjectiles);
        nbt.putBoolean("ClipbrushKillVehicles",killVehicles); nbt.putBoolean("ClipbrushKillMiscEntities",killMiscEntities);
        int sm=ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalShots,blockSecondaryPortalShots,blockTertiaryPortalShots), pm=ClipbrushZoneConfiguration.portalMask(blockPrimaryPortalPlacement,blockSecondaryPortalPlacement,blockTertiaryPortalPlacement);
        nbt.putInt("ClipbrushPortalShotMask",sm); nbt.putInt("ClipbrushPortalPlacementMask",pm);
        nbt.putBoolean("ClipbrushPortalShotPrimary",blockPrimaryPortalShots); nbt.putBoolean("ClipbrushPortalShotSecondary",blockSecondaryPortalShots); nbt.putBoolean("ClipbrushPortalShotTertiary",blockTertiaryPortalShots);
        nbt.putBoolean("ClipbrushPortalPlacementPrimary",blockPrimaryPortalPlacement); nbt.putBoolean("ClipbrushPortalPlacementSecondary",blockSecondaryPortalPlacement); nbt.putBoolean("ClipbrushPortalPlacementTertiary",blockTertiaryPortalPlacement);
        nbt.putBoolean("ClipbrushPortalShots",sm==ClipbrushZoneConfiguration.ALL_PORTALS_MASK); nbt.putBoolean("ClipbrushPortalPlacement",pm==ClipbrushZoneConfiguration.ALL_PORTALS_MASK);
        nbt.putBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT,airDrain); nbt.putBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT,removeAirResistance);
        nbt.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT,ClipbrushZoneConfiguration.sanitizePortalGunLockMode(portalGunLockMode));
        nbt.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT,ClipbrushZoneConfiguration.sanitizeMask(portalGunLockMask));
        nbt.putInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT,ClipbrushZoneConfiguration.sanitizeMask(portalGunUnlockMask)&~ClipbrushZoneConfiguration.sanitizeMask(portalGunLockMask));
        nbt.putBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT,gravityDirectionEnabled);
        nbt.putInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,ClipbrushZoneConfiguration.sanitizeGravityDirection(gravityDirection));
        nbt.putBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT,gravityStrengthEnabled);
        nbt.putDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,ClipbrushZoneConfiguration.clampGravityStrength(gravityStrength));
        nbt.putBoolean(ClipbrushZoneConfiguration.SMOKE_NBT,smoke);
        nbt.putBoolean("ClipbrushActivationSignal",activationSignal);
        nbt.putBoolean("ClipbrushEnabled",zoneEnabled);
        return super.save(nbt);
    }

    @Override public void load(BlockState state,CompoundNBT nbt){super.load(state,nbt);loadClipbrush(nbt);}
    public void loadClipbrush(CompoundNBT nbt) {
        Arrays.fill(this.hasFields, false);
        Arrays.fill(this.solidVolumes, false);
        for (List<ClipbrushPassage> list : this.passages) list.clear();
        Arrays.fill(this.brushProfiles, null);
        this.boundaryCount = 1;
        invalidateFieldCache();

        if (nbt.contains(BOUNDARIES_NBT, 9)) {
            ListNBT list = nbt.getList(BOUNDARIES_NBT, 10);
            this.boundaryCount = clampBoundaryCount(nbt.contains(BOUNDARY_COUNT_NBT,3)
                    ? nbt.getInt(BOUNDARY_COUNT_NBT) : Math.max(1, list.size()));
            for (int i = 0; i < this.boundaryCount && i < list.size(); i++) {
                CompoundNBT entry = list.getCompound(i);
                this.hasFields[i] = entry.getBoolean("HasField");
                this.solidVolumes[i] = entry.getBoolean("SolidVolume");
                if (entry.contains(ClipbrushZoneConfiguration.PROFILE_NBT,10)) this.brushProfiles[i]=entry.getCompound(ClipbrushZoneConfiguration.PROFILE_NBT).copy();
                if (entry.contains(ClipbrushZoneConfiguration.PASSAGES_NBT,9)) {
                    ListNBT passageList=entry.getList(ClipbrushZoneConfiguration.PASSAGES_NBT,10);
                    for(int pi=0;pi<passageList.size();pi++){ClipbrushPassage passage=ClipbrushPassage.load(passageList.getCompound(pi));if(passage!=null)this.passages[i].add(passage);}
                }
                if (this.hasFields[i]) {
                    this.startQx[i]=entry.getInt("SX");this.startQy[i]=entry.getInt("SY");this.startQz[i]=entry.getInt("SZ");
                    this.endQx[i]=entry.getInt("EX");this.endQy[i]=entry.getInt("EY");this.endQz[i]=entry.getInt("EZ");
                }
            }
        } else {
            // Migrate the old one-boundary format into boundary #1.
            this.boundaryCount = 1;
            if(nbt.contains("ClipbrushStartQX",3)&&nbt.contains("ClipbrushEndQX",3)){
                hasFields[0]=true; startQx[0]=nbt.getInt("ClipbrushStartQX");startQy[0]=nbt.getInt("ClipbrushStartQY");startQz[0]=nbt.getInt("ClipbrushStartQZ");
                endQx[0]=nbt.getInt("ClipbrushEndQX");endQy[0]=nbt.getInt("ClipbrushEndQY");endQz[0]=nbt.getInt("ClipbrushEndQZ");
            }else if(nbt.contains("ClipbrushStart",4)&&nbt.contains("ClipbrushEnd",4)){
                BlockPos a=BlockPos.of(nbt.getLong("ClipbrushStart")),b=BlockPos.of(nbt.getLong("ClipbrushEnd"));
                hasFields[0]=true;startQx[0]=a.getX()*4;startQy[0]=a.getY()*4;startQz[0]=a.getZ()*4;endQx[0]=b.getX()*4;endQy[0]=b.getY()*4;endQz[0]=b.getZ()*4;
            }
            solidVolumes[0]=nbt.getBoolean("ClipbrushSolidVolume");
        }

        blockPlayers=!nbt.contains("ClipbrushPlayers")||nbt.getBoolean("ClipbrushPlayers"); blockCubes=nbt.getBoolean("ClipbrushCubes"); blockMobs=nbt.getBoolean("ClipbrushMobs");
        boolean oldOther=nbt.getBoolean("ClipbrushOtherEntities");
        blockItems=nbt.contains("ClipbrushItems")?nbt.getBoolean("ClipbrushItems"):oldOther;
        blockLasers=nbt.contains("ClipbrushLasers")?nbt.getBoolean("ClipbrushLasers"):oldOther;
        blockProjectiles=nbt.contains("ClipbrushProjectiles")?nbt.getBoolean("ClipbrushProjectiles"):oldOther;
        blockBullets=nbt.contains("ClipbrushBullets")?nbt.getBoolean("ClipbrushBullets"):oldOther;
        blockBoats=nbt.contains("ClipbrushBoats")?nbt.getBoolean("ClipbrushBoats"):oldOther;
        blockMinecarts=nbt.contains("ClipbrushMinecarts")?nbt.getBoolean("ClipbrushMinecarts"):oldOther;
        blockArmorStands=nbt.contains("ClipbrushArmorStands")?nbt.getBoolean("ClipbrushArmorStands"):oldOther;
        blockTnt=nbt.contains("ClipbrushTNT")?nbt.getBoolean("ClipbrushTNT"):oldOther;
        blockXpOrbs=nbt.contains("ClipbrushXPOrbs")?nbt.getBoolean("ClipbrushXPOrbs"):oldOther;
        blockTurrets=nbt.contains("ClipbrushTurrets")?nbt.getBoolean("ClipbrushTurrets"):oldOther;
        blockItemFrames=nbt.contains("ClipbrushItemFrames")?nbt.getBoolean("ClipbrushItemFrames"):oldOther;
        blockFallingBlocks=nbt.contains("ClipbrushFallingBlocks")?nbt.getBoolean("ClipbrushFallingBlocks"):oldOther;
        blockMiscEntities=nbt.contains("ClipbrushMiscEntities")?nbt.getBoolean("ClipbrushMiscEntities"):oldOther;
        fizzleBlockedCubes=nbt.getBoolean("ClipbrushFizzleCubes");resetPortalMask=nbt.contains("ClipbrushResetPortalMask",3)?ClipbrushZoneConfiguration.sanitizeMask(nbt.getInt("ClipbrushResetPortalMask")):(nbt.getBoolean("ClipbrushResetPortals")?ClipbrushZoneConfiguration.ALL_PORTALS_MASK:0);
        killPlayers=nbt.getBoolean("ClipbrushKillPlayers");killCubes=nbt.getBoolean("ClipbrushKillCubes");
        killMobs=nbt.getBoolean("ClipbrushKillMobs");killTestElements=nbt.getBoolean("ClipbrushKillTestElements");
        killItems=nbt.getBoolean("ClipbrushKillItems");killProjectiles=nbt.getBoolean("ClipbrushKillProjectiles");
        killVehicles=nbt.getBoolean("ClipbrushKillVehicles");killMiscEntities=nbt.getBoolean("ClipbrushKillMiscEntities");
        int sm=nbt.contains("ClipbrushPortalShotMask",3)?ClipbrushZoneConfiguration.sanitizeMask(nbt.getInt("ClipbrushPortalShotMask")):ClipbrushZoneConfiguration.portalMask(nbt.getBoolean("ClipbrushPortalShotPrimary")||nbt.getBoolean("ClipbrushPortalShots"),nbt.getBoolean("ClipbrushPortalShotSecondary")||nbt.getBoolean("ClipbrushPortalShots"),nbt.getBoolean("ClipbrushPortalShotTertiary")||nbt.getBoolean("ClipbrushPortalShots"));
        int pm=nbt.contains("ClipbrushPortalPlacementMask",3)?ClipbrushZoneConfiguration.sanitizeMask(nbt.getInt("ClipbrushPortalPlacementMask")):ClipbrushZoneConfiguration.portalMask(nbt.getBoolean("ClipbrushPortalPlacementPrimary")||nbt.getBoolean("ClipbrushPortalPlacement"),nbt.getBoolean("ClipbrushPortalPlacementSecondary")||nbt.getBoolean("ClipbrushPortalPlacement"),nbt.getBoolean("ClipbrushPortalPlacementTertiary")||nbt.getBoolean("ClipbrushPortalPlacement"));
        blockPrimaryPortalShots=(sm&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0;
        blockSecondaryPortalShots=(sm&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0;
        blockTertiaryPortalShots=(sm&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0;
        blockPrimaryPortalPlacement=(pm&ClipbrushZoneConfiguration.PRIMARY_MASK)!=0;
        blockSecondaryPortalPlacement=(pm&ClipbrushZoneConfiguration.SECONDARY_MASK)!=0;
        blockTertiaryPortalPlacement=(pm&ClipbrushZoneConfiguration.TERTIARY_MASK)!=0;
        airDrain=nbt.getBoolean(ClipbrushZoneConfiguration.AIR_DRAIN_NBT);removeAirResistance=nbt.getBoolean(ClipbrushZoneConfiguration.REMOVE_AIR_RESISTANCE_NBT);
        portalGunLockMode=ClipbrushZoneConfiguration.sanitizePortalGunLockMode(nbt.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NBT));
        portalGunLockMask=ClipbrushZoneConfiguration.sanitizeMask(nbt.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MASK_NBT));
        portalGunUnlockMask=ClipbrushZoneConfiguration.sanitizeMask(nbt.getInt(ClipbrushZoneConfiguration.PORTAL_GUN_UNLOCK_MASK_NBT))&~portalGunLockMask;
        gravityDirectionEnabled=nbt.getBoolean(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_ENABLED_NBT);
        gravityDirection=ClipbrushZoneConfiguration.sanitizeGravityDirection(nbt.contains(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,3)?nbt.getInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT):Direction.DOWN.get3DDataValue());
        gravityStrengthEnabled=nbt.getBoolean(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_ENABLED_NBT);
        gravityStrength=ClipbrushZoneConfiguration.clampGravityStrength(nbt.contains(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT,6)?nbt.getDouble(ClipbrushZoneConfiguration.GRAVITY_STRENGTH_NBT):1.0D);
        smoke=nbt.getBoolean(ClipbrushZoneConfiguration.SMOKE_NBT);
        // Boundary #1 is the authoritative profile whenever it is present.  Additional sparse
        // boundaries inherit it.  Older/pre-v435 saves that genuinely lack a first Profile still
        // fall back to the legacy root subset exactly as before.
        if(this.brushProfiles[0]==null)this.brushProfiles[0]=legacyProfile();
        CompoundNBT sharedFirstProfile=this.brushProfiles[0].copy();
        for(int i=1;i<this.boundaryCount;i++)if(this.brushProfiles[i]==null)this.brushProfiles[i]=sharedFirstProfile.copy();
        applyLegacyProfile(this.brushProfiles[0]);
        activationSignal=nbt.getBoolean("ClipbrushActivationSignal");
        zoneEnabled=nbt.contains("ClipbrushEnabled")?nbt.getBoolean("ClipbrushEnabled"):computeAnyBoundaryEnabled(activationSignal);
        // Initial chunk NBT loading is followed by onLoad()->register()->refreshIndexes().  Running
        // the full chunk lighting-index build here as well doubled load cost for every configured
        // light/dark Clipbrush.  Live update packets still need an immediate rebuild.
        if(this.glacierRuntimeRegistered && this.level!=null) ClipbrushZoneManager.refreshIndexes(this);
    }

    @Override public void rotate(Rotation r){
        for(int i=0;i<this.boundaryCount;i++){
            if(hasFields[i]){int[]a=rotateQ(startQx[i],startQz[i],r),b=rotateQ(endQx[i],endQz[i],r);startQx[i]=a[0];startQz[i]=a[1];endQx[i]=b[0];endQz[i]=b[1];}
            for(int p=0;p<passages[i].size();p++)passages[i].set(p,passages[i].get(p).rotate(r));
            rotateForceDirection(i,r);
            rotateGravityDirection(i,r);
        }
        invalidateFieldCache();
    }
    private static int[] rotateQ(int x,int z,Rotation r){switch(r){case CLOCKWISE_90:return new int[]{-z,x};case CLOCKWISE_180:return new int[]{-x,-z};case COUNTERCLOCKWISE_90:return new int[]{z,-x};default:return new int[]{x,z};}}
    private void rotateForceDirection(int boundary,Rotation r){
        if(r==null||r==Rotation.NONE)return;
        if(isForceAllDirections(boundary))return;
        Direction d=getForceDirection(boundary);
        if(d.getAxis()!=Direction.Axis.Y){
            switch(r){case CLOCKWISE_90:d=d.getClockWise();break;case CLOCKWISE_180:d=d.getOpposite();break;case COUNTERCLOCKWISE_90:d=d.getCounterClockWise();break;default:break;}
        }
        setForceDirectionRaw(boundary,d);
    }
    private void mirrorForceDirection(int boundary,Mirror m){
        if(m==null||m==Mirror.NONE)return;
        if(isForceAllDirections(boundary))return;
        Direction d=getForceDirection(boundary);
        if(m==Mirror.FRONT_BACK&&(d==Direction.EAST||d==Direction.WEST))d=d.getOpposite();
        else if(m==Mirror.LEFT_RIGHT&&(d==Direction.NORTH||d==Direction.SOUTH))d=d.getOpposite();
        setForceDirectionRaw(boundary,d);
    }
    private void rotateGravityDirection(int boundary,Rotation r){
        if(r==null||r==Rotation.NONE)return;
        Direction d=getGravityDirection(boundary);
        if(d.getAxis()!=Direction.Axis.Y){
            switch(r){case CLOCKWISE_90:d=d.getClockWise();break;case CLOCKWISE_180:d=d.getOpposite();break;case COUNTERCLOCKWISE_90:d=d.getCounterClockWise();break;default:break;}
        }
        setGravityDirectionRaw(boundary,d);
    }
    private void mirrorGravityDirection(int boundary,Mirror m){
        if(m==null||m==Mirror.NONE)return;
        Direction d=getGravityDirection(boundary);
        if(m==Mirror.FRONT_BACK&&(d==Direction.EAST||d==Direction.WEST))d=d.getOpposite();
        else if(m==Mirror.LEFT_RIGHT&&(d==Direction.NORTH||d==Direction.SOUTH))d=d.getOpposite();
        setGravityDirectionRaw(boundary,d);
    }
    private void setGravityDirectionRaw(int boundary,Direction direction){
        int value=ClipbrushZoneConfiguration.sanitizeGravityDirection((direction==null?Direction.DOWN:direction).get3DDataValue());
        if(boundary<=0){gravityDirection=value;if(this.brushProfiles[0]!=null)this.brushProfiles[0].putInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,value);}
        else{if(this.brushProfiles[boundary]==null)this.brushProfiles[boundary]=ClipbrushZoneConfiguration.defaultBrushProfile();this.brushProfiles[boundary].putInt(ClipbrushZoneConfiguration.GRAVITY_DIRECTION_NBT,value);}
    }
    private void setForceDirectionRaw(int boundary,Direction direction){
        int value=(direction==null?Direction.NORTH:direction).get3DDataValue();
        if(boundary<=0){forceDirection=value;if(this.brushProfiles[0]!=null)this.brushProfiles[0].putInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,value);}
        else{if(this.brushProfiles[boundary]==null)this.brushProfiles[boundary]=ClipbrushZoneConfiguration.defaultBrushProfile();this.brushProfiles[boundary].putInt(ClipbrushZoneConfiguration.FORCE_DIRECTION_NBT,value);}
    }
    @Override public void mirror(Mirror m){
        for(int i=0;i<this.boundaryCount;i++){
            if(hasFields[i]){if(m==Mirror.FRONT_BACK){startQx[i]=-startQx[i];endQx[i]=-endQx[i];}else if(m==Mirror.LEFT_RIGHT){startQz[i]=-startQz[i];endQz[i]=-endQz[i];}}
            for(int p=0;p<passages[i].size();p++)passages[i].set(p,passages[i].get(p).mirror(m));
            mirrorForceDirection(i,m);
            mirrorGravityDirection(i,m);
        }
        invalidateFieldCache();
    }

    @Override public CompoundNBT getUpdateTag(){return save(new CompoundNBT());}
    @Override public void handleUpdateTag(BlockState state,CompoundNBT tag){load(state,tag);}
    @Override public SUpdateTileEntityPacket getUpdatePacket(){return new SUpdateTileEntityPacket(getBlockPos(),-1,save(new CompoundNBT()));}
    @Override public void onDataPacket(NetworkManager net,SUpdateTileEntityPacket packet){CompoundNBT tag=packet.getTag();if(tag!=null)loadClipbrush(tag);}
    @Override public AxisAlignedBB getRenderBoundingBox(){return new AxisAlignedBB(getBlockPos()).inflate(1.0E30D);}
    @Override public double getViewDistance(){return 256.0D;}

    @Override public List<BlockPos> getIndicatorPositions(BlockState blockState,World world,BlockPos pos){Set<BlockPos>u=new LinkedHashSet<>();for(int y=-1;y<=1;y++){BlockPos l=pos.offset(0,y,0);for(Direction d:Direction.Plane.HORIZONTAL){u.add(l.relative(d));u.add(l.relative(d).relative(d.getClockWise()));}}return new ArrayList<>(u);}
}
