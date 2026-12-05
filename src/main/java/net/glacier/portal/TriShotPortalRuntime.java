package net.glacier.portal;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.item.TriShotPortalGun;
import net.glacier.network.GlacierNetwork;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.BlockRayTraceResult;
import net.portalmod.core.math.Vec3;
import net.portalmod.common.sorted.portal.ClientPortalManager;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portal.ITeleportable2;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunAnimation;
import net.portalmod.common.sorted.portalgun.SPortalGunAnimationPacket;
import net.portalmod.core.init.PacketInit;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime-safe Tri-Shot bridge that never requires replacing PortalMod classes.
 *
 * Portal 1/2 keep PortalMod's original gun UUID and PRIMARY/SECONDARY pair.
 * Portal 3 is stored as PRIMARY on a deterministic companion UUID. Directed
 * routing is supplied by a PortalEntity mixin:
 *   root PRIMARY   -> root SECONDARY
 *   root SECONDARY -> companion PRIMARY
 *   companion PRIMARY -> root PRIMARY
 */
public final class TriShotPortalRuntime {
    /** Marker carried in PortalMod's existing SHOOT_PORTAL packet data field. */
    public static final int TERTIARY_PACKET_MAGIC = 0x47543331; // "GT31"

    // Non-zero reversible masks. Applying companionUuid twice returns the root.
    private static final long UUID_MSB_MASK = 0x476C616369657254L; // "GlacierT"
    private static final long UUID_LSB_MASK = 0x726953686F743031L; // "riShot01"

