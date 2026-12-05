package net.glacier.common.sorted.clipbrush;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.item.FallingBlockEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.item.ItemFrameEntity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.entity.item.minecart.AbstractMinecartEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.World;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.GlacierDamageSources;
import net.glacier.util.PortalResetUtil;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.portal.PortalEnd;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

/** Runtime registry and virtual collision solver for Clipbrush Zones. */
public final class ClipbrushZoneManager {
    private static final double WALL_THICKNESS = 1.0D / 16.0D;
    private static final double EPSILON = 1.0E-7D;
    private static final double PASSAGE_DIRECTION_TOLERANCE = 1.0E-5D;

    /** runtime registry keyed by controller position, not tile-entity object identity. */
    private static final Map<World, Map<BlockPos, ClipbrushZoneTileEntity>> ZONES =
            Collections.synchronizedMap(new WeakHashMap<World, Map<BlockPos, ClipbrushZoneTileEntity>>());
    private static final Map<ClipbrushZoneTileEntity, BoundaryGeometry[]> BOUNDARY_GEOMETRY =
            Collections.synchronizedMap(new WeakHashMap<ClipbrushZoneTileEntity, BoundaryGeometry[]>());
    /** Chunk-indexed client visual-light lookup; avoids scanning every Clipbrush for every rendered block. */
    private static final Map<World, Map<Long, List<LightingRef>>> LIGHTING_INDEX =
            Collections.synchronizedMap(new WeakHashMap<World, Map<Long, List<LightingRef>>>());
    private static final Map<ClipbrushZoneTileEntity, Set<Long>> LIGHTING_KEYS =
            Collections.synchronizedMap(new WeakHashMap<ClipbrushZoneTileEntity, Set<Long>>());
    public static final int NO_VISUAL_LIGHT_OVERRIDE = -2;
    public static final int DARK_VISUAL_LIGHT = -1;
    public static final int ATMOSPHERE_AIR_DRAIN = 1;
    public static final int ATMOSPHERE_SMOKE = 1 << 1;
    private static final String HAMMER_COLLISION_BYPASS_NBT = "GlacierClipbrushHammerCollisionBypass";
    /** Client-only dirty render ranges for virtual Clipbrush lighting. */
    private static final ConcurrentLinkedQueue<LightingDirtyRange> LIGHTING_DIRTY = new ConcurrentLinkedQueue<>();
    private static final ThreadLocal<Integer> ACTIVE_PORTAL_MASK = new ThreadLocal<>();

    /** Per-Entity movement claim for an Exit that is about to be crossed. */
    private static final Map<Entity, PassageMovementClaim> PASSAGE_MOVEMENT_CLAIMS =
            Collections.synchronizedMap(new WeakHashMap<Entity, PassageMovementClaim>());

    /** Arrow-like projectiles do not travel through Entity#collide; they ray-trace their own path and can therefore bypass Clipbrush virtual collisio... */
    private static final Map<AbstractArrowEntity, VirtualArrowStop> VIRTUAL_ARROW_STOPS =
            Collections.synchronizedMap(new WeakHashMap<AbstractArrowEntity, VirtualArrowStop>());
    /** Reused movement scratch list; avoids allocating six-wall arrays every player collision call. */
    private static final ThreadLocal<ArrayList<AxisAlignedBB>> WALL_SCRATCH =
            ThreadLocal.withInitial(() -> new ArrayList<>(24));

    private ClipbrushZoneManager() {
    }

    /** Logical portal-slot context supplied while PortalMod resolves a real portal shot. */
    public static void beginPortalShot(PortalEnd end) {
        ACTIVE_PORTAL_MASK.set(portalBit(end));
    }

    /** Tri-Shot Portal 3 is physically PRIMARY on a companion UUID but logically Tertiary. */
    public static void beginTertiaryPortalShot() {
        ACTIVE_PORTAL_MASK.set(ClipbrushZoneConfiguration.TERTIARY_MASK);
    }

    public static void endPortalShot() {
        ACTIVE_PORTAL_MASK.remove();
    }

    public static int activePortalMaskOr(int fallback) {
        Integer mask = ACTIVE_PORTAL_MASK.get();
        return mask == null || mask == 0 ? ClipbrushZoneConfiguration.sanitizeMask(fallback)
                : ClipbrushZoneConfiguration.sanitizeMask(mask);
    }

    private static int portalBit(PortalEnd end) {
        if (end == PortalEnd.PRIMARY) return ClipbrushZoneConfiguration.PRIMARY_MASK;
        if (end == PortalEnd.SECONDARY) return ClipbrushZoneConfiguration.SECONDARY_MASK;
        return 0;
    }

    public static void register(ClipbrushZoneTileEntity zone) {
        if (zone == null || zone.getLevel() == null) return;
        BOUNDARY_GEOMETRY.remove(zone);
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> zones = ZONES.computeIfAbsent(
                    zone.getLevel(), ignored -> new ConcurrentHashMap<>());
            ClipbrushZoneTileEntity stale = zones.put(zone.getBlockPos(), zone);
            if (stale != null && stale != zone) {
                // A reload/chunk reattach replaced the controller TileEntity. The old object must stop contributing collision immediately.
                BOUNDARY_GEOMETRY.remove(stale);
                queueLightingDirtyFor(stale);
                removeLightingIndex(stale);
            }
        }
        // Initial chunk attachment does not need to dirty a freshly-created client render region.
        // The chunk renderer will build against the already-registered lighting index.  Live edits
        // still use refreshIndexes(zone) below and invalidate the affected render range normally.
        refreshIndexes(zone, false);
    }

    public static void unregister(ClipbrushZoneTileEntity zone) {
        if (zone == null) return;
        BOUNDARY_GEOMETRY.remove(zone);
        queueLightingDirtyFor(zone);
        removeLightingIndex(zone);
        if (zone.getLevel() == null) return;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> zones = ZONES.get(zone.getLevel());
            if (zones == null) return;
            // A delayed setRemoved from a stale instance shouldn't unregister the newer live TileEntity that replaced it at the same controller.
            if (zones.get(zone.getBlockPos()) == zone) zones.remove(zone.getBlockPos());
            if (zones.isEmpty()) ZONES.remove(zone.getLevel());
        }
    }

    static void invalidateGeometry(ClipbrushZoneTileEntity zone) {
        if (zone != null) {
            BOUNDARY_GEOMETRY.remove(zone);
            refreshIndexes(zone);
        }
    }

    static void refreshIndexes(ClipbrushZoneTileEntity zone) {
        refreshIndexes(zone, true);
    }

    private static void refreshIndexes(ClipbrushZoneTileEntity zone, boolean dirtyRenderedRange) {
        if (zone == null || zone.getLevel() == null) return;
        World world = zone.getLevel();

        // LIGHTING_INDEX is a render-only acceleration structure.  Prior to v428 every server-side
        // Clipbrush expanded each light/dark boundary across its complete chunk rectangle during
        // world loading even though no server code ever reads this index.  Large mapper fields made
        // integrated-server startup pay that cost before the client then built the same index again.
        if (!world.isClientSide) return;

        if (dirtyRenderedRange) queueLightingDirtyFor(zone);
        removeLightingIndex(zone);
        Map<Long,List<LightingRef>> byChunk;
        synchronized (LIGHTING_INDEX) {
            byChunk = LIGHTING_INDEX.computeIfAbsent(world, ignored -> new ConcurrentHashMap<Long,List<LightingRef>>());
        }
        Set<Long> keys = new LinkedHashSet<>();
        for (int boundary=0; boundary<zone.getBoundaryCount(); boundary++) {
            if (!zone.hasField(boundary) || (!zone.isDarkness(boundary) && !zone.isLightingEnabled(boundary))) continue;
            AxisAlignedBB field = zone.getWorldField(boundary);
            if (field == null) continue;
            int minCX=((int)Math.floor(field.minX))>>4, maxCX=((int)Math.floor(field.maxX-1.0E-7D))>>4;
            int minCZ=((int)Math.floor(field.minZ))>>4, maxCZ=((int)Math.floor(field.maxZ-1.0E-7D))>>4;
            LightingRef ref = new LightingRef(zone,boundary,field);
            for(int cx=minCX;cx<=maxCX;cx++)for(int cz=minCZ;cz<=maxCZ;cz++){
                long key=chunkKey(cx,cz);
                byChunk.computeIfAbsent(key, ignored -> Collections.synchronizedList(new ArrayList<LightingRef>())).add(ref);
                keys.add(key);
            }
        }
        if(!keys.isEmpty()) LIGHTING_KEYS.put(zone,keys);
        if (dirtyRenderedRange) {
            for (int boundary=0; boundary<zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary) || (!zone.isDarkness(boundary) && !zone.isLightingEnabled(boundary))) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field != null) queueLightingDirty(world, field);
            }
        }
    }

    private static void removeLightingIndex(ClipbrushZoneTileEntity zone) {
        if(zone==null)return;
        Set<Long> keys=LIGHTING_KEYS.remove(zone);
        World world=zone.getLevel();
        if(keys==null||world==null)return;
        Map<Long,List<LightingRef>> byChunk=LIGHTING_INDEX.get(world);
        if(byChunk==null)return;
        for(Long key:keys){List<LightingRef> refs=byChunk.get(key);if(refs!=null){refs.removeIf(ref->ref==null||ref.zone==zone);if(refs.isEmpty())byChunk.remove(key);}}
        if(byChunk.isEmpty())LIGHTING_INDEX.remove(world);
    }

    private static long chunkKey(int x,int z){return (((long)x)&0xffffffffL)<<32 | (((long)z)&0xffffffffL);}

    /** Client-render-only light override. -2 = none, -1 = darkness, 0..15 = virtual block light. */
    public static int visualLightOverride(World world, BlockPos pos) {
        if(world==null||pos==null)return NO_VISUAL_LIGHT_OVERRIDE;
        return visualLightOverride(world,new Vector3d(pos.getX()+0.5D,pos.getY()+0.5D,pos.getZ()+0.5D));
    }

    /** Point-sampled version used by entity rendering. */
    public static int visualLightOverride(World world, Vector3d point) {
        if(world==null||point==null)return NO_VISUAL_LIGHT_OVERRIDE;
        Map<Long,List<LightingRef>> byChunk=LIGHTING_INDEX.get(world);
        if(byChunk==null)return NO_VISUAL_LIGHT_OVERRIDE;
        int cx=((int)Math.floor(point.x))>>4,cz=((int)Math.floor(point.z))>>4;
        List<LightingRef> refs=byChunk.get(chunkKey(cx,cz));
        if(refs==null||refs.isEmpty())return NO_VISUAL_LIGHT_OVERRIDE;
        int light=NO_VISUAL_LIGHT_OVERRIDE;
        synchronized(refs){for(LightingRef ref:refs){
            if(ref==null||ref.zone==null||ref.zone.isRemoved()||!ref.zone.isZoneEnabled()||!ref.zone.hasField(ref.boundary))continue;
            AxisAlignedBB field=ref.zone.getWorldField(ref.boundary);
            if(field==null||!containsWithTolerance(field,point,1.0E-4D))continue;
            if(ref.zone.isDarkness(ref.boundary))return DARK_VISUAL_LIGHT;
            if(ref.zone.isLightingEnabled(ref.boundary))light=Math.max(light,ref.zone.getLightLevel(ref.boundary));
        }}
        return light;
    }

    /** Drain client render ranges affected by visual-light changes. */
    public static List<AxisAlignedBB> drainLightingDirty(World world) {
        if (world == null || !world.isClientSide) return Collections.emptyList();
        ArrayList<AxisAlignedBB> out = new ArrayList<>();
        for (;;) {
            LightingDirtyRange dirty = LIGHTING_DIRTY.poll();
            if (dirty == null) break;
            if (dirty.world == world && dirty.bounds != null) out.add(dirty.bounds);
        }
        return out;
    }

    private static void queueLightingDirtyFor(ClipbrushZoneTileEntity zone) {
        if (zone == null || zone.getLevel() == null || !zone.getLevel().isClientSide) return;
        Set<Long> keys = LIGHTING_KEYS.get(zone);
        Map<Long,List<LightingRef>> byChunk = LIGHTING_INDEX.get(zone.getLevel());
        if (keys == null || byChunk == null) return;
        java.util.HashSet<LightingRef> seen = new java.util.HashSet<>();
        for (Long key : keys) {
            List<LightingRef> refs = byChunk.get(key);
            if (refs == null) continue;
            synchronized (refs) {
                for (LightingRef ref : refs) {
                    if (ref != null && ref.zone == zone && seen.add(ref) && ref.bounds != null) {
                        queueLightingDirty(zone.getLevel(), ref.bounds);
                    }
                }
            }
        }
    }

    private static void queueLightingDirty(World world, AxisAlignedBB bounds) {
        if (world == null || !world.isClientSide || bounds == null) return;
        LIGHTING_DIRTY.add(new LightingDirtyRange(world, bounds));
    }

    /** Drop every runtime/collision reference owned by a world being detached. */
    static void clearWorld(World world) {
        if (world == null) return;
        Map<BlockPos, ClipbrushZoneTileEntity> removed;
        synchronized (ZONES) {
            removed = ZONES.remove(world);
        }
        if (removed != null && !removed.isEmpty()) {
            for (ClipbrushZoneTileEntity zone : removed.values()) {
                if (zone != null) BOUNDARY_GEOMETRY.remove(zone);
            }
            removed.clear();
        }
        LIGHTING_INDEX.remove(world);
        synchronized (LIGHTING_KEYS) { LIGHTING_KEYS.entrySet().removeIf(e -> e.getKey()==null || e.getKey().getLevel()==world); }
        if (world.isClientSide) LIGHTING_DIRTY.removeIf(dirty -> dirty == null || dirty.world == world);
        synchronized (VIRTUAL_ARROW_STOPS) {
            VIRTUAL_ARROW_STOPS.entrySet().removeIf(entry ->
                    entry.getKey() == null || entry.getKey().level == world);
        }
    }

    public static Vector3d clipMovement(Entity entity, Vector3d requested) {
        return clipMovementInternal(entity, requested, true);
    }

    /** Returns the combined atmospheric effects for all active Clipbrush boundaries intersecting this player. */
    /** True while a LivingEntity overlaps any active Clipbrush boundary configured to suppress air drag. */
    public static boolean removesAirResistance(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.level == null || entity.isSpectator()) return false;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(entity.level);
        if (zones == null || zones.isEmpty()) return false;
        AxisAlignedBB box = entity.getBoundingBox();
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary) || !zone.removesAirResistance(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field != null && field.intersects(box)) return true;
            }
        }
        return false;
    }

    /** Portal-gun lock effects contributed by the active Clipbrush boundaries touching this player. */
    public static PortalGunZoneState portalGunZoneState(PlayerEntity player) {
        PortalGunZoneState result = new PortalGunZoneState();
        if (player == null || player.level == null || player.isSpectator()) return result;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(player.level);
        if (zones == null || zones.isEmpty()) return result;
        AxisAlignedBB box = player.getBoundingBox();
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary)) continue;
                int mode = zone.getPortalGunLockMode(boundary);
                if (mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_NONE) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !field.intersects(box)) continue;
                int lockMask = ClipbrushZoneConfiguration.sanitizeMask(zone.getPortalGunLockMask(boundary));
                int unlockMask = ClipbrushZoneConfiguration.sanitizeMask(zone.getPortalGunUnlockMask(boundary)) & ~lockMask;
                if (mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_INSIDE) {
                    result.insideLockMask |= lockMask;
                } else if (mode == ClipbrushZoneConfiguration.PORTAL_GUN_LOCK_MODE_PERSISTENT
                        && (lockMask != 0 || unlockMask != 0)) {
                    long id = zone.getBlockPos().asLong() ^ (0x9E3779B97F4A7C15L * (boundary + 1L));
                    result.persistentRules.add(new PortalGunPersistentRule(id, lockMask, unlockMask));
                }
            }
        }
        result.insideLockMask = ClipbrushZoneConfiguration.sanitizeMask(result.insideLockMask);
        result.persistentRules.sort((a, b) -> Long.compare(a.id, b.id));
        return result;
    }

    public static final class PortalGunZoneState {
        public int insideLockMask;
        public final List<PortalGunPersistentRule> persistentRules = new ArrayList<>();
    }

    public static final class PortalGunPersistentRule {
        public final long id;
        public final int lockMask;
        public final int unlockMask;
        PortalGunPersistentRule(long id, int lockMask, int unlockMask) {
            this.id = id;
            this.lockMask = ClipbrushZoneConfiguration.sanitizeMask(lockMask);
            this.unlockMask = ClipbrushZoneConfiguration.sanitizeMask(unlockMask) & ~this.lockMask;
        }
    }

    /**
     * Gravity Mod field-style settings for this player. Direction and strength are independent;
     * when overlapping zones disagree, the nearest containing boundary wins for that setting.
     */
    public static GravityZoneSettings gravityZoneSettings(PlayerEntity player) {
        GravityZoneSettings result = new GravityZoneSettings();
        if (player == null || player.level == null || player.isSpectator()) return result;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(player.level);
        if (zones == null || zones.isEmpty()) return result;
        AxisAlignedBB box = player.getBoundingBox();
        Vector3d center = box.getCenter();
        double bestDirectionDistance = Double.POSITIVE_INFINITY;
        double bestStrengthDistance = Double.POSITIVE_INFINITY;
        long bestDirectionId = Long.MAX_VALUE;
        long bestStrengthId = Long.MAX_VALUE;
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary)
                        || zone.getGravityBoundaryMode(boundary) != ClipbrushZoneConfiguration.BOUNDARY_INSIDE) continue;
                boolean directionEnabled = zone.changesGravityDirection(boundary);
                boolean strengthEnabled = zone.changesGravityStrength(boundary);
                if (!directionEnabled && !strengthEnabled) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !field.intersects(box)) continue;
                Vector3d fieldCenter = field.getCenter();
                double dx = center.x - fieldCenter.x;
                double dy = center.y - fieldCenter.y;
                double dz = center.z - fieldCenter.z;
                double distance = dx * dx + dy * dy + dz * dz;
                long id = zone.getBlockPos().asLong() ^ (0xC2B2AE3D27D4EB4FL * (boundary + 1L));
                if (directionEnabled && (distance < bestDirectionDistance
                        || (Double.compare(distance, bestDirectionDistance) == 0 && id < bestDirectionId))) {
                    bestDirectionDistance = distance;
                    bestDirectionId = id;
                    result.directionEnabled = true;
                    result.direction = zone.getGravityDirection(boundary);
                }
                if (strengthEnabled && (distance < bestStrengthDistance
                        || (Double.compare(distance, bestStrengthDistance) == 0 && id < bestStrengthId))) {
                    bestStrengthDistance = distance;
                    bestStrengthId = id;
                    result.strengthEnabled = true;
                    result.strength = zone.getGravityStrength(boundary);
                }
            }
        }
        return result;
    }

    /** Entry-triggered gravity latches, distinct from the continuous Inside Only overrides. */
    public static List<GravityLatchRule> gravityLatchRules(PlayerEntity player) {
        List<GravityLatchRule> out = new ArrayList<>();
        if (player == null || player.level == null || player.isSpectator()) return out;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(player.level);
        if (zones == null || zones.isEmpty()) return out;
        AxisAlignedBB box = player.getBoundingBox();
        for (ClipbrushZoneTileEntity zone : zones) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary)) continue;
                int mode = zone.getGravityBoundaryMode(boundary);
                if (mode == ClipbrushZoneConfiguration.BOUNDARY_INSIDE) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !field.intersects(box)) continue;
                long id = zone.getBlockPos().asLong() ^ (0xA24BAED4963EE407L * (boundary + 1L));
                out.add(new GravityLatchRule(id, mode,
                        zone.changesGravityDirection(boundary), zone.getGravityDirection(boundary),
                        zone.changesGravityStrength(boundary), zone.getGravityStrength(boundary)));
            }
        }
        out.sort((a,b) -> Long.compare(a.id,b.id));
        return out;
    }

    public static final class GravityLatchRule {
        public final long id;
        public final int mode;
        public final boolean directionEnabled, strengthEnabled;
        public final Direction direction;
        public final double strength;
        GravityLatchRule(long id, int mode, boolean directionEnabled, Direction direction,
                         boolean strengthEnabled, double strength) {
            this.id=id; this.mode=mode; this.directionEnabled=directionEnabled;
            this.direction=direction; this.strengthEnabled=strengthEnabled; this.strength=strength;
        }
    }

    public static final class GravityZoneSettings {
        public boolean directionEnabled;
        public Direction direction = Direction.DOWN;
        public boolean strengthEnabled;
        public double strength = 1.0D;
    }

    public static int atmosphereFlags(PlayerEntity player) {
        if (player == null || player.level == null || player.isSpectator()) return 0;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(player.level);
        if (zones == null || zones.isEmpty()) return 0;

        int flags = 0;
        AxisAlignedBB playerBox = player.getBoundingBox();
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary)) continue;
                boolean air = zone.isAirDrainEnabled(boundary);
                boolean smoke = zone.isSmokeEnabled(boundary);
                if (!air && !smoke) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !field.intersects(playerBox)) continue;
                if (air) flags |= ATMOSPHERE_AIR_DRAIN;
                if (smoke) flags |= ATMOSPHERE_SMOKE;
                if (flags == (ATMOSPHERE_AIR_DRAIN | ATMOSPHERE_SMOKE)) return flags;
            }
        }
        return flags;
    }

    public static final class FogSettings {
        public final long key;
        public final int color;
        /** Mapper-facing distance control. Higher values pull the fog closer to the camera. */
        public final double distance;
        /** Mapper-facing strength control. Higher values obscure more of the scene. */
        public final double strength;
        public final boolean fade;
        public final double fadeMin;
        public final double fadeMax;
        public final double speedMin;
        public final double speedMax;
        public final boolean transition;
        public final double fadeInTime;
        public final double fadeOutTime;

        FogSettings(long key, int color, double distance, double strength, boolean fade,
                    double fadeMin, double fadeMax, double speedMin, double speedMax,
                    boolean transition, double fadeInTime, double fadeOutTime) {
            this.key = key; this.color = color; this.distance = distance; this.strength = strength;
            this.fade = fade; this.fadeMin = fadeMin; this.fadeMax = fadeMax;
            this.speedMin = speedMin; this.speedMax = speedMax;
            this.transition = transition; this.fadeInTime = fadeInTime; this.fadeOutTime = fadeOutTime;
        }
    }

    /** Returns the strongest active fog boundary containing the camera/sample point. */
    public static FogSettings fogAt(World world, Vector3d point) {
        if (world == null || point == null) return null;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(world);
        if (zones == null || zones.isEmpty()) return null;
        FogSettings best = null;
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.isSmokeEnabled(boundary)
                        || zone.getFogBoundaryMode(boundary) == ClipbrushZoneConfiguration.BOUNDARY_CLEAR) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !containsWithTolerance(field, point, 1.0E-5D)) continue;
                double distance = zone.getSmokeDensity(boundary);
                if (best == null || distance > best.distance) {
                    long key = zone.getBlockPos().asLong() ^ (0x9E3779B97F4A7C15L * (boundary + 1L));
                    double strength = 100.0D - zone.getSmokeVisibility(boundary);
                    best = new FogSettings(key, zone.getSmokeColor(boundary), distance, strength,
                            zone.isSmokeFadeEnabled(boundary), zone.getSmokeFadeMin(boundary), zone.getSmokeFadeMax(boundary),
                            zone.getSmokeFadeSpeedMin(boundary), zone.getSmokeFadeSpeedMax(boundary),
                            zone.isSmokeTransitionEnabled(boundary), zone.getSmokeFadeInTime(boundary), zone.getSmokeFadeOutTime(boundary));
                }
            }
        }
        return best;
    }

    /** Camera-scoped entry triggers; Clear Fog zones work even with their own fog off. */
    public static List<FogLatchRule> fogLatchRulesAt(World world, Vector3d point) {
        List<FogLatchRule> out = new ArrayList<>();
        if (world == null || point == null) return out;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(world);
        if (zones == null || zones.isEmpty()) return out;
        for (ClipbrushZoneTileEntity zone : zones) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled()) continue;
            for (int boundary=0; boundary<zone.getBoundaryCount(); boundary++) {
                if (!zone.hasField(boundary) || !zone.isBoundaryEnabled(boundary)) continue;
                int mode = zone.getFogBoundaryMode(boundary);
                if (mode == ClipbrushZoneConfiguration.BOUNDARY_INSIDE) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !containsWithTolerance(field, point, 1.0E-5D)) continue;
                long id = zone.getBlockPos().asLong() ^ (0xB492B66FBE98F273L * (boundary + 1L));
                FogSettings fog = null;
                if (mode == ClipbrushZoneConfiguration.BOUNDARY_KEEP && zone.isSmokeEnabled(boundary)) {
                    fog = new FogSettings(zone.getBlockPos().asLong()
                            ^ (0x9E3779B97F4A7C15L * (boundary + 1L)),
                            zone.getSmokeColor(boundary), zone.getSmokeDensity(boundary),
                            100.0D-zone.getSmokeVisibility(boundary), zone.isSmokeFadeEnabled(boundary),
                            zone.getSmokeFadeMin(boundary), zone.getSmokeFadeMax(boundary),
                            zone.getSmokeFadeSpeedMin(boundary), zone.getSmokeFadeSpeedMax(boundary),
                            zone.isSmokeTransitionEnabled(boundary), zone.getSmokeFadeInTime(boundary),
                            zone.getSmokeFadeOutTime(boundary));
                }
                out.add(new FogLatchRule(id, mode, fog));
            }
        }
        out.sort((a,b) -> Long.compare(a.id,b.id));
        return out;
    }

    public static final class FogLatchRule {
        public final long id;
        public final int mode;
        public final FogSettings fog;
        FogLatchRule(long id, int mode, FogSettings fog) {
            this.id=id; this.mode=mode; this.fog=fog;
        }
    }

    /** Compatibility helper retained for older client code. */
    public static boolean smokeAt(World world, Vector3d point) { return fogAt(world, point) != null; }

    /** True while the player's eye/camera is physically inside any currently-active Clipbrush volume. */
    public static boolean isInsideActiveBoundary(PlayerEntity player) {
        if (player == null || player.level == null || player.isSpectator()) return false;
        Vector3d eye = player.getEyePosition(1.0F);
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(player.level);
        if (zones == null || zones.isEmpty()) return false;
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.isBoundaryEnabled(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field != null && containsWithTolerance(field, eye, 1.0E-5D)) return true;
            }
        }
        return false;
    }

    /** Underwater Clipbrush volumes act as breathable spaces unless Air Drain was deliberately enabled. */
    public static boolean isBreathableUnderwater(PlayerEntity player) {
        return player != null && player.isUnderWater() && isInsideActiveBoundary(player)
                && (atmosphereFlags(player) & ATMOSPHERE_AIR_DRAIN) == 0;
    }

    /** Temporary mapper-only collision bypass. It is never stored on a Clipbrush boundary. */
    public static boolean isHammerCollisionBypassed(PlayerEntity player) {
        return player != null && player.getPersistentData().getBoolean(HAMMER_COLLISION_BYPASS_NBT);
    }

    public static void setHammerCollisionBypass(PlayerEntity player, boolean bypass) {
        if (player == null) return;
        if (bypass) player.getPersistentData().putBoolean(HAMMER_COLLISION_BYPASS_NBT, true);
        else player.getPersistentData().remove(HAMMER_COLLISION_BYPASS_NBT);
        PASSAGE_MOVEMENT_CLAIMS.remove(player);
    }

    /** Ray target used by the Hammer's temporary collision toggle. */
    public static BoundarySelectionHit editableBoundaryHit(World world, Vector3d from, Vector3d to) {
        if (world == null || from == null || to == null) return null;
        Collection<ClipbrushZoneTileEntity> zones = zonesFor(world);
        if (zones == null || zones.isEmpty()) return null;
        PortalBoundaryHit best = null;
        for (ClipbrushZoneTileEntity zone : new ArrayList<>(zones)) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.isBoundaryEnabled(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                PortalBoundaryHit hit = rayBoundaryHit(zone, boundary, from, to, field);
                if (hit != null && (best == null || hit.t < best.t)) best = hit;
            }
        }
        return best == null ? null : new BoundarySelectionHit(best.location, best.face);
    }

    public static final class BoundarySelectionHit {
        public final Vector3d location;
        public final Direction face;
        private BoundarySelectionHit(Vector3d location, Direction face) {
            this.location = location;
            this.face = face;
        }
    }

    /** Server-side filtered Force volume. */
    static void applyServerForces(ClipbrushZoneTileEntity zone) {
        if(zone==null||zone.getLevel()==null||zone.getLevel().isClientSide||!zone.isZoneEnabled())return;
        World world=zone.getLevel();
        for(int boundary=0;boundary<zone.getBoundaryCount();boundary++){
            if(!zone.isForceEnabled(boundary))continue;
            final int boundaryIndex=boundary;
            AxisAlignedBB field=zone.getWorldField(boundaryIndex);
            if(field==null)continue;
            List<Entity> entities=world.getEntities((Entity)null,field,e->e!=null&&!e.removed&&forceAffects(zone,boundaryIndex,e));
            for(Entity entity:entities)applyForceFromBoundary(zone,boundaryIndex,entity);
        }
    }

    /** Client prediction for the local-player category so player Force stays responsive without double-predicting other entities. */
    public static void applyClientForces(PlayerEntity player) {
        if(player==null||player.level==null||!player.level.isClientSide||player.isSpectator())return;
        Collection<ClipbrushZoneTileEntity> zones=zonesFor(player.level);
        if(zones==null)return;
        for(ClipbrushZoneTileEntity zone:new ArrayList<>(zones)){
            if(zone==null||zone.isRemoved()||!zone.isZoneEnabled())continue;
            for(int boundary=0;boundary<zone.getBoundaryCount();boundary++){
                if(zone.isForceEnabled(boundary)&&zone.forceAffectsPlayers(boundary))
                    applyForceFromBoundary(zone,boundary,player);
            }
        }
    }

    private static void applyForceFromBoundary(ClipbrushZoneTileEntity zone,int boundary,Entity entity){
        if(zone==null||entity==null||zone.isRemoved()||!zone.isForceEnabled(boundary)||entity.removed)return;
        if(entity instanceof PlayerEntity&&((PlayerEntity)entity).isSpectator())return;
        AxisAlignedBB field=zone.getWorldField(boundary);
        if(field==null||!field.intersects(entity.getBoundingBox())||!forceAffects(zone,boundary,entity))return;
        double strength=zone.getForceStrength(boundary);
        if(strength<=0.0D)return;

        Vector3d velocity=entity.getDeltaMovement();
        Vector3d push;
        if(zone.isForceAllDirections(boundary)){
            Direction d=allDirectionRepulsionDirection(field,entity.getBoundingBox(),velocity);
            if(d==null)return;
            push=new Vector3d(d.getStepX()*strength,d.getStepY()*strength,d.getStepZ()*strength);
        }else{
            Direction d=zone.getForceDirection(boundary);
            push=new Vector3d(d.getStepX()*strength,d.getStepY()*strength,d.getStepZ()*strength);
        }

        entity.setDeltaMovement(velocity.add(push));
        entity.hasImpulse=true;
        entity.hurtMarked=true;
    }

    private static boolean forceAffects(ClipbrushZoneTileEntity zone,int boundary,Entity entity){
        if(entity instanceof PlayerEntity)return zone.forceAffectsPlayers(boundary);
        if(entity instanceof Cube)return zone.forceAffectsCubes(boundary);
        if(entity instanceof MobEntity)return zone.forceAffectsMobs(boundary);
        if(entity instanceof TestElementEntity)return zone.forceAffectsTestElements(boundary);
        if(entity instanceof ItemEntity)return zone.forceAffectsItems(boundary);
        if(entity instanceof ProjectileEntity)return zone.forceAffectsProjectiles(boundary);
        if(entity instanceof BoatEntity||entity instanceof AbstractMinecartEntity)return zone.forceAffectsVehicles(boundary);
        return zone.forceAffectsMiscEntities(boundary);
    }

    /** Resolve the repulsion direction for Force -> All Directions. */
    private static Direction allDirectionRepulsionDirection(AxisAlignedBB field, AxisAlignedBB current,
                                                            Vector3d velocity) {
        if(field==null||current==null||velocity==null||velocity.lengthSqr()<=1.0E-10D)return null;

        AxisAlignedBB previous=current.move(-velocity.x,-velocity.y,-velocity.z);

        // If the previous box was not fully inside, prefer the actual entry face.
        if(!fullyInside(field,previous)){
            Direction entered=forceEntryFace(previous,velocity,field);
            if(entered!=null)return entered;
        }

        // Once inside (or if no unambiguous entry face can be recovered), repel against the dominant movement axis.
        double ax=Math.abs(velocity.x),ay=Math.abs(velocity.y),az=Math.abs(velocity.z);
        if(ax>=ay&&ax>=az&&ax>1.0E-5D)return velocity.x>0.0D?Direction.WEST:Direction.EAST;
        if(ay>=ax&&ay>=az&&ay>1.0E-5D)return velocity.y>0.0D?Direction.DOWN:Direction.UP;
        if(az>1.0E-5D)return velocity.z>0.0D?Direction.NORTH:Direction.SOUTH;
        return null;
    }

    /** Earliest entry face for Force -> All Directions, with velocity magnitude as a corner tie-breaker. */
    private static Direction forceEntryFace(AxisAlignedBB start, Vector3d move, AxisAlignedBB field) {
        Direction best=null;
        double bestT=Double.POSITIVE_INFINITY;
        double bestSpeed=-1.0D;
        final double tolerance=WALL_THICKNESS+1.0E-5D;

        if(move.x>EPSILON){
            double raw=(field.minX-start.maxX)/move.x;
            if(validSweepFace(start,move,field,raw,Direction.WEST,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.x);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.WEST;bestT=t;bestSpeed=speed;}
            }
        }else if(move.x<-EPSILON){
            double raw=(field.maxX-start.minX)/move.x;
            if(validSweepFace(start,move,field,raw,Direction.EAST,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.x);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.EAST;bestT=t;bestSpeed=speed;}
            }
        }
        if(move.y>EPSILON){
            double raw=(field.minY-start.maxY)/move.y;
            if(validSweepFace(start,move,field,raw,Direction.DOWN,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.y);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.DOWN;bestT=t;bestSpeed=speed;}
            }
        }else if(move.y<-EPSILON){
            double raw=(field.maxY-start.minY)/move.y;
            if(validSweepFace(start,move,field,raw,Direction.UP,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.y);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.UP;bestT=t;bestSpeed=speed;}
            }
        }
        if(move.z>EPSILON){
            double raw=(field.minZ-start.maxZ)/move.z;
            if(validSweepFace(start,move,field,raw,Direction.NORTH,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.z);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.NORTH;bestT=t;bestSpeed=speed;}
            }
        }else if(move.z<-EPSILON){
            double raw=(field.maxZ-start.minZ)/move.z;
            if(validSweepFace(start,move,field,raw,Direction.SOUTH,tolerance)){
                double t=Math.max(0.0D,raw),speed=Math.abs(move.z);
                if(t<bestT-EPSILON||(Math.abs(t-bestT)<=EPSILON&&speed>bestSpeed)){best=Direction.SOUTH;bestT=t;bestSpeed=speed;}
            }
        }
        return best;
    }

    /** Pre-claim an inside -> outside Exit before Entity#collide resolves movement. */
    public static void beginPassageMovement(Entity entity, Vector3d requested) {
        if (entity == null) return;
        if (entity instanceof PlayerEntity && isHammerCollisionBypassed((PlayerEntity)entity)) {
            PASSAGE_MOVEMENT_CLAIMS.remove(entity);
            return;
        }
        PassageMovementClaim existing = PASSAGE_MOVEMENT_CLAIMS.get(entity);
        if (existing != null && passageClaimStillOwnsCrossing(entity, requested, existing)) {
            return;
        }
        PASSAGE_MOVEMENT_CLAIMS.remove(entity);
        if (requested == null || requested.lengthSqr() <= EPSILON * EPSILON
                || entity.level == null || entity.isSpectator()) return;

        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(entity.level);
            if (current == null || current.isEmpty()) return;
            loaded = new ArrayList<>(current.values());
        }

        AxisAlignedBB start = entity.getBoundingBox();
        PassageMovementClaim best = null;
        double bestT = Double.POSITIVE_INFINITY;
        final double tolerance = WALL_THICKNESS + 1.0E-5D;

        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!affects(zone, boundary, entity)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;

                List<ClipbrushPassage> passages = zone.getPassages(boundary);
                if (passages == null || passages.isEmpty()) continue;

                // The ordinary case: the entity starts in the volume and this requested move reaches one shell face.
                Vector3d center = start.getCenter();
                boolean centerInside = center.x > field.minX - EPSILON && center.x < field.maxX + EPSILON
                        && center.y > field.minY - EPSILON && center.y < field.maxY + EPSILON
                        && center.z > field.minZ - EPSILON && center.z < field.maxZ + EPSILON;
                if (centerInside) {
                    Direction face = sweptBoundaryFace(start, requested, field, true);
                    if (face != null) {
                        double t = boundarySweepTime(start, requested, field, face);
                        ClipbrushPassage exit = exitAtSweep(passages, zone, boundary, start, requested, face, t);
                        if (exit != null && t < bestT) {
                            bestT = t;
                            best = new PassageMovementClaim(zone, boundary, exit);
                        }
                    }
                }

                // If the player's centre already crossed on the previous tick but the trailing edge is still inside the shell.
                for (ClipbrushPassage passage : passages) {
                    if (passage == null || passage.getType() != ClipbrushPassage.Type.EXIT) continue;
                    Direction face = passage.getFace();
                    double outward = requested.x * face.getStepX()
                            + requested.y * face.getStepY() + requested.z * face.getStepZ();
                    if (outward <= EPSILON) continue;
                    AxisAlignedBB hole = passage.getWorldPatch(zone, boundary);
                    if (hole == null
                            || !boxStraddlesPassagePlane(start, hole, face, tolerance)
                            || !boxOverlapsPassageTangents(start, hole, face, 1.0E-4D)) continue;
                    if (0.0D < bestT) {
                        bestT = 0.0D;
                        best = new PassageMovementClaim(zone, boundary, passage);
                    }
                }
            }
        }

        if (best != null) PASSAGE_MOVEMENT_CLAIMS.put(entity, best);
    }

    /** Keep an Exit claimed until the body's trailing edge has actually cleared its plane. */
    public static void endPassageMovement(Entity entity) {
        if (entity == null) return;
        PassageMovementClaim claim = PASSAGE_MOVEMENT_CLAIMS.get(entity);
        if (claim == null || !passageClaimStillStraddles(entity, claim)) {
            PASSAGE_MOVEMENT_CLAIMS.remove(entity);
        }
    }

    private static boolean passageClaimStillOwnsCrossing(Entity entity, Vector3d requested,
                                                          PassageMovementClaim claim) {
        if (entity == null || claim == null || requested == null || entity.level == null
                || entity.isSpectator() || claim.zone == null || claim.zone.isRemoved()
                || claim.zone.getLevel() != entity.level || claim.passage == null
                || claim.passage.getType() != ClipbrushPassage.Type.EXIT) {
            return false;
        }
        Direction face = claim.face;
        double outward = requested.x * face.getStepX()
                + requested.y * face.getStepY() + requested.z * face.getStepZ();
        if (outward < -PASSAGE_DIRECTION_TOLERANCE) return false;
        return passageClaimStillStraddles(entity, claim);
    }

    private static boolean passageClaimStillStraddles(Entity entity, PassageMovementClaim claim) {
        if (entity == null || claim == null || claim.zone == null || claim.passage == null
                || entity.level == null || claim.zone.isRemoved() || claim.zone.getLevel() != entity.level
                || claim.boundary < 0 || claim.boundary >= claim.zone.getBoundaryCount()) {
            return false;
        }
        AxisAlignedBB hole = claim.passage.getWorldPatch(claim.zone, claim.boundary);
        if (hole == null) return false;
        AxisAlignedBB box = entity.getBoundingBox();
        final double planeTolerance = WALL_THICKNESS + 1.0E-4D;
        return boxStraddlesPassagePlane(box, hole, claim.face, planeTolerance)
                && boxOverlapsPassageTangents(box, hole, claim.face, 1.0E-4D);
    }

    private static ClipbrushPassage exitAtSweep(List<ClipbrushPassage> passages, ClipbrushZoneTileEntity zone,
                                                   int boundary, AxisAlignedBB start, Vector3d movement,
                                                   Direction face, double rawT) {
        if (passages == null || zone == null || start == null || movement == null || face == null) return null;
        double outward = movement.x * face.getStepX() + movement.y * face.getStepY() + movement.z * face.getStepZ();
        if (outward <= EPSILON || Double.isInfinite(rawT) || Double.isNaN(rawT) || rawT > 1.0D + WALL_THICKNESS) return null;
        double t = Math.max(0.0D, Math.min(1.0D, rawT));
        AxisAlignedBB at = start.move(movement.x * t, movement.y * t, movement.z * t);
        for (ClipbrushPassage passage : passages) {
            if (passage == null || passage.getType() != ClipbrushPassage.Type.EXIT || passage.getFace() != face) continue;
            AxisAlignedBB hole = passage.getWorldPatch(zone, boundary);
            if (hole != null && boxOverlapsPassageTangents(at, hole, face, 1.0E-4D)) return passage;
        }
        return null;
    }

    private static double boundarySweepTime(AxisAlignedBB start, Vector3d move, AxisAlignedBB field, Direction face) {
        if (start == null || move == null || field == null || face == null) return Double.POSITIVE_INFINITY;
        switch (face) {
            case EAST:  return Math.max(0.0D, sweepT(field.maxX - start.maxX, move.x));
            case WEST:  return Math.max(0.0D, sweepT(field.minX - start.minX, move.x));
            case UP:    return Math.max(0.0D, sweepT(field.maxY - start.maxY, move.y));
            case DOWN:  return Math.max(0.0D, sweepT(field.minY - start.minY, move.y));
            case SOUTH: return Math.max(0.0D, sweepT(field.maxZ - start.maxZ, move.z));
            case NORTH: return Math.max(0.0D, sweepT(field.minZ - start.minZ, move.z));
            default: return Double.POSITIVE_INFINITY;
        }
    }

    private static PassageMovementClaim passageMovementClaim(Entity entity, ClipbrushZoneTileEntity zone, int boundary) {
        if (entity == null || zone == null) return null;
        PassageMovementClaim claim = PASSAGE_MOVEMENT_CLAIMS.get(entity);
        return claim != null && claim.zone == zone && claim.boundary == boundary ? claim : null;
    }

    /** Supplies virtual Clipbrush collision walls to Gravity Mod's native alternate-gravity Entity#collide implementation. */
    public static Stream<VoxelShape> gravityCollisionShapes(Entity entity, Vector3d requested) {
        if (entity == null || requested == null || entity.level == null || entity.isSpectator()) {
            return Stream.empty();
        }

        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(entity.level);
            if (current == null || current.isEmpty()) return Stream.empty();
            // Copy the live values because the returned stream may be consumed after this synchronized section exits.
            loaded = new ArrayList<>(current.values());
        }

        AxisAlignedBB start = entity.getBoundingBox();
        AxisAlignedBB swept = start.expandTowards(requested.x, requested.y, requested.z)
                .inflate(WALL_THICKNESS);
        ArrayList<VoxelShape> shapes = new ArrayList<>();

        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!affects(zone, boundary, entity)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                BoundaryGeometry geometry = geometry(zone, boundary, field);
                if (!geometry.broadphase.intersects(swept)) continue;

                List<AxisAlignedBB> collision = collisionWalls(entity,zone,boundary,geometry,start,requested);
                for (AxisAlignedBB box : collision) {
                    shapes.add(VoxelShapes.create(box));
                }
            }
        }

        return shapes.stream();
    }

    /** Repairs Gravity Mod direction-change pivots against Clipbrush walls. */
    public static void resolveGravityChangeCollision(Entity entity, AxisAlignedBB oldBox) {
        if (!(entity instanceof PlayerEntity) || entity.level == null || oldBox == null
                || entity.isSpectator() || isHammerCollisionBypassed((PlayerEntity)entity)) {
            return;
        }

        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(entity.level);
            if (current == null || current.isEmpty()) return;
            loaded = new ArrayList<>(current.values());
        }

        AxisAlignedBB currentBox = entity.getBoundingBox();
        Vector3d totalCorrection = Vector3d.ZERO;
        final double pad = 1.0E-5D;

        // A gravity pivot can overlap more than one face at a corner. Resolve a handful of times so each correction is evaluated against the updated box.
        for (int iteration = 0; iteration < 8; iteration++) {
            Vector3d best = null;
            double bestLength = Double.POSITIVE_INFINITY;

            for (ClipbrushZoneTileEntity zone : loaded) {
                if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
                for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                    if (!zone.blocksPlayers(boundary)) continue;
                    AxisAlignedBB field = zone.getWorldField(boundary);
                    if (field == null) continue;
                    BoundaryGeometry geometry = geometry(zone, boundary, field);
                    boolean solid = zone.isSolidVolume(boundary);
                    List<AxisAlignedBB> collision = collisionWalls(entity,zone,boundary,geometry,oldBox,Vector3d.ZERO);

                    for (AxisAlignedBB wall : collision) {
                        if (!currentBox.intersects(wall)) continue;
                        Vector3d correction = separationPreservingOldSide(
                                oldBox, currentBox, wall, solid, pad);
                        if (correction == null || correction.lengthSqr() <= EPSILON * EPSILON) continue;
                        double length = correction.lengthSqr();
                        if (length < bestLength) {
                            best = correction;
                            bestLength = length;
                        }
                    }
                }
            }

            if (best == null) break;
            totalCorrection = totalCorrection.add(best);
            currentBox = currentBox.move(best);
        }

        if (totalCorrection.lengthSqr() <= EPSILON * EPSILON) return;
        Vector3d target = entity.position().add(totalCorrection);
        entity.setPos(target.x, target.y, target.z);
        entity.hasImpulse = true;
    }

    private static Vector3d separationPreservingOldSide(AxisAlignedBB oldBox,
                                                         AxisAlignedBB currentBox,
                                                         AxisAlignedBB obstacle,
                                                         boolean solidVolume,
                                                         double pad) {
        if (!currentBox.intersects(obstacle)) return Vector3d.ZERO;

        // A solid volume has no thin face axis. Prefer an axis on which the old player box was outside the volume so gravity changes cannot swap sides.
        if (solidVolume) {
            if (oldBox.maxX <= obstacle.minX + WALL_THICKNESS)
                return new Vector3d(obstacle.minX - currentBox.maxX - pad, 0, 0);
            if (oldBox.minX >= obstacle.maxX - WALL_THICKNESS)
                return new Vector3d(obstacle.maxX - currentBox.minX + pad, 0, 0);
            if (oldBox.maxY <= obstacle.minY + WALL_THICKNESS)
                return new Vector3d(0, obstacle.minY - currentBox.maxY - pad, 0);
            if (oldBox.minY >= obstacle.maxY - WALL_THICKNESS)
                return new Vector3d(0, obstacle.maxY - currentBox.minY + pad, 0);
            if (oldBox.maxZ <= obstacle.minZ + WALL_THICKNESS)
                return new Vector3d(0, 0, obstacle.minZ - currentBox.maxZ - pad);
            if (oldBox.minZ >= obstacle.maxZ - WALL_THICKNESS)
                return new Vector3d(0, 0, obstacle.maxZ - currentBox.minZ + pad);
            return minimalSolidSeparation(currentBox, obstacle);
        }

        // Shell walls have one thin dimension. That dimension is the face normal; always restore the side occupied before the pivot.
        double sx = obstacle.getXsize();
        double sy = obstacle.getYsize();
        double sz = obstacle.getZsize();
        Vector3d oldCenter = oldBox.getCenter();
        Vector3d wallCenter = obstacle.getCenter();

        if (sx <= sy && sx <= sz) {
            return oldCenter.x <= wallCenter.x
                    ? new Vector3d(obstacle.minX - currentBox.maxX - pad, 0, 0)
                    : new Vector3d(obstacle.maxX - currentBox.minX + pad, 0, 0);
        }
        if (sy <= sx && sy <= sz) {
            return oldCenter.y <= wallCenter.y
                    ? new Vector3d(0, obstacle.minY - currentBox.maxY - pad, 0)
                    : new Vector3d(0, obstacle.maxY - currentBox.minY + pad, 0);
        }
        return oldCenter.z <= wallCenter.z
                ? new Vector3d(0, 0, obstacle.minZ - currentBox.maxZ - pad)
                : new Vector3d(0, 0, obstacle.maxZ - currentBox.minZ + pad);
    }

    /** Collision-only preflight used by PortalEntity before it performs its expensive recursive portal traversal. */
    public static Vector3d clipPortalTraversal(Entity entity, Vector3d requested) {
        if (!(entity instanceof PlayerEntity) || requested == null || entity.level == null
                || entity.isSpectator() || isHammerCollisionBypassed((PlayerEntity)entity)
                || requested.lengthSqr() <= EPSILON * EPSILON) {
            return requested;
        }

        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(entity.level);
            if (current == null || current.isEmpty()) return requested;
            loaded = current.values();
        }

        AxisAlignedBB start = entity.getBoundingBox();
        AxisAlignedBB swept = start.expandTowards(requested.x, requested.y, requested.z).inflate(WALL_THICKNESS);
        ArrayList<AxisAlignedBB> walls = WALL_SCRATCH.get();
        walls.clear();
        try {
            // This hot path only answers one question: can this player physically reach PortalMod's already-discovered candidate portal?
            for (ClipbrushZoneTileEntity zone : loaded) {
                if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
                for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                    if (!zone.blocksPlayers(boundary)) continue;
                    AxisAlignedBB field = zone.getWorldField(boundary);
                    if (field == null) continue;
                    BoundaryGeometry geometry = geometry(zone, boundary, field);
                    if (!geometry.broadphase.intersects(swept)) continue;
                    walls.addAll(collisionWalls(entity,zone,boundary,geometry,start,requested));
                }
            }

            if (walls.isEmpty()) return requested;
            double dy = clipAxis(start, walls, requested.y, Direction.Axis.Y);
            AxisAlignedBB afterY = start.move(0.0D, dy, 0.0D);
            double dx = clipAxis(afterY, walls, requested.x, Direction.Axis.X);
            AxisAlignedBB afterYX = afterY.move(dx, 0.0D, 0.0D);
            double dz = clipAxis(afterYX, walls, requested.z, Direction.Axis.Z);
            return new Vector3d(dx, dy, dz);
        } finally {
            walls.clear();
        }
    }

    private static Vector3d clipMovementInternal(Entity entity, Vector3d requested, boolean processActions) {
        if (entity == null || requested == null || entity.level == null || entity.isSpectator()) {
            return requested;
        }
        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(entity.level);
            if (current == null || current.isEmpty()) return requested;
            loaded = current.values();
        }

        AxisAlignedBB originalStart = entity.getBoundingBox();
        AxisAlignedBB start = originalStart;
        Vector3d depenetration = Vector3d.ZERO;

        /* Solid Volume must remain solid even when another entity/model-collision correction physically shoves an entity part-way into the brush. */
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!affects(zone, boundary, entity) || !zone.isSolidVolume(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !field.intersects(start)) continue;
                Vector3d correction = minimalSolidSeparation(start, field);
                if (correction.lengthSqr() <= EPSILON * EPSILON) continue;
                depenetration = depenetration.add(correction);
                start = start.move(correction);
            }
        }

        // Client movement repeatedly asks for zero/near-zero collision while held against a wall.
        if ((!processActions || entity.level.isClientSide)
                && requested.lengthSqr() <= EPSILON * EPSILON
                && depenetration.lengthSqr() <= EPSILON * EPSILON) {
            return requested;
        }

        AxisAlignedBB swept = start.expandTowards(requested.x, requested.y, requested.z).inflate(WALL_THICKNESS);
        ArrayList<AxisAlignedBB> walls = WALL_SCRATCH.get();
        walls.clear();

        try {
            for (ClipbrushZoneTileEntity zone : loaded) {
                if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
                int resetMaskApplied = 0;
                boolean killDone = false;
                boolean fizzleDone = false;
                for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                    boolean collisionAffected = affects(zone, boundary, entity);
                    int boundaryResetMask = zone.getResetPortalMask(boundary);
                    boolean resetPlayer = processActions && !entity.level.isClientSide
                            && entity instanceof PlayerEntity && boundaryResetMask != 0;
                    boolean fizzleCube = processActions && !entity.level.isClientSide
                            && entity instanceof Cube && zone.fizzlesBlockedCubes(boundary);
                    boolean killContact = processActions && !entity.level.isClientSide && kills(zone, boundary, entity);
                    if (!collisionAffected && !resetPlayer && !fizzleCube && !killContact) continue;
                    AxisAlignedBB field = zone.getWorldField(boundary);
                    if (field == null) continue;
                    BoundaryGeometry geometry = geometry(zone, boundary, field);
                    if (!geometry.broadphase.intersects(swept)) continue;
                    List<AxisAlignedBB> zoneWalls = collisionWalls(entity,zone,boundary,geometry,start,requested);

                    // Contact functions are controller-wide, while each boundary owns its geometry. Dedupe side effects if overlapping boundaries are hit.
                    boolean volumeContact = (fizzleCube || killContact)
                            && entityTouchesOrEnters(start, requested, field, zoneWalls);
                    boolean boundaryContact = resetPlayer
                            && touchesConfiguredBoundary(originalStart, requested, zoneWalls);

                    if (killContact && volumeContact && !killDone) {
                        killOnContact(entity);
                        killDone = true;
                    }
                    if (resetPlayer && boundaryContact) {
                        int newMask = boundaryResetMask & ~resetMaskApplied;
                        if (newMask != 0) {
                            PortalResetUtil.fizzleGunsInInventory((PlayerEntity)entity, newMask);
                            resetMaskApplied |= newMask;
                        }
                    }
                    if (fizzleCube && volumeContact && !fizzleDone && !entity.removed) {
                        Cube cube = (Cube)entity;
                        if (!cube.isFizzling()) cube.startFizzling();
                        fizzleDone = true;
                    }
                    if (collisionAffected) walls.addAll(zoneWalls);
                }
            }

            if (walls.isEmpty()) return depenetration.add(requested);

            /* Clipbrush collision is virtual and is therefore clipped before Minecraft's ordinary block solver sees the movement. */
            Vector3d allowed;
            if (entity instanceof PlayerEntity) {
                allowed = clipPlayerMovementWithStep((PlayerEntity)entity, start, requested, walls);
            } else {
                double dy = clipAxis(start, walls, requested.y, Direction.Axis.Y);
                AxisAlignedBB afterY = start.move(0.0D, dy, 0.0D);
                double dx = clipAxis(afterY, walls, requested.x, Direction.Axis.X);
                AxisAlignedBB afterYX = afterY.move(dx, 0.0D, 0.0D);
                double dz = clipAxis(afterYX, walls, requested.z, Direction.Axis.Z);
                allowed = new Vector3d(dx, dy, dz);
            }

            return depenetration.add(allowed);
        } finally {
            walls.clear();
        }
    }


    /** Gravity-relative Clipbrush movement with vanilla-style player stepping. */
    private static Vector3d clipPlayerMovementWithStep(PlayerEntity player, AxisAlignedBB start,
                                                        Vector3d requested, List<AxisAlignedBB> walls) {
        Vector3d base = clipRelativeMovement(player, start, requested, walls);
        if (player == null || player.maxUpStep <= 0.0F || requested == null) return base;

        Vector3d localRequested = GravityModCompat.worldToLocal(player, requested);
        Vector3d localBase = GravityModCompat.worldToLocal(player, base);
        boolean horizontalClipped = Math.abs(localRequested.x - localBase.x) > EPSILON
                || Math.abs(localRequested.z - localBase.z) > EPSILON;
        if (!horizontalClipped) return base;

        boolean verticalClipped = Math.abs(localRequested.y - localBase.y) > EPSILON;
        boolean clippedWhileFalling = localRequested.y < -EPSILON && verticalClipped;
        if (!player.isOnGround() && !clippedWhileFalling
                && !hasRelativeClipbrushSupport(player, start, walls)
                && !hasUncutRelativeClipbrushSupport(player, start)) {
            return base;
        }

        double stepHeight = Math.max(0.0D, player.maxUpStep);
        Vector3d liftRequest = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, stepHeight, 0.0D));
        Vector3d acceptedLift = clipRelativeMovement(player, start, liftRequest, walls);
        double acceptedLocalLift = GravityModCompat.worldToLocal(player, acceptedLift).y;
        if (acceptedLocalLift <= EPSILON) return base;

        Vector3d tangentRequest = GravityModCompat.localToWorld(
                player, new Vector3d(localRequested.x, 0.0D, localRequested.z));
        AxisAlignedBB liftedBox = start.move(acceptedLift);
        Vector3d acceptedTangent = clipRelativeMovement(player, liftedBox, tangentRequest, walls);

        Vector3d stepped = acceptedLift.add(acceptedTangent);
        double steppedLocalY = GravityModCompat.worldToLocal(player, stepped).y;
        double settleLocalY = localRequested.y - steppedLocalY;
        Vector3d settleRequest = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, settleLocalY, 0.0D));
        Vector3d acceptedSettle = settleRequest.lengthSqr() <= EPSILON * EPSILON
                ? Vector3d.ZERO
                : clipRelativeMovement(player, start.move(stepped), settleRequest, walls);
        Vector3d candidate = stepped.add(acceptedSettle);

        Vector3d localCandidate = GravityModCompat.worldToLocal(player, candidate);
        double baseHorizontal = localBase.x * localBase.x + localBase.z * localBase.z;
        double candidateHorizontal = localCandidate.x * localCandidate.x
                + localCandidate.z * localCandidate.z;
        if (candidateHorizontal <= baseHorizontal + EPSILON) return base;

        // Never let the virtual step raise the player farther than Minecraft's own configured step height above the vertical displacement they requested.
        if (localCandidate.y - localRequested.y > stepHeight + 1.0E-4D) return base;
        return candidate;
    }

    /** True when a Clipbrush face immediately supports the player's gravity-local feet. */
    private static boolean hasRelativeClipbrushSupport(PlayerEntity player, AxisAlignedBB box,
                                                       List<AxisAlignedBB> walls) {
        Vector3d probe = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, -0.08D, 0.0D));
        Vector3d accepted = clipRelativeMovement(player, box, probe, walls);
        return GravityModCompat.worldToLocal(player, accepted).y > -0.08D + 1.0E-4D;
    }

    /** Passage collision removes the shared floor/ceiling seam while an entity crosses an Entrance or Exit. */
    private static boolean hasUncutRelativeClipbrushSupport(PlayerEntity player, AxisAlignedBB box) {
        if (player == null || box == null || player.level == null) return false;

        Collection<ClipbrushZoneTileEntity> loaded;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(player.level);
            if (current == null || current.isEmpty()) return false;
            loaded = new ArrayList<>(current.values());
        }

        Vector3d probe = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, -0.08D, 0.0D));
        AxisAlignedBB swept = box.expandTowards(probe.x, probe.y, probe.z)
                .inflate(WALL_THICKNESS * 0.5D);

        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!affects(zone, boundary, player)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;

                // Inverted boundaries are non-solid until the player has actually entered them, so an outside player must not gain phantom support.
                if (zone.isInverted(boundary) && !fullyInside(field, box)
                        && !startsInside(field, box, Vector3d.ZERO)) continue;

                BoundaryGeometry geometry = geometry(zone, boundary, field);
                if (!geometry.broadphase.intersects(swept)) continue;

                List<AxisAlignedBB> supportWalls = zone.isSolidVolume(boundary)
                        ? geometry.solid : geometry.shell;
                Vector3d accepted = clipRelativeMovement(player, box, probe, supportWalls);
                if (GravityModCompat.worldToLocal(player, accepted).y > -0.08D + 1.0E-4D) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Clip a movement in local Y -> X -> Z order. */
    private static Vector3d clipRelativeMovement(Entity entity, AxisAlignedBB start,
                                                  Vector3d requested, List<AxisAlignedBB> walls) {
        if (requested == null || requested.lengthSqr() <= EPSILON * EPSILON) {
            return requested == null ? Vector3d.ZERO : requested;
        }
        Vector3d local = GravityModCompat.worldToLocal(entity, requested);

        Vector3d verticalRequest = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, local.y, 0.0D));
        Vector3d vertical = clipCardinalComponent(start, walls, verticalRequest);
        AxisAlignedBB afterVertical = start.move(vertical);

        Vector3d xRequest = GravityModCompat.localToWorld(
                entity, new Vector3d(local.x, 0.0D, 0.0D));
        Vector3d xMove = clipCardinalComponent(afterVertical, walls, xRequest);
        AxisAlignedBB afterX = afterVertical.move(xMove);

        Vector3d zRequest = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, 0.0D, local.z));
        Vector3d zMove = clipCardinalComponent(afterX, walls, zRequest);
        return vertical.add(xMove).add(zMove);
    }

    /** Clip one gravity-local component after it has been rotated onto a world axis. */
    private static Vector3d clipCardinalComponent(AxisAlignedBB moving, List<AxisAlignedBB> walls,
                                                   Vector3d component) {
        if (component == null || component.lengthSqr() <= EPSILON * EPSILON) return Vector3d.ZERO;
        double ax = Math.abs(component.x);
        double ay = Math.abs(component.y);
        double az = Math.abs(component.z);
        if (ax >= ay && ax >= az) {
            return new Vector3d(clipAxis(moving, walls, component.x, Direction.Axis.X), 0.0D, 0.0D);
        }
        if (ay >= ax && ay >= az) {
            return new Vector3d(0.0D, clipAxis(moving, walls, component.y, Direction.Axis.Y), 0.0D);
        }
        return new Vector3d(0.0D, 0.0D, clipAxis(moving, walls, component.z, Direction.Axis.Z));
    }

    private static Vector3d minimalSolidSeparation(AxisAlignedBB box, AxisAlignedBB solid) {
        if (box == null || solid == null || !box.intersects(solid)) return Vector3d.ZERO;
        final double pad = 1.0E-5D;
        double[] values = {
                solid.minX - box.maxX - pad,
                solid.maxX - box.minX + pad,
                solid.minY - box.maxY - pad,
                solid.maxY - box.minY + pad,
                solid.minZ - box.maxZ - pad,
                solid.maxZ - box.minZ + pad
        };
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (Math.abs(values[i]) < Math.abs(values[best])) best = i;
        }
        switch (best) {
            case 0: case 1: return new Vector3d(values[best], 0.0D, 0.0D);
            case 2: case 3: return new Vector3d(0.0D, values[best], 0.0D);
            case 4: case 5: return new Vector3d(0.0D, 0.0D, values[best]);
            default: return Vector3d.ZERO;
        }
    }


    /** Entity#maybeBackOffFromEdge only knows about block collision. */
    public static Vector3d clampSneakMovementOnBoundary(PlayerEntity player, Vector3d requested) {
        if (player == null || requested == null || player.level == null || !player.isShiftKeyDown()
                || isHammerCollisionBypassed(player)) return null;
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(player.level);
        if (loaded == null || loaded.isEmpty()) return null;

        Vector3d up = normalizedAxis(GravityModCompat.localToWorld(player, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        Vector3d right = normalizedAxis(GravityModCompat.localToWorld(player, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forward = normalizedAxis(GravityModCompat.localToWorld(player, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));
        AxisAlignedBB playerBox = player.getBoundingBox();

        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksPlayers(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;

                double supportGap = minimumProjection(playerBox, up) - maximumProjection(field, up);
                if (supportGap < -0.09D || supportGap > 0.16D) continue;
                if (projectionOverlap(field, playerBox, right) <= 0.001D
                        || projectionOverlap(field, playerBox, forward) <= 0.001D) continue;

                Vector3d localMovement = GravityModCompat.worldToLocal(player, requested);
                if (localMovement.y > 0.16D) return null;

                AxisAlignedBB target = playerBox.move(requested);
                Vector3d correction = edgeCorrection(field, target, right, 0.05D);
                target = target.move(correction);
                correction = correction.add(edgeCorrection(field, target, forward, 0.05D));
                return requested.add(correction);
            }
        }
        return null;
    }

    private static Vector3d normalizedAxis(Vector3d axis, Vector3d fallback) {
        return axis == null || axis.lengthSqr() < 1.0E-8D ? fallback : axis.normalize();
    }

    private static Vector3d edgeCorrection(AxisAlignedBB support, AxisAlignedBB box, Vector3d axis, double requiredOverlap) {
        double maximumCenterOffset = Math.max(0.0D, projectionRadius(support, axis)
                + projectionRadius(box, axis) - requiredOverlap);
        double centerOffset = box.getCenter().subtract(support.getCenter()).dot(axis);
        double clampedOffset = Math.max(-maximumCenterOffset, Math.min(maximumCenterOffset, centerOffset));
        return axis.scale(clampedOffset - centerOffset);
    }

    private static double projectionOverlap(AxisAlignedBB first, AxisAlignedBB second, Vector3d axis) {
        double centerDistance = Math.abs(first.getCenter().subtract(second.getCenter()).dot(axis));
        return projectionRadius(first, axis) + projectionRadius(second, axis) - centerDistance;
    }

    private static double minimumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) - projectionRadius(box, axis);
    }

    private static double maximumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) + projectionRadius(box, axis);
    }

    private static double projectionRadius(AxisAlignedBB box, Vector3d axis) {
        return Math.abs(axis.x) * box.getXsize() * 0.5D
                + Math.abs(axis.y) * box.getYsize() * 0.5D
                + Math.abs(axis.z) * box.getZsize() * 0.5D;
    }

    /** Returns the first Clipbrush boundary point that blocks PortalMod turret bullets. */
    public static Vector3d firstBulletBoundaryHit(World world, Vector3d from, Vector3d to) {
        if (world == null || from == null || to == null) return null;
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(world);
        if (loaded == null || loaded.isEmpty()) return null;
        PortalBoundaryHit nearest = null;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksBullets(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                PortalBoundaryHit hit = rayBoundaryHit(zone, boundary, from, to, field);
                if (hit != null && (nearest == null || hit.t < nearest.t)) nearest = hit;
            }
        }
        return nearest == null ? null : nearest.location;
    }

    /** Returns the first Clipbrush boundary point that blocks a Glacier laser. */
    public static Vector3d firstLaserBoundaryHit(World world, Vector3d from, Vector3d to) {
        if (world == null || from == null || to == null) return null;
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(world);
        if (loaded == null || loaded.isEmpty()) return null;
        PortalBoundaryHit nearest = null;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksLasers(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                PortalBoundaryHit hit = rayBoundaryHit(zone, boundary, from, to, field);
                if (hit != null && (nearest == null || hit.t < nearest.t)) nearest = hit;
            }
        }
        return nearest == null ? null : nearest.location;
    }

    /** Arrow-family projectiles use AbstractArrowEntity's direct World#clip path instead of ProjectileHelper#getHitResult. */
    public static BlockRayTraceResult applyArrowProjectileBlocking(AbstractArrowEntity arrow,
                                                                    BlockRayTraceResult vanillaHit) {
        RayTraceResult adjusted = applyProjectileBlocking(arrow, vanillaHit);
        return adjusted instanceof BlockRayTraceResult ? (BlockRayTraceResult)adjusted : vanillaHit;
    }

    /** Adds Clipbrush Projectiles collision to Minecraft's ordinary projectile-helper ray. */
    public static RayTraceResult applyProjectileBlocking(Entity projectile, RayTraceResult vanillaHit) {
        if (!(projectile instanceof ProjectileEntity) || projectile.level == null || projectile.removed) {
            return vanillaHit;
        }

        Vector3d from = projectile.position();
        Vector3d motion = projectile.getDeltaMovement();
        if (motion == null || motion.lengthSqr() <= EPSILON * EPSILON) return vanillaHit;
        Vector3d to = from.add(motion);

        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(projectile.level);
        if (loaded == null || loaded.isEmpty()) return vanillaHit;

        PortalBoundaryHit nearest = null;
        ClipbrushZoneTileEntity nearestZone = null;
        int nearestBoundary = -1;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksProjectiles(boundary)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                PortalBoundaryHit hit = rayBoundaryHit(zone, boundary, from, to, field);
                if (hit != null && (nearest == null || hit.t < nearest.t)) {
                    nearest = hit;
                    nearestZone = zone;
                    nearestBoundary = boundary;
                }
            }
        }
        if (nearest == null) return vanillaHit;

        // Preserve a real block/entity collision when it occurs before the virtual Clipbrush wall. This mirrors ProjectileHelper's nearest-hit contract.
        if (vanillaHit != null && vanillaHit.getType() != RayTraceResult.Type.MISS) {
            double vanillaDistance = from.distanceToSqr(vanillaHit.getLocation());
            double brushDistance = from.distanceToSqr(nearest.location);
            if (vanillaDistance + 1.0E-8D < brushDistance) return vanillaHit;
        }

        BlockRayTraceResult virtualHit = new BlockRayTraceResult(
                nearest.location, nearest.face, new BlockPos(nearest.location), false);

        if (projectile instanceof AbstractArrowEntity && nearestZone != null) {
            Vector3d travel = to.subtract(from);
            Vector3d hold = travel.lengthSqr() <= EPSILON * EPSILON
                    ? nearest.location
                    : nearest.location.subtract(travel.normalize().scale(0.05D));
            VIRTUAL_ARROW_STOPS.put((AbstractArrowEntity)projectile, new VirtualArrowStop(
                    projectile.level, nearestZone.getBlockPos(), nearestBoundary, nearest.location, hold));
        }
        return virtualHit;
    }

    /** Keeps an arrow embedded against a virtual Clipbrush face. */
    public static boolean holdArrowAtProjectileBoundary(AbstractArrowEntity arrow) {
        if (arrow == null || arrow.removed || arrow.level == null) return false;
        VirtualArrowStop stop = VIRTUAL_ARROW_STOPS.get(arrow);
        if (stop == null) return false;
        if (stop.world != arrow.level || !isVirtualArrowBoundaryStillActive(stop)) {
            VIRTUAL_ARROW_STOPS.remove(arrow);
            return false;
        }
        arrow.setDeltaMovement(Vector3d.ZERO);
        arrow.setPos(stop.holdPosition.x, stop.holdPosition.y, stop.holdPosition.z);
        return true;
    }

    public static boolean isArrowStoppedByProjectileBoundary(AbstractArrowEntity arrow) {
        if (arrow == null || arrow.removed || arrow.level == null) return false;
        VirtualArrowStop stop = VIRTUAL_ARROW_STOPS.get(arrow);
        if (stop == null) return false;
        if (stop.world != arrow.level || !isVirtualArrowBoundaryStillActive(stop)) {
            VIRTUAL_ARROW_STOPS.remove(arrow);
            return false;
        }
        return true;
    }

    private static boolean isVirtualArrowBoundaryStillActive(VirtualArrowStop stop) {
        if (stop == null || stop.world == null || stop.controller == null) return false;
        ClipbrushZoneTileEntity zone;
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> current = ZONES.get(stop.world);
            if (current == null) return false;
            zone = current.get(stop.controller);
        }
        if (zone == null || zone.isRemoved() || !zone.isZoneEnabled()
                || stop.boundary < 0 || stop.boundary >= zone.getBoundaryCount()
                || !zone.blocksProjectiles(stop.boundary)) {
            return false;
        }
        AxisAlignedBB field = zone.getWorldField(stop.boundary);
        if (field == null || !containsWithTolerance(field, stop.impact, 1.0E-3D)) return false;
        boolean onX = Math.abs(stop.impact.x - field.minX) <= 1.0E-3D
                || Math.abs(stop.impact.x - field.maxX) <= 1.0E-3D;
        boolean onY = Math.abs(stop.impact.y - field.minY) <= 1.0E-3D
                || Math.abs(stop.impact.y - field.maxY) <= 1.0E-3D;
        boolean onZ = Math.abs(stop.impact.z - field.minZ) <= 1.0E-3D
                || Math.abs(stop.impact.z - field.maxZ) <= 1.0E-3D;
        return onX || onY || onZ;
    }

    /** Applies the Clipbrush Zone's optional portal blocking to PortalMod's already-computed world ray. */
    public static BlockRayTraceResult applyPortalBlocking(World world, RayTraceContext context,
                                                           BlockRayTraceResult worldResult) {
        if (world == null || context == null || worldResult == null) return worldResult;

        Vector3d from = context.getFrom();
        Vector3d worldEnd = worldResult.getType() == RayTraceResult.Type.MISS
                ? context.getTo() : worldResult.getLocation();

        int portalMask = activePortalMaskOr(0);
        PortalBoundaryHit boundaryHit = firstPortalBoundaryHit(world, from, worldEnd, portalMask);
        if (boundaryHit != null) {
            return BlockRayTraceResult.miss(boundaryHit.location, boundaryHit.face,
                    new BlockPos(boundaryHit.location));
        }

        return worldResult;
    }

    private static PortalBoundaryHit firstPortalBoundaryHit(World world, Vector3d from, Vector3d to, int portalMask) {
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(world);
        if (loaded == null || loaded.isEmpty()) return null;

        PortalBoundaryHit nearest = null;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksPortalShotsMask(boundary, portalMask)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null) continue;
                PortalBoundaryHit hit = rayBoundaryHit(zone, boundary, from, to, field);
                if (hit != null && (nearest == null || hit.t < nearest.t)) nearest = hit;
            }
        }
        return nearest;
    }

    public static boolean isPortalPlacementBlocked(World world, Vector3d location, PortalEnd portalEnd) {
        return isPortalPlacementBlockedMask(world, location, activePortalMaskOr(portalBit(portalEnd)));
    }

    public static boolean isPortalPlacementBlockedMask(World world, Vector3d location, int portalMask) {
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(world);
        if (loaded == null || loaded.isEmpty()) return false;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksPortalPlacementMask(boundary, portalMask)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                // Portal interaction packets serialize the local hit coordinates as floats, so use the same small network tolerance as boundary impacts.
                if (field != null && containsWithTolerance(field, location, 1.0E-3D)) return true;
            }
        }
        return false;
    }

    /** Server-side verification for a client ray that was converted to MISS by a Clipbrush portal-shot boundary. */
    public static boolean isPortalShotBoundaryImpact(World world, Vector3d location, PortalEnd portalEnd) {
        return isPortalShotBoundaryImpactMask(world, location, activePortalMaskOr(portalBit(portalEnd)));
    }

    public static boolean isPortalShotBoundaryImpactMask(World world, Vector3d location, int portalMask) {
        if (world == null || location == null) return false;
        Collection<ClipbrushZoneTileEntity> loaded = zonesFor(world);
        if (loaded == null || loaded.isEmpty()) return false;

        // The client serializes the hit point as floats, so use a small network tolerance instead of the movement solver's much tighter EPSILON.
        final double tolerance = 1.0E-3D;
        for (ClipbrushZoneTileEntity zone : loaded) {
            if (zone == null || zone.isRemoved() || !zone.isZoneEnabled() || !zone.hasField()) continue;
            for (int boundary = 0; boundary < zone.getBoundaryCount(); boundary++) {
                if (!zone.blocksPortalShotsMask(boundary, portalMask)) continue;
                AxisAlignedBB field = zone.getWorldField(boundary);
                if (field == null || !containsWithTolerance(field, location, tolerance)) continue;

                boolean onX = Math.abs(location.x - field.minX) <= tolerance
                        || Math.abs(location.x - field.maxX) <= tolerance;
                boolean onY = Math.abs(location.y - field.minY) <= tolerance
                        || Math.abs(location.y - field.maxY) <= tolerance;
                boolean onZ = Math.abs(location.z - field.minZ) <= tolerance
                        || Math.abs(location.z - field.maxZ) <= tolerance;
                if (onX || onY || onZ) return true;
            }
        }
        return false;
    }

    /** Ray hit used only by the Hammer passage editor; ignores collision filters/inversion. */
    public static PassageSelectionHit passageSelectionHit(ClipbrushZoneTileEntity zone,int boundary,Vector3d from,Vector3d to){
        if(zone==null||from==null||to==null||boundary<0||boundary>=zone.getBoundaryCount())return null;
        AxisAlignedBB field=zone.getWorldField(boundary);if(field==null)return null;
        PortalBoundaryHit hit=rayBoundaryHit(from,to,field);if(hit==null)return null;
        BlockPos base=zone.getBlockPos();
        final int grid=ClipbrushPassage.PIXEL_GRID;
        double lx=hit.location.x-base.getX(),ly=hit.location.y-base.getY(),lz=hit.location.z-base.getZ();
        int minX=(int)Math.round((field.minX-base.getX())*grid),maxX=(int)Math.round((field.maxX-base.getX())*grid);
        int minY=(int)Math.round((field.minY-base.getY())*grid),maxY=(int)Math.round((field.maxY-base.getY())*grid);
        int minZ=(int)Math.round((field.minZ-base.getZ())*grid),maxZ=(int)Math.round((field.maxZ-base.getZ())*grid);
        // Tangent coordinates select the exact 1/16 cell under the cursor. A face edge is not itself a cell, so clamp to max-1 on tangent axes.
        int px=(int)Math.floor(lx*grid+1.0E-7D),py=(int)Math.floor(ly*grid+1.0E-7D),pz=(int)Math.floor(lz*grid+1.0E-7D);
        if(hit.face.getAxis()!=Direction.Axis.X)px=Math.max(minX,Math.min(maxX-1,px));
        if(hit.face.getAxis()!=Direction.Axis.Y)py=Math.max(minY,Math.min(maxY-1,py));
        if(hit.face.getAxis()!=Direction.Axis.Z)pz=Math.max(minZ,Math.min(maxZ-1,pz));
        switch(hit.face){case WEST:px=minX;break;case EAST:px=maxX;break;case DOWN:py=minY;break;case UP:py=maxY;break;case NORTH:pz=minZ;break;case SOUTH:pz=maxZ;break;}
        return new PassageSelectionHit(hit.face,px,py,pz);
    }

    public static final class PassageSelectionHit{
        public final Direction face;public final int qx,qy,qz;
        private PassageSelectionHit(Direction face,int qx,int qy,int qz){this.face=face;this.qx=qx;this.qy=qy;this.qz=qz;}
    }

    private static Collection<ClipbrushZoneTileEntity> zonesFor(World world) {
        synchronized (ZONES) {
            Map<BlockPos, ClipbrushZoneTileEntity> zones = ZONES.get(world);
            return zones == null ? null : zones.values();
        }
    }

    private static boolean containsWithEpsilon(AxisAlignedBB box, Vector3d point) {
        return containsWithTolerance(box, point, EPSILON);
    }

    private static boolean containsWithTolerance(AxisAlignedBB box, Vector3d point, double tolerance) {
        return point.x >= box.minX - tolerance && point.x <= box.maxX + tolerance
                && point.y >= box.minY - tolerance && point.y <= box.maxY + tolerance
                && point.z >= box.minZ - tolerance && point.z <= box.maxZ + tolerance;
    }

    /** Find the earliest face crossing on the six faces of an AABB. */
    private static PortalBoundaryHit rayBoundaryHit(Vector3d from, Vector3d to, AxisAlignedBB box) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        PortalBoundaryHit best = null;

        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.X, box.minX, Direction.WEST, box));
        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.X, box.maxX, Direction.EAST, box));
        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.Y, box.minY, Direction.DOWN, box));
        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.Y, box.maxY, Direction.UP, box));
        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.Z, box.minZ, Direction.NORTH, box));
        best = chooseEarlier(best, planeHit(from, dx, dy, dz, Direction.Axis.Z, box.maxZ, Direction.SOUTH, box));
        return best;
    }

    private static PortalBoundaryHit chooseEarlier(PortalBoundaryHit a, PortalBoundaryHit b) {
        if (b == null) return a;
        return a == null || b.t < a.t ? b : a;
    }

    private static PortalBoundaryHit planeHit(Vector3d from, double dx, double dy, double dz,
                                               Direction.Axis axis, double plane, Direction face,
                                               AxisAlignedBB box) {
        double delta = axis == Direction.Axis.X ? dx : axis == Direction.Axis.Y ? dy : dz;
        if (Math.abs(delta) < EPSILON) return null;
        double origin = axis == Direction.Axis.X ? from.x : axis == Direction.Axis.Y ? from.y : from.z;
        double t = (plane - origin) / delta;
        if (t < 1.0E-6D || t > 1.0D + EPSILON) return null;

        Vector3d point = new Vector3d(from.x + dx * t, from.y + dy * t, from.z + dz * t);
        if (axis != Direction.Axis.X && (point.x < box.minX - EPSILON || point.x > box.maxX + EPSILON)) return null;
        if (axis != Direction.Axis.Y && (point.y < box.minY - EPSILON || point.y > box.maxY + EPSILON)) return null;
        if (axis != Direction.Axis.Z && (point.z < box.minZ - EPSILON || point.z > box.maxZ + EPSILON)) return null;
        return new PortalBoundaryHit(t, point, face);
    }

    private static final class LightingRef {
        private final ClipbrushZoneTileEntity zone;
        private final int boundary;
        private final AxisAlignedBB bounds;
        private LightingRef(ClipbrushZoneTileEntity zone,int boundary,AxisAlignedBB bounds){
            this.zone=zone;this.boundary=boundary;this.bounds=bounds;
        }
    }

    private static final class LightingDirtyRange {
        private final World world;
        private final AxisAlignedBB bounds;
        private LightingDirtyRange(World world, AxisAlignedBB bounds) { this.world=world; this.bounds=bounds; }
    }

    private static final class VirtualArrowStop {
        private final World world;
        private final BlockPos controller;
        private final int boundary;
        private final Vector3d impact;
        private final Vector3d holdPosition;

        private VirtualArrowStop(World world, BlockPos controller, int boundary,
                                 Vector3d impact, Vector3d holdPosition) {
            this.world = world;
            this.controller = controller == null ? null : controller.immutable();
            this.boundary = boundary;
            this.impact = impact;
            this.holdPosition = holdPosition;
        }
    }

    private static final class PortalBoundaryHit {
        private final double t;
        private final Vector3d location;
        private final Direction face;

        private PortalBoundaryHit(double t, Vector3d location, Direction face) {
            this.t = t;
            this.location = location;
            this.face = face;
        }
    }

    private static boolean kills(ClipbrushZoneTileEntity zone, int boundary, Entity entity) {
        if (entity instanceof PlayerEntity) return zone.killsPlayers(boundary);
        if (entity instanceof Cube) return zone.killsCubes(boundary);
        if (entity instanceof MobEntity) return zone.killsMobs(boundary);
        if (entity instanceof TestElementEntity) return zone.killsTestElements(boundary);
        if (entity instanceof ItemEntity) return zone.killsItems(boundary);
        if (entity instanceof ProjectileEntity) return zone.killsProjectiles(boundary);
        if (entity instanceof BoatEntity || entity instanceof AbstractMinecartEntity) return zone.killsVehicles(boundary);
        return zone.killsMiscEntities(boundary);
    }

    private static void killOnContact(Entity entity) {
        if (entity == null || entity.removed) return;
        if (entity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity)entity;
            // Match PortalMod's Death Fizzler: builders in creative are immune.
            if (!player.isCreative()) player.hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
            return;
        }
        if (entity instanceof LivingEntity) {
            ((LivingEntity)entity).hurt(GlacierDamageSources.FIZZLED, Float.MAX_VALUE);
            if (entity.isAlive() && !entity.removed) entity.remove();
            return;
        }
        entity.remove();
    }

    private static boolean affects(ClipbrushZoneTileEntity zone, int boundary, Entity entity) {
        if (entity instanceof PlayerEntity) return !isHammerCollisionBypassed((PlayerEntity)entity)
                && zone.blocksPlayers(boundary);
        if (entity instanceof Cube) return zone.blocksCubes(boundary);
        if (entity instanceof MobEntity) return zone.blocksMobs(boundary);
        if (entity instanceof ItemEntity) return zone.blocksItems(boundary);
        if (entity instanceof TurretEntity) return zone.blocksTurrets(boundary);
        if (entity instanceof ProjectileEntity) return zone.blocksProjectiles(boundary);
        if (entity instanceof BoatEntity) return zone.blocksBoats(boundary);
        if (entity instanceof AbstractMinecartEntity) return zone.blocksMinecarts(boundary);
        if (entity instanceof ArmorStandEntity) return zone.blocksArmorStands(boundary);
        if (entity instanceof TNTEntity) return zone.blocksTnt(boundary);
        if (entity instanceof ExperienceOrbEntity) return zone.blocksXpOrbs(boundary);
        if (entity instanceof ItemFrameEntity) return zone.blocksItemFrames(boundary);
        if (entity instanceof FallingBlockEntity) return zone.blocksFallingBlocks(boundary);
        return zone.blocksMiscEntities(boundary);
    }

    private static boolean startsInside(AxisAlignedBB field, AxisAlignedBB start, Vector3d movement) {
        if(field==null||start==null)return false;
        Vector3d c=start.getCenter();
        final double e=1.0E-6D;

        // While the body straddles a face, movement direction owns the one-way state.
        if(field.intersects(start)&&movement!=null&&movement.lengthSqr()>EPSILON*EPSILON){
            Direction straddled=null;
            double bestNormalSpeed=EPSILON;
            double bestDepth=-1.0D;

            if(start.minX<field.minX-e&&start.maxX>field.minX+e){
                double speed=Math.abs(movement.x),depth=field.minX-start.minX;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.WEST;}
            }
            if(start.maxX>field.maxX+e&&start.minX<field.maxX-e){
                double speed=Math.abs(movement.x),depth=start.maxX-field.maxX;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.EAST;}
            }
            if(start.minY<field.minY-e&&start.maxY>field.minY+e){
                double speed=Math.abs(movement.y),depth=field.minY-start.minY;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.DOWN;}
            }
            if(start.maxY>field.maxY+e&&start.minY<field.maxY-e){
                double speed=Math.abs(movement.y),depth=start.maxY-field.maxY;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.UP;}
            }
            if(start.minZ<field.minZ-e&&start.maxZ>field.minZ+e){
                double speed=Math.abs(movement.z),depth=field.minZ-start.minZ;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.NORTH;}
            }
            if(start.maxZ>field.maxZ+e&&start.minZ<field.maxZ-e){
                double speed=Math.abs(movement.z),depth=start.maxZ-field.maxZ;
                if(speed>bestNormalSpeed+EPSILON||(Math.abs(speed-bestNormalSpeed)<=EPSILON&&depth>bestDepth)){bestNormalSpeed=speed;bestDepth=depth;straddled=Direction.SOUTH;}
            }

            if(straddled!=null){
                double outward=movement.x*straddled.getStepX()+movement.y*straddled.getStepY()+movement.z*straddled.getStepZ();
                if(outward>EPSILON)return true;    // finishing an exit / reversing from an entry
                if(outward<-EPSILON)return false; // continuing an entry / reversing from an exit
            }
        }

        return c.x>field.minX+e&&c.x<field.maxX-e
                &&c.y>field.minY+e&&c.y<field.maxY-e
                &&c.z>field.minZ+e&&c.z<field.maxZ-e;
    }

    private static boolean fullyInside(AxisAlignedBB field, AxisAlignedBB box) {
        if(field==null||box==null)return false;
        final double e=1.0E-5D;
        return box.minX>=field.minX-e&&box.maxX<=field.maxX+e
                &&box.minY>=field.minY-e&&box.maxY<=field.maxY+e
                &&box.minZ>=field.minZ-e&&box.maxZ<=field.maxZ+e;
    }

    private static boolean passageAllows(ClipbrushPassage passage, boolean startInside) {
        if(passage==null)return false;
        return startInside ? passage.getType()==ClipbrushPassage.Type.EXIT : passage.getType()==ClipbrushPassage.Type.ENTRANCE;
    }


    /** Directional permission that does not depend on an entity-center side flip. */
    private static boolean passageAllowsMovement(ClipbrushPassage passage, Vector3d movement) {
        if(passage==null||movement==null)return false;
        Direction face=passage.getFace();
        double outward=movement.x*face.getStepX()+movement.y*face.getStepY()+movement.z*face.getStepZ();
        if(passage.getType()==ClipbrushPassage.Type.EXIT)return outward>EPSILON;
        return outward<-EPSILON;
    }

    /** Once a body is already straddling a legal one-way opening, keep that hole open for zero/tangent component collision passes too. */
    private static boolean passageKeepsOpenWhileStraddling(ClipbrushPassage passage, Vector3d movement) {
        if(passage==null||movement==null)return false;
        Direction face=passage.getFace();
        double outward=movement.x*face.getStepX()+movement.y*face.getStepY()+movement.z*face.getStepZ();
        if(passage.getType()==ClipbrushPassage.Type.EXIT)return outward>=-PASSAGE_DIRECTION_TOLERANCE;
        return outward<=PASSAGE_DIRECTION_TOLERANCE;
    }

    /** Finds an allowed Entrance/Exit face the entity box is currently straddling. */
    private static Direction activeStraddledPassageFace(ClipbrushZoneTileEntity zone,int boundary,
                                                         List<ClipbrushPassage> passages,
                                                         AxisAlignedBB start,Vector3d movement){
        if(zone==null||passages==null||passages.isEmpty()||start==null||movement==null)return null;
        Direction best=null;
        double bestNormalSpeed=-1.0D;
        final double planeEps=WALL_THICKNESS+1.0E-5D;
        for(ClipbrushPassage passage:passages){
            if(passage==null||!passageKeepsOpenWhileStraddling(passage,movement))continue;
            AxisAlignedBB hole=passage.getWorldPatch(zone,boundary);
            if(hole==null||!boxStraddlesPassagePlane(start,hole,passage.getFace(),planeEps)
                    ||!boxOverlapsPassageTangents(start,hole,passage.getFace(),1.0E-4D))continue;
            Direction face=passage.getFace();
            double normalSpeed=Math.abs(movement.x*face.getStepX()
                    +movement.y*face.getStepY()+movement.z*face.getStepZ());
            if(normalSpeed>bestNormalSpeed+EPSILON){bestNormalSpeed=normalSpeed;best=face;}
        }
        return best;
    }

    private static boolean boxStraddlesPassagePlane(AxisAlignedBB box,AxisAlignedBB hole,
                                                      Direction face,double tolerance){
        if(box==null||hole==null||face==null)return false;
        switch(face.getAxis()){
            case X:{double p=hole.minX;return box.minX<=p+tolerance&&box.maxX>=p-tolerance;}
            case Y:{double p=hole.minY;return box.minY<=p+tolerance&&box.maxY>=p-tolerance;}
            case Z:
            default:{double p=hole.minZ;return box.minZ<=p+tolerance&&box.maxZ>=p-tolerance;}
        }
    }

    private static boolean boxOverlapsPassageTangents(AxisAlignedBB box,AxisAlignedBB hole,
                                                        Direction face,double tolerance){
        switch(face.getAxis()){
            case X:return box.maxY>hole.minY-tolerance&&box.minY<hole.maxY+tolerance
                    &&box.maxZ>hole.minZ-tolerance&&box.minZ<hole.maxZ+tolerance;
            case Y:return box.maxX>hole.minX-tolerance&&box.minX<hole.maxX+tolerance
                    &&box.maxZ>hole.minZ-tolerance&&box.minZ<hole.maxZ+tolerance;
            case Z:
            default:return box.maxX>hole.minX-tolerance&&box.minX<hole.maxX+tolerance
                    &&box.maxY>hole.minY-tolerance&&box.minY<hole.maxY+tolerance;
        }
    }

    /** Shell collision for one entity movement, including one-way inversion and directional openings. */
    private static List<AxisAlignedBB> collisionWalls(Entity entity, ClipbrushZoneTileEntity zone,int boundary,BoundaryGeometry geometry,
                                                       AxisAlignedBB start,Vector3d requested){
        if(zone==null||geometry==null)return Collections.emptyList();
        if(zone.isSolidVolume(boundary))return geometry.solid;
        Vector3d move=requested==null?Vector3d.ZERO:requested;
        boolean inverted=zone.isInverted(boundary);

        // Inverted means the OUTSIDE has no collision at all.
        boolean inside=inverted ? fullyInside(geometry.field,start) : startsInside(geometry.field,start,requested);
        if(inverted&&!inside)return Collections.emptyList();

        List<ClipbrushPassage> passages=zone.getPassages(boundary);

        // A one-way opening that the entity is already straddling must keep owning that face until the trailing edge clears it.
        PassageMovementClaim movementClaim = passageMovementClaim(entity, zone, boundary);
        Direction claimedExitFace = movementClaim == null ? null : movementClaim.face;
        ClipbrushPassage claimedExitPassage = movementClaim == null ? null : movementClaim.passage;
        Direction passageCrossingFace = claimedExitFace != null
                ? claimedExitFace : activeStraddledPassageFace(zone,boundary,passages,start,move);
        Direction crossingFace=passageCrossingFace!=null
                ? passageCrossingFace : sweptBoundaryFace(start,move,geometry.field,inside);
        ArrayList<AxisAlignedBB> out=new ArrayList<>(geometry.shell);

        if(passages==null||passages.isEmpty()||crossingFace==null)return out;
        int index=wallIndex(crossingFace);
        if(index<0||index>=geometry.shell.size())return out;
        AxisAlignedBB wall=geometry.shell.get(index);
        ArrayList<AxisAlignedBB> fragments=new ArrayList<>();
        fragments.add(wall);
        boolean cut=false;
        for(ClipbrushPassage passage:passages){
            if(passage.getFace()!=crossingFace)continue;
            // A passage that already owns a straddled crossing must remain open through zero/tangent component passes.
            boolean allowed = claimedExitFace != null
                    ? passage == claimedExitPassage
                    : passageCrossingFace!=null
                        ? passageKeepsOpenWhileStraddling(passage,move)
                        : passageAllowsMovement(passage,move);
            if(!allowed)continue;
            AxisAlignedBB hole=passage.getWorldPatch(zone,boundary);
            if(hole==null)continue;
            removePassageEdgeSeams(out,geometry,hole,crossingFace);
            ArrayList<AxisAlignedBB> next=new ArrayList<>();
            for(AxisAlignedBB fragment:fragments)next.addAll(subtractOpening(fragment,hole,crossingFace,geometry.field));
            fragments=next;cut=true;
            if(fragments.isEmpty())break;
        }
        if(cut){out.remove(wall);out.addAll(fragments);}
        return out;
    }

    /** Earliest face the moving ENTITY BOX reaches. */
    private static Direction sweptBoundaryFace(AxisAlignedBB start, Vector3d move,
                                                AxisAlignedBB field, boolean startInside) {
        if(start==null||move==null||field==null||move.lengthSqr()<=EPSILON*EPSILON)return null;
        Direction best=null;
        double bestT=Double.POSITIVE_INFINITY;
        final double tolerance=WALL_THICKNESS+1.0E-5D;

        if(startInside){
            if(move.x>EPSILON){double t=sweepT(field.maxX-start.maxX,move.x);if(validSweepFace(start,move,field,t,Direction.EAST,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.EAST;}}
            if(move.x<-EPSILON){double t=sweepT(field.minX-start.minX,move.x);if(validSweepFace(start,move,field,t,Direction.WEST,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.WEST;}}
            if(move.y>EPSILON){double t=sweepT(field.maxY-start.maxY,move.y);if(validSweepFace(start,move,field,t,Direction.UP,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.UP;}}
            if(move.y<-EPSILON){double t=sweepT(field.minY-start.minY,move.y);if(validSweepFace(start,move,field,t,Direction.DOWN,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.DOWN;}}
            if(move.z>EPSILON){double t=sweepT(field.maxZ-start.maxZ,move.z);if(validSweepFace(start,move,field,t,Direction.SOUTH,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.SOUTH;}}
            if(move.z<-EPSILON){double t=sweepT(field.minZ-start.minZ,move.z);if(validSweepFace(start,move,field,t,Direction.NORTH,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.NORTH;}}
        }else{
            if(move.x>EPSILON&&start.getCenter().x<=field.minX+tolerance){double t=sweepT(field.minX-start.maxX,move.x);if(validSweepFace(start,move,field,t,Direction.WEST,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.WEST;}}
            if(move.x<-EPSILON&&start.getCenter().x>=field.maxX-tolerance){double t=sweepT(field.maxX-start.minX,move.x);if(validSweepFace(start,move,field,t,Direction.EAST,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.EAST;}}
            if(move.y>EPSILON&&start.getCenter().y<=field.minY+tolerance){double t=sweepT(field.minY-start.maxY,move.y);if(validSweepFace(start,move,field,t,Direction.DOWN,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.DOWN;}}
            if(move.y<-EPSILON&&start.getCenter().y>=field.maxY-tolerance){double t=sweepT(field.maxY-start.minY,move.y);if(validSweepFace(start,move,field,t,Direction.UP,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.UP;}}
            if(move.z>EPSILON&&start.getCenter().z<=field.minZ+tolerance){double t=sweepT(field.minZ-start.maxZ,move.z);if(validSweepFace(start,move,field,t,Direction.NORTH,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.NORTH;}}
            if(move.z<-EPSILON&&start.getCenter().z>=field.maxZ-tolerance){double t=sweepT(field.maxZ-start.minZ,move.z);if(validSweepFace(start,move,field,t,Direction.SOUTH,tolerance)&&t<bestT){bestT=Math.max(0,t);best=Direction.SOUTH;}}
        }
        return best;
    }

    /** If a box is already straddling a one-way face, keep evaluating that face at t=0. */
    private static double sweepT(double distance,double velocity){
        double raw=distance/velocity;
        return raw<0.0D?0.0D:raw;
    }

    private static boolean validSweepFace(AxisAlignedBB start, Vector3d move, AxisAlignedBB field,
                                          double rawT, Direction face, double tolerance) {
        if(Double.isNaN(rawT)||Double.isInfinite(rawT)||rawT>1.0D+tolerance||rawT<-tolerance)return false;
        double t=Math.max(0.0D,rawT);
        AxisAlignedBB at=start.move(move.x*t,move.y*t,move.z*t);
        switch(face.getAxis()){
            case X:return at.maxY>=field.minY-tolerance&&at.minY<=field.maxY+tolerance
                    &&at.maxZ>=field.minZ-tolerance&&at.minZ<=field.maxZ+tolerance;
            case Y:return at.maxX>=field.minX-tolerance&&at.minX<=field.maxX+tolerance
                    &&at.maxZ>=field.minZ-tolerance&&at.minZ<=field.maxZ+tolerance;
            case Z:
            default:return at.maxX>=field.minX-tolerance&&at.minX<=field.maxX+tolerance
                    &&at.maxY>=field.minY-tolerance&&at.minY<=field.maxY+tolerance;
        }
    }

    private static int wallIndex(Direction face) {
        if (face == Direction.WEST) return 0;
        if (face == Direction.EAST) return 1;
        if (face == Direction.DOWN) return 2;
        if (face == Direction.UP) return 3;
        if (face == Direction.NORTH) return 4;
        if (face == Direction.SOUTH) return 5;
        return -1;
    }

    /** A shell face shares a thin collision seam with its four neighboring faces. */
    private static void removePassageEdgeSeams(List<AxisAlignedBB> out, BoundaryGeometry geometry,
                                               AxisAlignedBB hole, Direction face) {
        if(out==null||geometry==null||hole==null||face==null)return;
        AxisAlignedBB field=geometry.field;
        final double e=1.0E-5D;
        if(face.getAxis()!=Direction.Axis.Y){
            if(hole.minY<=field.minY+e)removeShellFace(out,geometry,Direction.DOWN);
            if(hole.maxY>=field.maxY-e)removeShellFace(out,geometry,Direction.UP);
        }
        if(face.getAxis()!=Direction.Axis.X){
            if(hole.minX<=field.minX+e)removeShellFace(out,geometry,Direction.WEST);
            if(hole.maxX>=field.maxX-e)removeShellFace(out,geometry,Direction.EAST);
        }
        if(face.getAxis()!=Direction.Axis.Z){
            if(hole.minZ<=field.minZ+e)removeShellFace(out,geometry,Direction.NORTH);
            if(hole.maxZ>=field.maxZ-e)removeShellFace(out,geometry,Direction.SOUTH);
        }
    }

    private static void removeShellFace(List<AxisAlignedBB> out, BoundaryGeometry geometry, Direction face){
        int index=wallIndex(face);
        if(index>=0&&index<geometry.shell.size())out.remove(geometry.shell.get(index));
    }

    private static List<AxisAlignedBB> subtractOpening(AxisAlignedBB wall,AxisAlignedBB rawHole,Direction face,AxisAlignedBB field){
        if(wall==null||rawHole==null||face==null||field==null)return Collections.singletonList(wall);
        final double cutPad=1.0E-4D;
        final double edgeEps=1.0E-5D;
        double hx0=Math.max(wall.minX,rawHole.minX-cutPad),hx1=Math.min(wall.maxX,rawHole.maxX+cutPad);
        double hy0=Math.max(wall.minY,rawHole.minY-cutPad),hy1=Math.min(wall.maxY,rawHole.maxY+cutPad);
        double hz0=Math.max(wall.minZ,rawHole.minZ-cutPad),hz1=Math.min(wall.maxZ,rawHole.maxZ+cutPad);

        // The shell slabs extend 1/32 block beyond the configured field.
        if(face.getAxis()!=Direction.Axis.X){
            if(rawHole.minX<=field.minX+edgeEps)hx0=wall.minX;
            if(rawHole.maxX>=field.maxX-edgeEps)hx1=wall.maxX;
        }
        if(face.getAxis()!=Direction.Axis.Y){
            if(rawHole.minY<=field.minY+edgeEps)hy0=wall.minY;
            if(rawHole.maxY>=field.maxY-edgeEps)hy1=wall.maxY;
        }
        if(face.getAxis()!=Direction.Axis.Z){
            if(rawHole.minZ<=field.minZ+edgeEps)hz0=wall.minZ;
            if(rawHole.maxZ>=field.maxZ-edgeEps)hz1=wall.maxZ;
        }

        // Cumulative passage subtraction calls this for fragments that may not overlap the next hole at all. Leave those fragments untouched.
        if(face.getAxis()==Direction.Axis.X&&(hy1<=hy0+EPSILON||hz1<=hz0+EPSILON))return Collections.singletonList(wall);
        if(face.getAxis()==Direction.Axis.Y&&(hx1<=hx0+EPSILON||hz1<=hz0+EPSILON))return Collections.singletonList(wall);
        if(face.getAxis()==Direction.Axis.Z&&(hx1<=hx0+EPSILON||hy1<=hy0+EPSILON))return Collections.singletonList(wall);

        ArrayList<AxisAlignedBB> out=new ArrayList<>(4);
        if(face.getAxis()==Direction.Axis.X){
            if(hy0>wall.minY+EPSILON)out.add(new AxisAlignedBB(wall.minX,wall.minY,wall.minZ,wall.maxX,hy0,wall.maxZ));
            if(hy1<wall.maxY-EPSILON)out.add(new AxisAlignedBB(wall.minX,hy1,wall.minZ,wall.maxX,wall.maxY,wall.maxZ));
            if(hz0>wall.minZ+EPSILON&&hy1>hy0)out.add(new AxisAlignedBB(wall.minX,hy0,wall.minZ,wall.maxX,hy1,hz0));
            if(hz1<wall.maxZ-EPSILON&&hy1>hy0)out.add(new AxisAlignedBB(wall.minX,hy0,hz1,wall.maxX,hy1,wall.maxZ));
        }else if(face.getAxis()==Direction.Axis.Y){
            if(hx0>wall.minX+EPSILON)out.add(new AxisAlignedBB(wall.minX,wall.minY,wall.minZ,hx0,wall.maxY,wall.maxZ));
            if(hx1<wall.maxX-EPSILON)out.add(new AxisAlignedBB(hx1,wall.minY,wall.minZ,wall.maxX,wall.maxY,wall.maxZ));
            if(hz0>wall.minZ+EPSILON&&hx1>hx0)out.add(new AxisAlignedBB(hx0,wall.minY,wall.minZ,hx1,wall.maxY,hz0));
            if(hz1<wall.maxZ-EPSILON&&hx1>hx0)out.add(new AxisAlignedBB(hx0,wall.minY,hz1,hx1,wall.maxY,wall.maxZ));
        }else{
            if(hx0>wall.minX+EPSILON)out.add(new AxisAlignedBB(wall.minX,wall.minY,wall.minZ,hx0,wall.maxY,wall.maxZ));
            if(hx1<wall.maxX-EPSILON)out.add(new AxisAlignedBB(hx1,wall.minY,wall.minZ,wall.maxX,wall.maxY,wall.maxZ));
            if(hy0>wall.minY+EPSILON&&hx1>hx0)out.add(new AxisAlignedBB(hx0,wall.minY,wall.minZ,hx1,hy0,wall.maxZ));
            if(hy1<wall.maxY-EPSILON&&hx1>hx0)out.add(new AxisAlignedBB(hx0,hy1,wall.minZ,hx1,wall.maxY,wall.maxZ));
        }
        return out;
    }

    private static PortalBoundaryHit rayBoundaryHit(ClipbrushZoneTileEntity zone,int boundary,Vector3d from,Vector3d to,AxisAlignedBB field){
        PortalBoundaryHit first=rayBoundaryHit(from,to,field);if(first==null)return null;
        boolean inside=containsWithTolerance(field,from,1.0E-6D);
        if(inside){
            return passageAllowsAt(zone,boundary,ClipbrushPassage.Type.EXIT,first)?null:first;
        }

        boolean entryAllowed=zone.isInverted(boundary)
                ||passageAllowsAt(zone,boundary,ClipbrushPassage.Type.ENTRANCE,first);
        if(!entryAllowed)return first;

        // The first wall is a legal entry.
        Vector3d delta=to.subtract(first.location);
        double length=delta.length();
        if(length<=1.0E-6D)return null;
        Vector3d justInside=first.location.add(delta.scale(Math.min(1.0E-5D/length,0.25D)));
        PortalBoundaryHit second=rayBoundaryHit(justInside,to,field);
        if(second==null)return null;
        return passageAllowsAt(zone,boundary,ClipbrushPassage.Type.EXIT,second)?null:second;
    }

    private static boolean passageAllowsAt(ClipbrushZoneTileEntity zone,int boundary,ClipbrushPassage.Type type,
                                             PortalBoundaryHit hit){
        if(zone==null||type==null||hit==null)return false;
        for(ClipbrushPassage passage:zone.getPassages(boundary)){
            if(passage==null||passage.getType()!=type||passage.getFace()!=hit.face)continue;
            if(passage.containsWorldPoint(zone,boundary,hit.location,1.0E-4D))return true;
        }
        return false;
    }

    private static BoundaryGeometry geometry(ClipbrushZoneTileEntity zone, int boundary, AxisAlignedBB field) {
        BoundaryGeometry[] cached = BOUNDARY_GEOMETRY.get(zone);
        if (cached == null) {
            cached = new BoundaryGeometry[ClipbrushZoneTileEntity.MAX_BOUNDARIES];
            BOUNDARY_GEOMETRY.put(zone, cached);
        }
        BoundaryGeometry geometry = cached[boundary];
        if (geometry != null && geometry.field == field) return geometry;
        geometry = new BoundaryGeometry(field);
        cached[boundary] = geometry;
        return geometry;
    }

    private static boolean wouldClip(AxisAlignedBB start, Vector3d requested, List<AxisAlignedBB> shapes) {
        double dy = clipAxis(start, shapes, requested.y, Direction.Axis.Y);
        AxisAlignedBB afterY = start.move(0.0D, dy, 0.0D);
        double dx = clipAxis(afterY, shapes, requested.x, Direction.Axis.X);
        AxisAlignedBB afterYX = afterY.move(dx, 0.0D, 0.0D);
        double dz = clipAxis(afterYX, shapes, requested.z, Direction.Axis.Z);
        return Math.abs(dx - requested.x) > EPSILON || Math.abs(dy - requested.y) > EPSILON
                || Math.abs(dz - requested.z) > EPSILON;
    }

    private static boolean entityTouchesOrEnters(AxisAlignedBB start, Vector3d requested,
                                               AxisAlignedBB field, List<AxisAlignedBB> shapes) {
        if (start == null || field == null) return false;
        Vector3d movement = requested == null ? Vector3d.ZERO : requested;
        AxisAlignedBB end = start.move(movement);
        if (start.intersects(field) || end.intersects(field)) return true;
        return wouldClip(start, movement, shapes);
    }

    private static boolean touchesConfiguredBoundary(AxisAlignedBB start, Vector3d requested,
                                                      List<AxisAlignedBB> shapes) {
        if (start == null || requested == null || shapes == null || shapes.isEmpty()) return false;
        AxisAlignedBB swept = start.expandTowards(requested.x, requested.y, requested.z).inflate(WALL_THICKNESS * 0.5D);
        for (AxisAlignedBB shape : shapes) {
            if (shape.intersects(swept)) return true;
        }
        return false;
    }

    private static void addBoundaryWalls(List<AxisAlignedBB> out, AxisAlignedBB field) {
        double h = WALL_THICKNESS * 0.5D;

        out.add(new AxisAlignedBB(field.minX - h, field.minY - h, field.minZ - h,
                field.minX + h, field.maxY + h, field.maxZ + h));
        out.add(new AxisAlignedBB(field.maxX - h, field.minY - h, field.minZ - h,
                field.maxX + h, field.maxY + h, field.maxZ + h));

        out.add(new AxisAlignedBB(field.minX - h, field.minY - h, field.minZ - h,
                field.maxX + h, field.minY + h, field.maxZ + h));
        out.add(new AxisAlignedBB(field.minX - h, field.maxY - h, field.minZ - h,
                field.maxX + h, field.maxY + h, field.maxZ + h));

        out.add(new AxisAlignedBB(field.minX - h, field.minY - h, field.minZ - h,
                field.maxX + h, field.maxY + h, field.minZ + h));
        out.add(new AxisAlignedBB(field.minX - h, field.minY - h, field.maxZ - h,
                field.maxX + h, field.maxY + h, field.maxZ + h));
    }

    private static final class PassageMovementClaim {
        private final ClipbrushZoneTileEntity zone;
        private final int boundary;
        private final ClipbrushPassage passage;
        private final Direction face;

        private PassageMovementClaim(ClipbrushZoneTileEntity zone, int boundary, ClipbrushPassage passage) {
            this.zone = zone;
            this.boundary = boundary;
            this.passage = passage;
            this.face = passage == null ? null : passage.getFace();
        }
    }

    private static final class BoundaryGeometry {
        private final AxisAlignedBB field;
        private final AxisAlignedBB broadphase;
        private final List<AxisAlignedBB> solid;
        private final List<AxisAlignedBB> shell;

        private BoundaryGeometry(AxisAlignedBB field) {
            this.field = field;
            this.broadphase = field.inflate(WALL_THICKNESS);
            this.solid = Collections.singletonList(field);
            ArrayList<AxisAlignedBB> shellWalls = new ArrayList<>(6);
            addBoundaryWalls(shellWalls, field);
            this.shell = Collections.unmodifiableList(shellWalls);
        }
    }

    private static double clipAxis(AxisAlignedBB moving, List<AxisAlignedBB> walls,
                                   double delta, Direction.Axis axis) {
        if (Math.abs(delta) < EPSILON) return delta;

        for (AxisAlignedBB wall : walls) {
            if (!overlapsOtherAxes(moving, wall, axis)) continue;

            double movingMin = min(moving, axis);
            double movingMax = max(moving, axis);
            double wallMin = min(wall, axis);
            double wallMax = max(wall, axis);

            if (delta > 0.0D && movingMax <= wallMin + EPSILON) {
                double distance = wallMin - movingMax;
                if (distance < delta) delta = Math.max(0.0D, distance);
            } else if (delta < 0.0D && movingMin >= wallMax - EPSILON) {
                double distance = wallMax - movingMin;
                if (distance > delta) delta = Math.min(0.0D, distance);
            }
        }
        return delta;
    }

    private static boolean overlapsOtherAxes(AxisAlignedBB a, AxisAlignedBB b, Direction.Axis excluded) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis == excluded) continue;
            if (max(a, axis) <= min(b, axis) + EPSILON || min(a, axis) >= max(b, axis) - EPSILON) {
                return false;
            }
        }
        return true;
    }

    private static double min(AxisAlignedBB box, Direction.Axis axis) {
        switch (axis) {
            case X: return box.minX;
            case Y: return box.minY;
            case Z: return box.minZ;
            default: return 0.0D;
        }
    }

    private static double max(AxisAlignedBB box, Direction.Axis axis) {
        switch (axis) {
            case X: return box.maxX;
            case Y: return box.maxY;
            case Z: return box.maxZ;
            default: return 0.0D;
        }
    }
}