    /**
     * Runtime ownership marker for Tri-Shot root UUIDs. This is deliberately
     * separate from portal existence so a missing forward destination closes
     * that edge instead of falling back to PortalMod's bidirectional pair.
     */
    private static final Set<UUID> TRI_SHOT_ROOTS =
            Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());

    /**
     * Authoritative roots learned on the logical server. Kept separate from
     * TRI_SHOT_ROOTS because an integrated client shares the same JVM/statics
     * and may register a held gun client-side before the server sees it.
     */
    private static final Set<UUID> SERVER_TRI_SHOT_ROOTS =
            Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());


    private enum PlacementRole {
        NONE, PRIMARY, SECONDARY, TERTIARY
    }

    private static final class PlacementContext {
        final UUID root;
        final PlacementRole role;
        final boolean override;
        final boolean overwriteForeignPortals;

        PlacementContext(UUID root, PlacementRole role, boolean override, boolean overwriteForeignPortals) {
            this.root = root;
            this.role = role;
            this.override = override;
            this.overwriteForeignPortals = overwriteForeignPortals;
        }
    }

    /** Only armed while PortalPlacer is solving one Tri-Shot placement on this thread. */
    private static final ThreadLocal<PlacementContext> ACTIVE_PLACEMENT = new ThreadLocal<>();

    private TriShotPortalRuntime() {}

    public static void registerRoot(UUID root) {
        if (root != null) {
            TRI_SHOT_ROOTS.add(root);
        }
    }

    /**
     * Registers a root as server-authoritative and broadcasts it once to every
     * connected Glacier client. The separate server set prevents an integrated
     * client's earlier local registration from suppressing the broadcast.
     */
    public static void registerServerRootAndBroadcast(UUID root) {
        if (root == null) {
            return;
        }
        TRI_SHOT_ROOTS.add(root);
        if (SERVER_TRI_SHOT_ROOTS.add(root)) {
            GlacierNetwork.broadcastTriShotRoot(root);
        }
    }

    /** Remove a stale client/local Tri-Shot identity without touching unrelated portal data. */
    public static void unregisterRoot(UUID root) {
        if (root != null) TRI_SHOT_ROOTS.remove(root);
    }

    /** Server-authoritative removal used when a normal Portal Gun reclaims a UUID. */
    public static void unregisterServerRootAndBroadcast(UUID root) {
        if (root == null) return;
        TRI_SHOT_ROOTS.remove(root);
        if (SERVER_TRI_SHOT_ROOTS.remove(root)) {
            GlacierNetwork.broadcastTriShotRootRemoval(root);
        }
    }

    /** Snapshot used when a client joins after Tri-Shot roots already exist. */
    public static java.util.Set<UUID> serverRootsSnapshot() {
        return new java.util.HashSet<>(SERVER_TRI_SHOT_ROOTS);
    }

    public static boolean isRegisteredRoot(UUID root) {
        return root != null && TRI_SHOT_ROOTS.contains(root);
    }

    /** Snapshot used by optional integrations such as CPGS relay sync. */
    public static java.util.Set<UUID> registeredRootsSnapshot() {
        return new java.util.HashSet<>(TRI_SHOT_ROOTS);
    }

    public static UUID companionUuid(UUID root) {
        return new UUID(root.getMostSignificantBits() ^ UUID_MSB_MASK,
                root.getLeastSignificantBits() ^ UUID_LSB_MASK);
    }

    /**
     * Arms a tiny logical-identity bridge while PortalMod performs one Tri-Shot
     * placement. Geometry remains 100% PortalMod-native. The bridge is only used
     * where PortalPlacer asks whether an already-placed portal belongs to the same
     * gun for bumping / foreign-overwrite purposes.
     */
    public static void beginPlacement(UUID gunUuid, PortalEnd end,
                                      boolean override, boolean overwriteForeignPortals) {
        PlacementContext context = placementContext(gunUuid, end, override, overwriteForeignPortals);
        if (context == null) {
            ACTIVE_PLACEMENT.remove();
        } else {
            ACTIVE_PLACEMENT.set(context);
        }
    }

    public static void endPlacement() {
        ACTIVE_PLACEMENT.remove();
    }

    @Nullable
    private static PlacementContext placementContext(UUID gunUuid, PortalEnd end,
                                                     boolean override, boolean overwriteForeignPortals) {
        if (gunUuid == null || end == null) {
            return null;
        }

        if (isRegisteredRoot(gunUuid)) {
            if (end == PortalEnd.PRIMARY) {
                return new PlacementContext(gunUuid, PlacementRole.PRIMARY, override, overwriteForeignPortals);
            }
            if (end == PortalEnd.SECONDARY) {
                return new PlacementContext(gunUuid, PlacementRole.SECONDARY, override, overwriteForeignPortals);
            }
        }

        UUID possibleRoot = companionUuid(gunUuid);
        if (end == PortalEnd.PRIMARY && isRegisteredRoot(possibleRoot)) {
            return new PlacementContext(possibleRoot, PlacementRole.TERTIARY, override, overwriteForeignPortals);
        }

        return null;
    }

    /**
     * True only for another portal belonging to the same logical Tri-Shot gun.
     * Root PRIMARY/SECONDARY live under the real gun UUID; Tertiary lives under
     * the deterministic companion UUID. PortalPlacer must treat those UUIDs as
     * one device for its existing same-gun bump/overwrite rules, but we do NOT
     * add any custom collision boxes or placement geometry here.
     */
    public static boolean isActivePlacementLogicalSibling(@Nullable PortalEntity portal) {
        PlacementContext context = ACTIVE_PLACEMENT.get();
        if (context == null || portal == null || !portal.isAlive()) {
            return false;
        }

        UUID uuid = portal.getGunUUID();
        if (context.root.equals(uuid)) {
            return true;
        }
        return companionUuid(context.root).equals(uuid);
    }

    /**
     * PortalMod's normal player-shot rule with allowPortalOverwrite enabled is:
     * foreign portals are evicted, same-gun portals still bump. The companion
     * UUID must therefore be promoted into the bump set exactly like the second
     * portal of a normal gun. Autoportal override remains untouched.
     */
    public static boolean shouldForceLogicalSiblingIntoBumpSet(@Nullable PortalEntity portal) {
        PlacementContext context = ACTIVE_PLACEMENT.get();
        return context != null
                && !context.override
                && context.overwriteForeignPortals
                && isActivePlacementLogicalSibling(portal);
    }

    /**
     * Prevent the final foreign-portal eviction pass from deleting a logical
     * Tri-Shot sibling. This mirrors PortalMod's existing same-gun exemption.
     */
    public static boolean shouldProtectLogicalSiblingFromForeignOverwrite(@Nullable PortalEntity portal) {
        PlacementContext context = ACTIVE_PLACEMENT.get();
        return context != null
                && !context.override
                && context.overwriteForeignPortals
                && isActivePlacementLogicalSibling(portal);
    }

    /**
     * A directed Tri-Shot destination may be closed for ENTRY while still being
     * a valid EXIT from the previous portal. After PortalMod finishes its full
     * recursive teleport pass, move the entity/camera center a tiny distance in
     * front of that closed exit plane. This avoids a one-frame wall/black-screen
     * clip without making the destination traversable in reverse.
     */
    public static void ensureClosedDestinationExitClearance(Entity entity) {
        if (entity == null || !(entity instanceof ITeleportable2)) {
            return;
        }

        ITeleportable2 teleportable = (ITeleportable2) entity;
        if (!teleportable.hasJustUsedPortal()) {
            return;
        }

        Entity rawPortal = entity.level.getEntity(teleportable.getJustUsedPortal());
        if (!(rawPortal instanceof PortalEntity)) {
            return;
        }

        PortalEntity destination = (PortalEntity) rawPortal;
        if (!hasCustomRoute(destination) || destination.isOpen()) {
            return;
        }

        final double minimumClearance = 0.08D;
        Vector3d center = entity.getBoundingBox().getCenter();
        Vec3 normal = new Vec3(destination.getNormal());
        double signedDistance = new Vec3(center).sub(destination.position()).dot(destination.getNormal());
        if (signedDistance >= minimumClearance) {
            return;
        }

        Vec3 offset = normal.mul(minimumClearance - signedDistance);
        AxisAlignedBB shiftedBox = entity.getBoundingBox().move(offset.x, offset.y, offset.z);
        entity.setPosAndOldPos(entity.getX() + offset.x, entity.getY() + offset.y, entity.getZ() + offset.z);
        entity.setBoundingBox(shiftedBox);
    }

    /** Server-only: place Portal 3 as PRIMARY on the deterministic companion UUID. */
    public static void placeTertiary(ServerPlayerEntity player, BlockRayTraceResult ray) {
        ItemStack realGun = player.getMainHandItem();
        if (!(realGun.getItem() instanceof TriShotPortalGun)) {
            return;
        }

        CompoundNBT realNbt = realGun.getOrCreateTag();
        if (!PortalGunHammerConfiguration.isShotAllowed(realGun, PortalGunHammerConfiguration.TERTIARY)) {
            return;
        }

        PortalGun.addUUID(realGun);
        Optional<UUID> rootOptional = PortalGun.getUUID(realGun);
        if (!rootOptional.isPresent()) {
            return;
        }

        UUID rootUuid = rootOptional.get();
        registerServerRootAndBroadcast(rootUuid);
        UUID tertiaryUuid = companionUuid(rootUuid);

        // PortalGun.placePortal will animate the proxy/companion UUID, which has
        // no physical gun item on the client. Also animate the real Tri-Shot UUID
        // so the held gun visibly fires when Portal 3 is shot.
        PacketInit.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player),
                new SPortalGunAnimationPacket(rootUuid, PortalGunAnimation.SHOOT));

        ItemStack proxy = realGun.copy();
        CompoundNBT proxyNbt = proxy.getOrCreateTag();
        proxyNbt.putUUID("gunUUID", tertiaryUuid);
        proxyNbt.putString("LeftColor", TriShotPortalGun.getTertiaryDyeColour(realNbt).getName());
        proxyNbt.putString("RightColor", TriShotPortalGun.getTertiaryDyeColour(realNbt).getName());
        proxyNbt.putString("Locked", "None");

        // Portal 3 is represented internally as PRIMARY on the deterministic companion UUID.
        // The proxy is copied from the real Tri-Shot, so it also inherits Glacier's user-facing
        // fire masks. If Primary/Secondary are locked and Tertiary is the only allowed shot,
        // PortalGunChannelLockMixin would otherwise see this internal PRIMARY placement and
        // cancel it. The real gun's TERTIARY permission was already checked above; the proxy
        // must therefore be neutral so PortalMod can perform the internal placement normally.
        proxyNbt.remove(PortalGunHammerConfiguration.FIRE_MASK_NBT);
        proxyNbt.remove(PortalGunHammerConfiguration.ZONE_LOCK_MASK_NBT);

        ClipbrushZoneManager.beginTertiaryPortalShot();
        try {
            PortalGun.placePortal(player, player.level, PortalEnd.PRIMARY, proxy, ray);
        } finally {
            ClipbrushZoneManager.endPortalShot();
        }
        // Keep a distinct last-shot marker for Glacier-side UI/render work. Vanilla
        // PortalMod ignores values other than its normal primary/secondary states.
        realNbt.putInt("LastPortal", 2);
    }

    private enum RouteRole {
        NONE, PRIMARY, SECONDARY, TERTIARY
    }

    /**
     * Resolves a portal's directed Tri-Shot role without ever using
     * PortalEnd.other(). A registered root UUID owns BOTH native PortalMod
     * ends even when the next portal has not been placed yet.
     */
    private static RouteRole routeRole(PortalEntity portal) {
        if (portal == null || portal.getGunUUID() == null) {
            return RouteRole.NONE;
        }

        UUID uuid = portal.getGunUUID();
        PortalEnd end = portal.getEnd();

        if (isRegisteredRoot(uuid)) {
            if (end == PortalEnd.PRIMARY) return RouteRole.PRIMARY;
            if (end == PortalEnd.SECONDARY) return RouteRole.SECONDARY;
        }

        UUID possibleRoot = companionUuid(uuid);
        if (end == PortalEnd.PRIMARY && isRegisteredRoot(possibleRoot)) {
            return RouteRole.TERTIARY;
        }

        // Recovery fallback for an already-complete three-portal set loaded
        // before its gun stack has had a chance to register this session.
        if (end == PortalEnd.SECONDARY
                && hasPortal(portal, companionUuid(uuid), PortalEnd.PRIMARY)) {
            return RouteRole.SECONDARY;
        }
        if (end == PortalEnd.PRIMARY
                && hasPortal(portal, uuid, PortalEnd.SECONDARY)
                && hasPortal(portal, companionUuid(uuid), PortalEnd.PRIMARY)) {
            return RouteRole.PRIMARY;
        }
        if (end == PortalEnd.PRIMARY
                && !hasPortal(portal, uuid, PortalEnd.SECONDARY)
                && hasPortal(portal, possibleRoot, PortalEnd.PRIMARY)
                && hasPortal(portal, possibleRoot, PortalEnd.SECONDARY)) {
            return RouteRole.TERTIARY;
        }

        return RouteRole.NONE;
    }

    public static boolean hasCustomRoute(PortalEntity portal) {
        return routeRole(portal) != RouteRole.NONE;
    }

    /** True only for the logical third/Tertiary portal. */
    public static boolean isTertiaryPortal(PortalEntity portal) {
        return routeRole(portal) == RouteRole.TERTIARY;
    }

    /** Returns 1=Primary, 2=Secondary, 3=Tertiary, or 0 for a non-Tri-Shot portal. */
    public static int getTriShotPortalSlot(PortalEntity portal) {
        RouteRole role = routeRole(portal);
        if (role == RouteRole.PRIMARY) return 1;
        if (role == RouteRole.SECONDARY) return 2;
        if (role == RouteRole.TERTIARY) return 3;
        return 0;
    }

    /**
     * Returns the canonical Tri-Shot root UUID for any portal that Glacier can
     * identify as belonging to the device. Portal 1/2 already use the root;
     * Portal 3 uses the reversible companion UUID and is mapped back here.
     *
     * This is intentionally public for optional integrations such as CPGS,
     * which key portal appearance by gun UUID and therefore need all three
     * logical ends to resolve as one device.
     */
    @Nullable
    public static UUID getRootUuidForPortal(PortalEntity portal) {
        RouteRole role = routeRole(portal);
        if (role == RouteRole.PRIMARY || role == RouteRole.SECONDARY) {
            return portal != null ? portal.getGunUUID() : null;
        }
        if (role == RouteRole.TERTIARY && portal != null && portal.getGunUUID() != null) {
            return companionUuid(portal.getGunUUID());
        }
        return null;
    }

    @Nullable
    public static PortalEntity getCustomDestination(PortalEntity portal) {
        RouteRole role = routeRole(portal);
        if (role == RouteRole.NONE) {
            return null;
        }

        UUID uuid = portal.getGunUUID();
        switch (role) {
            case PRIMARY:
                return getPortal(portal, uuid, PortalEnd.SECONDARY);
            case SECONDARY:
                return getPortal(portal, companionUuid(uuid), PortalEnd.PRIMARY);
            case TERTIARY:
                return getPortal(portal, companionUuid(uuid), PortalEnd.PRIMARY);
            default:
                return null;
        }
    }

    public static boolean customDestinationExists(PortalEntity portal) {
        RouteRole role = routeRole(portal);
        if (role == RouteRole.NONE) {
            return false;
        }

        UUID uuid = portal.getGunUUID();
        switch (role) {
            case PRIMARY:
                return hasFullOrPartial(portal, uuid, PortalEnd.SECONDARY);
            case SECONDARY:
                return hasFullOrPartial(portal, companionUuid(uuid), PortalEnd.PRIMARY);
            case TERTIARY:
                return hasFullOrPartial(portal, companionUuid(uuid), PortalEnd.PRIMARY);
            default:
                return false;
        }
    }

    private static boolean hasPortal(PortalEntity context, UUID uuid, PortalEnd end) {
        if (context.level != null && context.level.isClientSide) {
            return ClientPortalManager.getInstance().hasFullOrPartial(uuid, end);
        }
        return PortalManager.getInstance().has(uuid, end);
    }

    private static boolean hasFullOrPartial(PortalEntity context, UUID uuid, PortalEnd end) {
        if (context.level != null && context.level.isClientSide) {
            return ClientPortalManager.getInstance().hasFullOrPartial(uuid, end);
        }
        return PortalManager.getInstance().has(uuid, end);
    }

    @Nullable
    private static PortalEntity getPortal(PortalEntity context, UUID uuid, PortalEnd end) {
        if (context.level != null && context.level.isClientSide) {
            return ClientPortalManager.getInstance().get(uuid, end);
        }
        return PortalManager.getInstance().get(uuid, end);
    }
}
