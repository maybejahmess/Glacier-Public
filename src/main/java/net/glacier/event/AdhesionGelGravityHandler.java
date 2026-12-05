package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.BlockInit;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.gel.AbstractGelBlock;
import net.portalmod.common.sorted.portal.PortalEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Server-side player Adhesion Gel controller. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AdhesionGelGravityHandler {
    private static final String ACTIVE_TAG = "GlacierAdhesionGelActive";

    /** Numerical tolerance for the gravity-facing side of the player hitbox resting on the backing-block plane. */
    private static final double SUPPORT_NORMAL_EPSILON = 0.16D;
    /** Small tile-edge allowance so floating-point jitter cannot open seams. */
    private static final double SUPPORT_TANGENT_EPSILON = 0.025D;
    /** Shallow region used only to acquire a painted face from normal movement. */
    private static final double FACE_CONTACT_DEPTH = 0.14D;
    /** Corner transfers use a much wider foot/contact envelope than normal acquisition. */
    private static final double CORNER_TRANSFER_REACH = 0.42D;
    /** A three-face convex vertex needs more room than an normal 90-degree edge. */
    private static final double TRI_CORNER_TRANSFER_REACH = 0.68D;
    /** A missed support sample may survive briefly, but never teleports the player. */
    private static final int SUPPORT_MISS_GRACE_TICKS = 2;
    private static final double SUPPORT_MISS_TANGENT_ALLOWANCE = 0.10D;
    private static final double SUPPORT_MISS_NORMAL_ALLOWANCE = 0.24D;
    /** Connected perpendicular faces may meet within this seam corridor. */
    private static final double CONNECTED_FACE_EPSILON = 0.10D;
    /** Movement intent is kept across short client/FPS hitches. */
    private static final long CLIENT_MOVEMENT_TIMEOUT_TICKS = 20L;
    private static final long CLIENT_JUMP_TIMEOUT_TICKS = 3L;
    /** Jump needs only a tiny anti-regrab guard so the jump can leave the surface. */
    private static final long JUMP_DETACH_TICKS = 4L;
    /** Walking/falling off Adhesion gets a short reattach delay so Gravity Mod can clear the old face. */
    private static final long FALL_OFF_DETACH_TICKS = 10L;
    /** Prevent immediate A->B->A corner ping-pong after a real transfer. */
    private static final long REVERSE_LOCK_TICKS = 4L;
    /** Portal exits may acquire a painted leading face during this window. */
    private static final long PORTAL_CONTACT_WINDOW_TICKS = 20L;
    private static final double MIN_PORTAL_NORMAL_SPEED = 0.02D;
    /** Leave the reshaped player a hair outside the backing block after pivot. */
    private static final double PIVOT_PLANE_EPSILON = 0.0015D;
    /** Small Portal-style carry onto an normal top after leaving a gel wall. */
    private static final double BARE_TOP_FORWARD_NUDGE = 0.09D;

    private static final Map<PlayerEntity, Long> DETACH_UNTIL = new WeakHashMap<>();
    private static final Map<PlayerEntity, Surface> ACTIVE_SURFACE = new WeakHashMap<>();
    private static final Map<PlayerEntity, Integer> SUPPORT_MISS_COUNT = new WeakHashMap<>();
    private static final Map<PlayerEntity, Direction> PREVIOUS_DIRECTION = new WeakHashMap<>();
    private static final Map<PlayerEntity, Long> REVERSE_LOCK_UNTIL = new WeakHashMap<>();
    /** Candidate authorized by the pre-movement sweep before the old face is lost. */
    private static final Map<PlayerEntity, Surface> PENDING_TRANSITION = new WeakHashMap<>();
    private static final Map<PlayerEntity, AxisAlignedBB> TICK_START_BOX = new WeakHashMap<>();
    private static final Map<PlayerEntity, ClientMovementInput> CLIENT_INPUT = new WeakHashMap<>();
    private static final Map<PlayerEntity, PortalExitContact> PORTAL_EXIT = new WeakHashMap<>();
    /**
     * PortalMod transforms player position/velocity inside Entity#move.  If Adhesion owned a
     * non-DOWN gravity direction when that teleport happened, defer the Gravity Mod reset until
     * PlayerTick END so Glacier cannot perturb PortalMod's in-progress teleport calculation.
     */
    private static final Map<PlayerEntity, Boolean> PORTAL_GRAVITY_RESET_PENDING = new WeakHashMap<>();
    /** A jump that caused a ceiling attachment must be released before it can detach Adhesion again. */
    private static final Map<PlayerEntity, Boolean> JUMP_REARM_REQUIRED = new WeakHashMap<>();
    /** Bare wall-top exits are committed after movement, never from inside Gravity Mod's move solver. */
    private static final Map<PlayerEntity, BareTopDismount> PENDING_BARE_TOP_DISMOUNT = new WeakHashMap<>();

    /** Exact painted surface and collision-checked anchor for the current GravityAPI pivot. */
    private static final Map<PlayerEntity, Surface> PIVOT_TARGET = new WeakHashMap<>();
    private static final Map<PlayerEntity, Vector3d> PIVOT_ANCHOR = new WeakHashMap<>();

    private AdhesionGelGravityHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        PlayerEntity player = event.player;
        if (player == null || player.level == null || player.level.isClientSide) return;

        if (event.phase == TickEvent.Phase.START) {
            TICK_START_BOX.put(player, player.getBoundingBox());
            return;
        }
        if (event.phase != TickEvent.Phase.END) return;

        if (!player.isAlive() || player.isSpectator()) {
            clearPlayerState(player, true);
            return;
        }

        long now = player.level.getGameTime();

        // A successful portal traversal is detected while PortalMod is still inside Entity#move.
        // Reset Adhesion-owned gravity only now, after that movement/velocity transform is complete,
        // and restore the exact world-space velocity afterward.  This returns players to normal
        // DOWN gravity without stealing portal momentum.
        if (Boolean.TRUE.equals(PORTAL_GRAVITY_RESET_PENDING.remove(player))) {
            resetGravityToDownPreservingWorldMomentum(player);
        }

        boolean active = isAdhesionControlled(player);

        // Jump is the explicit release action only while Adhesion already owns the
        // player. An ordinary DOWN-gravity player jumping upward into ceiling Adhesion
        // must continue through acquisition instead of being returned early here.
        if (active && shouldDetachForJump(player, now)) {
            beginJumpDetach(player, now);
            return;
        }

        Long detachUntil = DETACH_UNTIL.get(player);
        if (detachUntil != null) {
            if (now <= detachUntil) {
                if (isAdhesionControlled(player)) releaseToDown(player);
                return;
            }
            DETACH_UNTIL.remove(player);
        }

        // A real bare wall-top exit is detected from the pre-movement sweep but committed here, after Entity#move has finished.
        BareTopDismount pendingBareTop = PENDING_BARE_TOP_DISMOUNT.remove(player);
        if (active && pendingBareTop != null) {
            Direction liveDirection = GravityModCompat.getDirection(player);
            if (liveDirection == pendingBareTop.direction
                    && isSurfaceStillPainted(player, pendingBareTop.surface)) {
                exitBareWallTopLikeGelCorner(
                        player, pendingBareTop.surface,
                        pendingBareTop.direction, pendingBareTop.tangentMovement);
                return;
            }
        }

        Direction currentDirection = GravityModCompat.getDirection(player);
        AxisAlignedBB liveBox = player.getBoundingBox();
        AxisAlignedBB startBox = TICK_START_BOX.get(player);
        Vector3d intent = gravityRelativeMovementIntent(player, now);

        // An open PortalMod portal always owns the shared surface.  Adhesion gravity is
        // local to the coated surface, so approaching/leaving that surface through a portal must
        // return the player to normal DOWN gravity.  Preserve the exact world-space velocity so
        // this handoff cannot reduce a PortalMod fling or a Faith Plate launch.
        if (active && openPortalIntersectsMovement(
                player, startBox == null ? liveBox : startBox, player.getDeltaMovement())) {
            resetGravityToDownPreservingWorldMomentum(player);
            releaseAdhesionPreservingGravity(player);
            // Do not impose a time-based no-attach window here. The occupied portal
            // face itself is filtered by isCoveredByOpenPortal(), while a different
            // Adhesion face hit immediately after the teleport/launch must remain valid.
            return;
        }

        if (active) {
            Surface remembered = ACTIVE_SURFACE.get(player);

            // Do not force a stale remembered direction back onto a player if another system has legitimately moved/retargeted them.
            Surface liveSupport = findStrictSupport(player, liveBox, currentDirection);
            if (liveSupport != null) {
                ACTIVE_SURFACE.put(player, liveSupport);
                SUPPORT_MISS_COUNT.remove(player);
                remembered = liveSupport;
            }

            // The pre-movement clamp can see a connected face before Gravity Mod moves the player across the old edge.
            Surface pending = PENDING_TRANSITION.remove(player);
            if (pending != null
                    && pending.direction != currentDirection
                    && isSurfaceStillPainted(player, pending)
                    && (remembered == null || surfacesConnected(remembered, pending))
                    && pendingTransitionStillRelevant(player, remembered, pending, liveBox, currentDirection)) {
                if (applySurface(player, pending, now)) return;
            }

            Surface transition = findTransitionSurface(
                    player, remembered, liveSupport, startBox, liveBox,
                    currentDirection, intent, now);
            if (transition != null && transition.direction != currentDirection) {
                if (applySurface(player, transition, now)) return;
            }

            if (liveSupport != null) {
                player.fallDistance = 0.0F;
                return;
            }

            // Strict support now uses the complete gravity-facing body footprint for both
            // standing and crouching. Keep the crouch-specific fallback only for its slightly
            // looser normal-distance allowance while creeping over an edge.
            if (crouchedBodyStillOverSupportedFace(player, remembered, liveBox, currentDirection)) {
                SUPPORT_MISS_COUNT.remove(player);
                player.fallDistance = 0.0F;
                return;
            }

            // Never rubber-band a player back to gel after support is lost.
            if (shouldGraceTransientSupportMiss(
                    player, remembered, startBox, liveBox, currentDirection)) {
                int misses = SUPPORT_MISS_COUNT.getOrDefault(player, 0) + 1;
                if (misses <= SUPPORT_MISS_GRACE_TICKS) {
                    SUPPORT_MISS_COUNT.put(player, misses);
                    player.fallDistance = 0.0F;
                    return;
                }
            }
            SUPPORT_MISS_COUNT.remove(player);
            beginLostSurfaceDetach(player, currentDirection, now);
            return;
        }

        // A PortalMod exit can launch the player's HEAD directly into a painted ceiling
        // before ordinary input/velocity sampling sees the impact. Consume the explicit
        // exit movement first so portal flings use the same head-contact rule as jumps
        // and faith plates instead of being lost to the post-collision zero velocity.
        Surface portalImpact = findPortalImpactSurface(player, liveBox, now);
        if (portalImpact != null) {
            PORTAL_EXIT.remove(player);
            if (applySurface(player, portalImpact, now)) return;
        }

        // Walking onto floor gel (or gel matching an externally supplied gravity) activates Adhesion without changing direction.
        Surface directSupport = findStrictSupport(player, liveBox, currentDirection);
        if (directSupport != null) {
            setAdhesionControlled(player, true);
            ACTIVE_SURFACE.put(player, directSupport);
            SUPPORT_MISS_COUNT.remove(player);
            player.fallDistance = 0.0F;
            return;
        }

        // Walking into a coated wall uses the gravity-relative lower body plus synchronized movement intent.
        Surface acquired = findAcquisitionSurface(
                player, startBox, liveBox, currentDirection, intent);
        if (acquired != null) {
            applySurface(player, acquired, now);
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntityLiving() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) event.getEntityLiving();
        if (player.level == null || player.level.isClientSide) return;
        if (!isAdhesionControlled(player)) return;
        long now = player.level.getGameTime();
        if (!shouldDetachForJump(player, now)) return;
        beginJumpDetach(player, now);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        clearPlayerState(event.getPlayer(), true);
    }

    /** Called by the existing client input packet. */
    public static void updateClientMovementInput(ServerPlayerEntity player,
                                                 float strafe,
                                                 float forward,
                                                 boolean jumping) {
        if (player == null || player.level == null) return;
        CLIENT_INPUT.put(player, new ClientMovementInput(
                MathHelper.clamp(strafe, -1.0F, 1.0F),
                MathHelper.clamp(forward, -1.0F, 1.0F),
                jumping,
                player.level.getGameTime()));
    }

    /**
     * Called only after PortalMod confirms a successful player teleport.  A portal crossing must
     * end Adhesion's ownership, including any wall/ceiling gravity it supplied, but Gravity Mod's
     * direction change is deliberately deferred until PlayerTick END.  PortalMod is still inside
     * Entity#move here, so changing gravity at this exact callback could corrupt its transformed
     * movement vector.
     */
    public static void onPortalTraversal(PlayerEntity player) {
        if (player == null || player.level == null) return;

        if (isAdhesionControlled(player)) {
            PORTAL_GRAVITY_RESET_PENDING.put(player, Boolean.TRUE);
        }

        releaseAdhesionPreservingGravity(player);
        PORTAL_EXIT.remove(player);

        // No global post-portal detach/reacquire timer: a portal fling must still be able
        // to acquire a DIFFERENT painted ceiling/wall immediately after the reset.
    }

    /** True only when Adhesion actually has a reason to observe this portal crossing. */
    public static boolean shouldTrackPortalExit(PlayerEntity player) {
        if (player == null || player.level == null) return false;
        if (isAdhesionControlled(player)) return true;
        AxisAlignedBB around = player.getBoundingBox().inflate(1.35D);
        int minX = MathHelper.floor(around.minX);
        int minY = MathHelper.floor(around.minY);
        int minZ = MathHelper.floor(around.minZ);
        int maxX = MathHelper.floor(around.maxX);
        int maxY = MathHelper.floor(around.maxY);
        int maxZ = MathHelper.floor(around.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (player.level.getBlockState(pos).getBlock() == BlockInit.ADHESION_GEL.get()) return true;
        }
        return false;
    }

    /** Called after PortalMod reports a successful server-side player teleport. */
    public static void markPortalExit(PlayerEntity player, Vector3d movement) {
        if (player == null || player.level == null || player.level.isClientSide
                || movement == null || !isFinite(movement) || !shouldTrackPortalExit(player)) return;
        PORTAL_EXIT.put(player, new PortalExitContact(
                player.getBoundingBox(), movement, player.level.getGameTime()));
    }

    /** PortalMod's local-player teleport is client-predicted, so the server may receive the portal marker before the vanilla movement packet. */
    public static void markPredictedPortalExit(PlayerEntity player, Vector3d movement) {
        if (player == null || player.level == null || player.level.isClientSide
                || movement == null || !isFinite(movement)) return;
        PORTAL_EXIT.put(player, new PortalExitContact(
                null, movement, player.level.getGameTime()));
    }

    /** Pre-collision edge glue used by AdhesionGelMovementClampMixin. */
    public static Vector3d clampAdhesionMovement(PlayerEntity player, Vector3d requested) {
        if (player == null || requested == null || player.level == null
                || player.level.isClientSide || !isAdhesionControlled(player)) {
            return null;
        }

        long now = player.level.getGameTime();
        if (hasFreshJumpIntent(player, now)) return null;

        Direction currentDirection = GravityModCompat.getDirection(player);
        AxisAlignedBB startBox = player.getBoundingBox();
        // If movement is entering an open portal on the same coated face, let PortalMod process
        // traversal before Adhesion's edge/corner clamp rewrites the vector.
        if (openPortalIntersectsMovement(player, startBox, requested)) return null;
        Surface startSupport = findStrictSupport(player, startBox, currentDirection);
        // Strict support uses the full gravity-facing hitbox footprint for every player now.
        // Crouching retains its extra fallback only for the slightly looser normal-distance
        // allowance used while creeping at an edge.
        if (startSupport == null && player.isShiftKeyDown()) {
            Surface remembered = ACTIVE_SURFACE.get(player);
            if (crouchedBodyStillOverSupportedFace(player, remembered, startBox, currentDirection)) {
                startSupport = remembered;
            }
        }
        if (startSupport == null) return null;

        Vector3d local = GravityModCompat.worldToLocal(player, requested);
        // Local +Y is away from the gravity surface.
        double localY = Math.min(local.y, 0.0D);

        Vector3d tangentWorld = GravityModCompat.localToWorld(
                player, new Vector3d(local.x, 0.0D, local.z));
        AxisAlignedBB projectedEnd = startBox.move(tangentWorld);

        Surface endSupport = findStrictSupport(player, projectedEnd, currentDirection);

        /* A sideways player climbing a wall reaches the physical top lip with the leading edge of their 0.6-block body before the gravity-foot. */
        boolean approachingBareTopLip = isApproachingBareWallTop(
                player, startSupport, currentDirection, projectedEnd, tangentWorld);

        // At a real lip, search for a painted top face even while the old foot center technically still has support.
        Surface connected = (endSupport == null || approachingBareTopLip)
                ? findConnectedSurfaceAlongSweep(
                player, startSupport, startBox, projectedEnd, currentDirection, tangentWorld)
                : null;
        if (connected != null) {
            PENDING_BARE_TOP_DISMOUNT.remove(player);
            if (connected.direction != currentDirection) {
                PENDING_TRANSITION.put(player, connected);
            } else {
                PENDING_TRANSITION.remove(player);
            }
            return GravityModCompat.localToWorld(
                    player, new Vector3d(local.x, localY, local.z));
        }

        if (approachingBareTopLip) {
            Surface paintedTop = paintedTopSurface(player, startSupport);
            if (paintedTop != null) {
                // The broad corner sweep can miss the exact one-tick lip sample during a hitch.
                PENDING_TRANSITION.put(player, paintedTop);
                return GravityModCompat.localToWorld(
                        player, new Vector3d(local.x, localY, local.z));
            }

            // Do not change gravity from inside maybeBackOffFromEdge.
            PENDING_BARE_TOP_DISMOUNT.put(player, new BareTopDismount(
                    startSupport, currentDirection, tangentWorld));
            PENDING_TRANSITION.remove(player);
            return GravityModCompat.localToWorld(
                    player, new Vector3d(local.x, localY, local.z));
        }

        if (endSupport != null) {
            PENDING_BARE_TOP_DISMOUNT.remove(player);
            PENDING_TRANSITION.remove(player);
            return GravityModCompat.localToWorld(
                    player, new Vector3d(local.x, localY, local.z));
        }
        PENDING_BARE_TOP_DISMOUNT.remove(player);
        PENDING_TRANSITION.remove(player);

        // Generic bare edges use the actual gravity-facing body footprint. Crouching may move
        // right up to an edge, but Adhesion cannot keep holding once the player's body has really
        // left the painted tile.
        if (!bodyOverlapsFaceTile(projectedEnd, startSupport, SUPPORT_TANGENT_EPSILON)) {
            // Do not detach from the projected box.  Vanilla sneak-edge movement is allowed to
            // carry the player's real body all the way to (and fractionally beyond) the lip.
            // The post-move live-box check above is authoritative: Adhesion releases only after
            // the body actually stops overlapping the painted face.  Detaching here used to
            // change gravity before Entity#move consumed this request, which made crouching stop
            // short of the physical edge.
            return GravityModCompat.localToWorld(
                    player, new Vector3d(local.x, localY, local.z));
        }

        // Some of the body still overlaps the painted tile, so keep the requested tangent movement.
        return GravityModCompat.localToWorld(
                player, new Vector3d(local.x, localY, local.z));
    }

    /** True only at the actual WORLD-TOP end of a vertical painted wall. */
    private static boolean isApproachingBareWallTop(PlayerEntity player,
                                                    Surface wallSurface,
                                                    Direction currentDirection,
                                                    AxisAlignedBB projectedBox,
                                                    Vector3d tangentMovement) {
        if (player == null || player.level == null || wallSurface == null
                || currentDirection == null || projectedBox == null || tangentMovement == null) {
            return false;
        }
        if (currentDirection.getAxis() == Direction.Axis.Y) return false;
        if (wallSurface.direction != currentDirection) return false;
        if (tangentMovement.y <= 0.005D) return false;

        // Never mistake the seam between stacked wall-gel blocks for a lip.
        BlockPos sameFaceAbove = wallSurface.pos.above();
        if (isPainted(player.level.getBlockState(sameFaceAbove), currentDirection)) {
            return false;
        }

        // Use the body's leading Y edge, not the foot center.
        double lipY = wallSurface.pos.getY() + 1.0D;
        return projectedBox.maxY >= lipY - 0.012D;
    }

    /** Returns the painted top face of the current backing block, when present. */
    private static Surface paintedTopSurface(PlayerEntity player, Surface wallSurface) {
        if (player == null || player.level == null || wallSurface == null) return null;
        if (wallSurface.direction.getAxis() == Direction.Axis.Y) return null;
        BlockPos topGelPos = backingBlock(wallSurface).above();
        return isPainted(player.level.getBlockState(topGelPos), Direction.DOWN)
                ? new Surface(topGelPos.immutable(), Direction.DOWN)
                : null;
    }

    /** Bare wall-top exit that mirrors the working gel -> gel Direction.DOWN transition instead of inventing a second movement model. */
    private static void exitBareWallTopLikeGelCorner(PlayerEntity player,
                                                     Surface wallSurface,
                                                     Direction currentDirection,
                                                     Vector3d tangentMovement) {
        if (player == null || player.level == null || wallSurface == null
                || currentDirection == null || tangentMovement == null) {
            if (player != null) releaseToDown(player);
            return;
        }
        if (currentDirection.getAxis() == Direction.Axis.Y) {
            releaseToDown(player);
            return;
        }

        BlockPos backing = backingBlock(wallSurface);
        if (paintedTopSurface(player, wallSurface) != null) {
            // A painted top belongs to the normal connected-surface path.
            return;
        }

        // This is the exact surface that WOULD be painted if gel existed on the normal top of the backing block.
        Surface syntheticTop = new Surface(backing.above(), Direction.DOWN);

        // Preserve the requested wall-relative movement even if the physical lip already clipped the entity's actual velocity to nearly zero this tick.
        Vector3d localCarry = GravityModCompat.worldToLocal(player, tangentMovement);

        // Same gravity/velocity conversion used by a real Adhesion corner.
        GravityModCompat.setDirectionRotatingVelocity(player, Direction.DOWN, true);
        Vector3d carried = GravityModCompat.localToWorld(player, localCarry);
        if (!isFinite(carried)) carried = Vector3d.ZERO;

        // Resolve the normal top from the POST-pivot position.
        Vector3d topAnchor = findCollisionFreeSurfaceAnchor(player, syntheticTop);

        // Once DOWN is committed, Adhesion no longer owns the player.
        DETACH_UNTIL.put(player, player.level.getGameTime() + FALL_OFF_DETACH_TICKS);
        releaseToDown(player);

        if (topAnchor != null) {
            player.setPos(topAnchor.x, topAnchor.y, topAnchor.z);
        }

        // Push slightly inward across the top, matching the feel of a painted top corner.
        Vector3d inward = directionVector(currentDirection);
        Vector3d exitVelocity = carried.add(inward.scale(BARE_TOP_FORWARD_NUDGE));
        player.setDeltaMovement(exitVelocity);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;

        // Advance the small nudge immediately only when the resulting DOWN box is clear.
        if (topAnchor != null) {
            Vector3d nudgedAnchor = topAnchor.add(inward.scale(BARE_TOP_FORWARD_NUDGE));
            AxisAlignedBB nudgedBox = gravityAdjustedPlayerBox(
                    player, Direction.DOWN, nudgedAnchor);
            if (player.level.noCollision(player, nudgedBox)) {
                player.setPos(nudgedAnchor.x, nudgedAnchor.y, nudgedAnchor.z);
            }
        }
    }

    /** Called at Gravity Mod GravityAPI#unstick RETURN while a Glacier Adhesion direction change is in progress. */
    public static void resolveGravityChangeDuringAdhesion(Entity entity, AxisAlignedBB oldBox) {
        if (!(entity instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) entity;
        Surface target = PIVOT_TARGET.get(player);
        if (target == null || !isSurfaceStillPainted(player, target)) return;
        Vector3d anchor = PIVOT_ANCHOR.get(player);
        if (anchor != null
                && player.level.noCollision(player, gravityAdjustedPlayerBox(player, target.direction, anchor))) {
            player.setPos(anchor.x, anchor.y, anchor.z);
            return;
        }
        snapPlayerOutsideSurface(player, target);
    }

    private static boolean applySurface(PlayerEntity player, Surface surface, long now) {
        if (player == null || surface == null || !isSurfaceStillPainted(player, surface)) return false;

        boolean wasControlled = isAdhesionControlled(player);
        Direction oldDirection = GravityModCompat.getDirection(player);
        Surface previousSurface = ACTIVE_SURFACE.get(player);

        // The occupancy preflight added in is only correct for an OUTSIDE (convex) corner.
        boolean requireDestinationFit = oldDirection != surface.direction
                && previousSurface != null
                && isConvexCorner(previousSurface, surface);
        Vector3d pivotAnchor = requireDestinationFit
                ? findCollisionFreeSurfaceAnchor(player, surface)
                : null;
        if (requireDestinationFit && pivotAnchor == null) {
            PENDING_TRANSITION.remove(player);
            return false;
        }

        setAdhesionControlled(player, true);
        ACTIVE_SURFACE.put(player, surface);
        SUPPORT_MISS_COUNT.remove(player);
        // If the player attached while the jump key is still held, that same input
        // must not immediately detach them on the next tick. Require a release first.
        if (!wasControlled && hasFreshJumpIntent(player, now)) {
            JUMP_REARM_REQUIRED.put(player, Boolean.TRUE);
        }

        if (oldDirection != surface.direction) {
            PREVIOUS_DIRECTION.put(player, oldDirection);
            REVERSE_LOCK_UNTIL.put(player, now + REVERSE_LOCK_TICKS);
            PIVOT_TARGET.put(player, surface);
            if (pivotAnchor != null) PIVOT_ANCHOR.put(player, pivotAnchor);
            try {
                GravityModCompat.setDirectionRotatingVelocity(
                        player, surface.direction, true);
                if (pivotAnchor != null
                        && player.level.noCollision(player, gravityAdjustedPlayerBox(player, surface.direction, pivotAnchor))) {
                    // Convex corner: reuse the collision-checked anchor from before the gravity change.
                    player.setPos(pivotAnchor.x, pivotAnchor.y, pivotAnchor.z);
                } else if (!requireDestinationFit) {
                    // Direct wall acquisition and concave/inside corners need Gravity Mod's normal pivot/unstick behavior.
                    snapPlayerOutsideSurface(player, surface);
                }
            } finally {
                PIVOT_TARGET.remove(player);
                PIVOT_ANCHOR.remove(player);
            }
        }

        player.fallDistance = 0.0F;
        return true;
    }

    private static void beginJumpDetach(PlayerEntity player, long now) {
        // Jumping keeps the tiny anti-regrab guard so the jump can physically leave the surface without feeling delayed.
        DETACH_UNTIL.put(player, now + JUMP_DETACH_TICKS);
        releaseToDown(player);
    }

    private static void beginLostSurfaceDetach(PlayerEntity player,
                                               Direction direction,
                                               long now) {
        // Walking/falling off gets a one-second reattach delay.
        DETACH_UNTIL.put(player, now + FALL_OFF_DETACH_TICKS);
        releaseToDown(player);
    }

    /** Reset only the gravity direction while preserving PortalMod/Faith Plate world momentum. */
    private static void resetGravityToDownPreservingWorldMomentum(PlayerEntity player) {
        if (player == null) return;
        if (GravityModCompat.getDirection(player) == Direction.DOWN) return;

        Vector3d worldVelocity = player.getDeltaMovement();
        GravityModCompat.setDownDirection(player, true);
        if (isFinite(worldVelocity)) {
            player.setDeltaMovement(worldVelocity);
            player.hasImpulse = true;
        }
    }

    private static void releaseAdhesionPreservingGravity(PlayerEntity player) {
        if (player == null) return;
        setAdhesionControlled(player, false);
        ACTIVE_SURFACE.remove(player);
        SUPPORT_MISS_COUNT.remove(player);
        PREVIOUS_DIRECTION.remove(player);
        REVERSE_LOCK_UNTIL.remove(player);
        PENDING_TRANSITION.remove(player);
        PENDING_BARE_TOP_DISMOUNT.remove(player);
        PIVOT_TARGET.remove(player);
        PIVOT_ANCHOR.remove(player);
        JUMP_REARM_REQUIRED.remove(player);
        player.fallDistance = 0.0F;
    }

    private static void releaseToDown(PlayerEntity player) {
        if (player == null) return;
        if (isAdhesionControlled(player)) {
            GravityModCompat.setDownDirection(player, true);
        }
        setAdhesionControlled(player, false);
        ACTIVE_SURFACE.remove(player);
        SUPPORT_MISS_COUNT.remove(player);
        PREVIOUS_DIRECTION.remove(player);
        REVERSE_LOCK_UNTIL.remove(player);
        PENDING_TRANSITION.remove(player);
        PENDING_BARE_TOP_DISMOUNT.remove(player);
        PIVOT_TARGET.remove(player);
        PIVOT_ANCHOR.remove(player);
        JUMP_REARM_REQUIRED.remove(player);
        player.fallDistance = 0.0F;
    }

    private static void clearPlayerState(PlayerEntity player, boolean resetGravity) {
        if (player == null) return;
        if (resetGravity && isAdhesionControlled(player)) {
            GravityModCompat.setDownDirection(player, true);
        }
        setAdhesionControlled(player, false);
        DETACH_UNTIL.remove(player);
        ACTIVE_SURFACE.remove(player);
        SUPPORT_MISS_COUNT.remove(player);
        PREVIOUS_DIRECTION.remove(player);
        REVERSE_LOCK_UNTIL.remove(player);
        PENDING_TRANSITION.remove(player);
        PENDING_BARE_TOP_DISMOUNT.remove(player);
        TICK_START_BOX.remove(player);
        CLIENT_INPUT.remove(player);
        PORTAL_EXIT.remove(player);
        PORTAL_GRAVITY_RESET_PENDING.remove(player);
        PIVOT_TARGET.remove(player);
        PIVOT_ANCHOR.remove(player);
        JUMP_REARM_REQUIRED.remove(player);
    }

    private static boolean isAdhesionControlled(PlayerEntity player) {
        return player != null && player.getPersistentData().getBoolean(ACTIVE_TAG);
    }

    private static void setAdhesionControlled(PlayerEntity player, boolean active) {
        CompoundNBT data = player.getPersistentData();
        if (active) data.putBoolean(ACTIVE_TAG, true);
        else data.remove(ACTIVE_TAG);
    }

    private static boolean hasFreshJumpIntent(PlayerEntity player, long now) {
        ClientMovementInput input = CLIENT_INPUT.get(player);
        return input != null && input.jumping && now - input.gameTime <= CLIENT_JUMP_TIMEOUT_TICKS;
    }

    /** Stale held jump from a ceiling attach is not a second jump/detach command. */
    private static boolean shouldDetachForJump(PlayerEntity player, long now) {
        if (Boolean.TRUE.equals(JUMP_REARM_REQUIRED.get(player))) {
            ClientMovementInput input = CLIENT_INPUT.get(player);
            boolean liveHeld = input != null
                    && now - input.gameTime <= CLIENT_JUMP_TIMEOUT_TICKS
                    && input.jumping;
            if (liveHeld) return false;
            JUMP_REARM_REQUIRED.remove(player);
            return false;
        }
        return hasFreshJumpIntent(player, now);
    }

    /** Reconstruct the gravity-local movement keys as a world-space tangent. */
    private static Vector3d gravityRelativeMovementIntent(PlayerEntity player, long now) {
        ClientMovementInput input = CLIENT_INPUT.get(player);
        if (input == null || now - input.gameTime > CLIENT_MOVEMENT_TIMEOUT_TICKS) {
            Vector3d velocity = player.getDeltaMovement();
            if (!isFinite(velocity)) return Vector3d.ZERO;
            Vector3d localVelocity = GravityModCompat.worldToLocal(player, velocity);
            return GravityModCompat.localToWorld(
                    player, new Vector3d(localVelocity.x, 0.0D, localVelocity.z));
        }

        double strafe = input.strafe;
        double forward = input.forward;
        double lengthSq = strafe * strafe + forward * forward;
        if (lengthSq < 1.0E-7D) return Vector3d.ZERO;
        double inv = 1.0D / Math.sqrt(lengthSq);
        strafe *= inv;
        forward *= inv;

        float yawRadians = player.yRot * ((float)Math.PI / 180.0F);
        double sin = MathHelper.sin(yawRadians);
        double cos = MathHelper.cos(yawRadians);
        Vector3d localWorld = new Vector3d(
                strafe * cos - forward * sin,
                0.0D,
                forward * cos + strafe * sin);
        return GravityModCompat.localToWorld(player, localWorld);
    }

    /**
     * Strict support uses the complete gravity-facing footprint of the player's AABB.
     *
     * The old implementation sampled only one gravity-foot point at the tangent center of
     * the player. That meant an otherwise valid Adhesion contact stopped counting the moment
     * the player's center crossed a painted tile edge, even though a large part of the actual
     * hitbox was still touching the gel. Sneaking already had a full-body overlap fallback;
     * normal standing/walking now uses that same physical contact rule from the start.
     */
    private static Surface findStrictSupport(PlayerEntity player,
                                             AxisAlignedBB box,
                                             Direction direction) {
        if (player == null || player.level == null || box == null || direction == null) return null;

        Vector3d foot = gravityFootPoint(box, direction);

        Surface best = null;
        double bestDistance = Double.POSITIVE_INFINITY;

        // Search from the complete player box as well. This matters for scaled players and
        // sideways gravity where the tangent span can be much larger than a normal 0.6x0.6
        // standing footprint; a center-based +/-1 block search would still be only a disguised
        // center sample in those cases.
        AxisAlignedBB supportSearch = box.inflate(SUPPORT_NORMAL_EPSILON + 0.02D);
        for (Surface surface : paintedSurfacesInBox(player, supportSearch)) {
            if (surface.direction != direction) continue;

            // Tangential support is based on the real hitbox footprint, not its center.
            // Match the established crouch-overhang rule: any meaningful body overlap
            // with the painted 1x1 face remains valid Adhesion support.
            if (!bodyOverlapsFaceTile(box, surface, 0.01D)) continue;

            // Normal distance still comes from the gravity-facing side of the hitbox.
            // gravityFootPoint chooses that side, while its tangent coordinates are no
            // longer used to decide whether the player is supported.
            double distance = Math.abs(axisCoordinate(foot, direction.getAxis())
                    - surfacePlane(surface));
            if (distance <= SUPPORT_NORMAL_EPSILON && distance < bestDistance) {
                best = surface;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Normal first contact while walking into a coated wall/ceiling. */
    private static Surface findAcquisitionSurface(PlayerEntity player,
                                                  AxisAlignedBB startBox,
                                                  AxisAlignedBB liveBox,
                                                  Direction currentDirection,
                                                  Vector3d intent) {
        if (liveBox == null) return null;

        AxisAlignedBB lowerLive = gravityLowerBody(liveBox, currentDirection);
        AxisAlignedBB lowerStart = startBox == null
                ? lowerLive
                : gravityLowerBody(startBox, currentDirection);
        AxisAlignedBB lowerSweep = union(lowerStart, lowerLive).inflate(FACE_CONTACT_DEPTH);

        // Opposite-gravity ceiling acquisition is HEAD contact only. Using the whole
        // body made an entire painted block behave like a trigger volume and also
        // selected the wrong face while the player was merely beside/under it.
        AxisAlignedBB headLive = gravityHeadCap(liveBox, currentDirection, FACE_CONTACT_DEPTH);
        AxisAlignedBB headStart = startBox == null
                ? headLive
                : gravityHeadCap(startBox, currentDirection, FACE_CONTACT_DEPTH);
        AxisAlignedBB headSweep = union(headStart, headLive).inflate(0.035D);
        AxisAlignedBB searchSweep = union(lowerSweep, headSweep);

        Vector3d actualTickTravel = startBox == null
                ? Vector3d.ZERO
                : liveBox.getCenter().subtract(startBox.getCenter());
        Vector3d velocity = player.getDeltaMovement();

        Surface best = null;
        double bestScore = 0.0D;
        for (Surface surface : paintedSurfacesInBox(player, searchSweep)) {
            AxisAlignedBB contact = surfaceContactSlab(surface, FACE_CONTACT_DEPTH);
            boolean oppositeCeiling = surface.direction == currentDirection.getOpposite();
            AxisAlignedBB relevantSweep = oppositeCeiling ? headSweep : lowerSweep;
            if (!contact.intersects(relevantSweep)) continue;

            Vector3d normal = directionVector(surface.direction);
            double inputInto = intent.dot(normal);
            double velocityInto = velocity.dot(normal);
            double travelInto = actualTickTravel.dot(normal);
            boolean headImpact = oppositeCeiling && contact.intersects(headSweep);

            // Ceiling adhesion is impact based: jumping, a Faith Plate, a portal exit,
            // or any other launch may provide the normal travel. Do not require the jump
            // key itself because post-collision velocity can already be zero at Tick END.
            if (surface.direction != currentDirection
                    && inputInto <= (oppositeCeiling ? 0.0D : 0.08D)
                    && velocityInto <= (oppositeCeiling ? 0.0D : 0.06D)
                    && travelInto <= (oppositeCeiling ? 0.0D : 0.04D)
                    && !(oppositeCeiling && headImpact && hasFreshJumpIntent(player, player.level.getGameTime()))) {
                continue;
            }

            double overlap = intersectionVolume(relevantSweep, contact);
            double score = Math.max(0.0D, inputInto) * 8.0D
                    + Math.max(0.0D, velocityInto) * 5.0D
                    + Math.max(0.0D, travelInto) * 7.0D
                    + overlap * 5.0D
                    + (headImpact ? 1.5D : 0.0D);
            if (surface.direction == currentDirection) score += 1.0D;
            if (score > bestScore) {
                best = surface;
                bestScore = score;
            }
        }
        return best;
    }

    /** Thin cap at the gravity-relative HEAD of the player's AABB. */
    private static AxisAlignedBB gravityHeadCap(AxisAlignedBB box, Direction gravity, double depth) {
        double d = Math.max(0.02D, Math.min(depth, Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()))));
        switch (gravity) {
            case UP:
                return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, Math.min(box.maxY, box.minY + d), box.maxZ);
            case NORTH:
                return new AxisAlignedBB(box.minX, box.minY, Math.max(box.minZ, box.maxZ - d), box.maxX, box.maxY, box.maxZ);
            case SOUTH:
                return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, Math.min(box.maxZ, box.minZ + d));
            case WEST:
                return new AxisAlignedBB(Math.max(box.minX, box.maxX - d), box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            case EAST:
                return new AxisAlignedBB(box.minX, box.minY, box.minZ, Math.min(box.maxX, box.minX + d), box.maxY, box.maxZ);
            case DOWN:
            default:
                return new AxisAlignedBB(box.minX, Math.max(box.minY, box.maxY - d), box.minZ, box.maxX, box.maxY, box.maxZ);
        }
    }

    private static Surface findTransitionSurface(PlayerEntity player,
                                                 Surface remembered,
                                                 Surface liveSupport,
                                                 AxisAlignedBB startBox,
                                                 AxisAlignedBB liveBox,
                                                 Direction currentDirection,
                                                 Vector3d intent,
                                                 long now) {
        Surface base = liveSupport != null ? liveSupport : remembered;
        if (base == null || !isSurfaceStillPainted(player, base)) return null;

        AxisAlignedBB lowerLive = gravityLowerBody(liveBox, currentDirection);
        AxisAlignedBB lowerStart = startBox == null
                ? lowerLive
                : gravityLowerBody(startBox, currentDirection);

        // Unlike initial wall acquisition, a connected corner must be detected before the center of the player's feet leaves the current tile.
        AxisAlignedBB sweep = union(lowerStart, lowerLive).inflate(0.04D);
        AxisAlignedBB scan = sweep.inflate(TRI_CORNER_TRANSFER_REACH + 0.18D);

        Direction reverseBlocked = null;
        Long reverseUntil = REVERSE_LOCK_UNTIL.get(player);
        if (reverseUntil != null && now <= reverseUntil) {
            reverseBlocked = PREVIOUS_DIRECTION.get(player);
        } else {
            PREVIOUS_DIRECTION.remove(player);
            REVERSE_LOCK_UNTIL.remove(player);
        }

        Surface best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        Vector3d liveFoot = gravityFootPoint(liveBox, currentDirection);
        for (Surface candidate : paintedSurfacesInBox(player, scan)) {
            if (candidate.direction == currentDirection
                    || candidate.direction.getAxis() == currentDirection.getAxis()) {
                continue;
            }
            if (reverseBlocked != null && candidate.direction == reverseBlocked) continue;
            if (!surfacesConnected(base, candidate)) continue;

            double reach = cornerTransferReach(player, base, candidate);
            if (!footNearConnectedTransition(
                    liveFoot, candidate, reach, isTrihedralConvexCorner(player, base, candidate))) {
                continue;
            }
            AxisAlignedBB contact = surfaceContactSlab(candidate, reach)
                    .inflate(CONNECTED_FACE_EPSILON * 0.5D);
            if (!contact.intersects(sweep)) continue;

            // Inside corners are entered by moving INTO the new gravity normal.
            double approach = transitionApproach(base, candidate, intent);
            double velocityApproach = transitionApproach(
                    base, candidate, player.getDeltaMovement());
            if (liveSupport != null
                    && approach <= 0.025D
                    && velocityApproach <= 0.02D) {
                continue;
            }

            double liveOverlap = intersectionVolume(
                    lowerLive.inflate(CONNECTED_FACE_EPSILON * 0.5D), contact);
            double overlap = intersectionVolume(sweep, contact);
            if (liveOverlap <= 0.0D && liveSupport == null && overlap <= 0.0D) continue;

            double score = liveOverlap * 18.0D
                    + overlap * 3.0D
                    + Math.max(0.0D, approach) * 8.0D
                    + Math.max(0.0D, velocityApproach) * 3.0D;
            if (isConvexCorner(base, candidate)) score += 3.0D;
            if (liveSupport == null) score += 1.0D;
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    /** Used by the pre-movement edge guard to authorize a connected corner. */
    private static Surface findConnectedSurfaceAlongSweep(PlayerEntity player,
                                                          Surface base,
                                                          AxisAlignedBB startBox,
                                                          AxisAlignedBB endBox,
                                                          Direction currentDirection,
                                                          Vector3d tangentMovement) {
        AxisAlignedBB lowerStart = gravityLowerBody(startBox, currentDirection);
        AxisAlignedBB lowerEnd = gravityLowerBody(endBox, currentDirection);
        AxisAlignedBB sweep = union(lowerStart, lowerEnd).inflate(0.04D);
        AxisAlignedBB scan = sweep.inflate(TRI_CORNER_TRANSFER_REACH + 0.18D);
        AxisAlignedBB destination = lowerEnd.inflate(CONNECTED_FACE_EPSILON * 0.75D);
        Vector3d endFoot = gravityFootPoint(endBox, currentDirection);

        Surface best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Surface candidate : paintedSurfacesInBox(player, scan)) {
            if (candidate.direction == currentDirection
                    || candidate.direction.getAxis() == currentDirection.getAxis()) continue;
            if (!surfacesConnected(base, candidate)) continue;

            // Do not let a different connected face on the opposite edge authorize walking off in the wrong direction.
            double approach = transitionApproach(base, candidate, tangentMovement);
            if (approach <= 1.0E-4D) continue;

            double reach = cornerTransferReach(player, base, candidate);
            if (!footNearConnectedTransition(
                    endFoot, candidate, reach, isTrihedralConvexCorner(player, base, candidate))) {
                continue;
            }
            AxisAlignedBB contact = surfaceContactSlab(candidate, reach)
                    .inflate(CONNECTED_FACE_EPSILON * 0.5D);
            if (!contact.intersects(destination) && !contact.intersects(sweep)) continue;

            double destinationOverlap = intersectionVolume(destination, contact);
            double sweepOverlap = intersectionVolume(sweep, contact);
            double score = approach * 10.0D
                    + destinationOverlap * 24.0D
                    + sweepOverlap * 5.0D;
            if (isTrihedralConvexCorner(player, base, candidate)) score += 6.0D;
            else if (isConvexCorner(base, candidate)) score += 2.0D;
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean pendingTransitionStillRelevant(PlayerEntity player,
                                                          Surface base,
                                                          Surface pending,
                                                          AxisAlignedBB liveBox,
                                                          Direction currentDirection) {
        if (player == null || pending == null || liveBox == null) return false;
        double reach = base == null ? CORNER_TRANSFER_REACH
                : cornerTransferReach(player, base, pending);
        Vector3d liveFoot = gravityFootPoint(liveBox, currentDirection);
        if (!footNearConnectedTransition(
                liveFoot, pending, reach, base != null && isTrihedralConvexCorner(player, base, pending))) {
            return false;
        }
        AxisAlignedBB contact = surfaceContactSlab(pending, reach)
                .inflate(CONNECTED_FACE_EPSILON * 0.75D);
        AxisAlignedBB lowerLive = gravityLowerBody(liveBox, currentDirection)
                .inflate(CONNECTED_FACE_EPSILON * 0.75D);
        return contact.intersects(lowerLive);
    }

    /** Tiny no-teleport grace for a transient support miss. */
    private static boolean footNearConnectedTransition(Vector3d foot,
                                                       Surface candidate,
                                                       double normalReach,
                                                       boolean trihedral) {
        if (foot == null || candidate == null) return false;
        double normalDistance = Math.abs(axisCoordinate(foot, candidate.direction.getAxis())
                - surfacePlane(candidate));
        if (normalDistance > normalReach + 0.08D) return false;

        // The broad lower-body/swept envelopes are generous for sprint and hitch handling.
        double tangentAllowance = trihedral ? 0.48D : 0.34D;
        return tangentDistanceOutsideFace(foot, candidate) <= tangentAllowance;
    }

    /** Keeps crouching attached until the actual body footprint leaves the remembered painted face. */
    private static boolean crouchedBodyStillOverSupportedFace(PlayerEntity player,
                                                               Surface remembered,
                                                               AxisAlignedBB liveBox,
                                                               Direction currentDirection) {
        if (player == null || !player.isShiftKeyDown() || remembered == null || liveBox == null
                || currentDirection == null || remembered.direction != currentDirection
                || !isSurfaceStillPainted(player, remembered)) {
            return false;
        }

        Vector3d foot = gravityFootPoint(liveBox, currentDirection);
        double normalDistance = Math.abs(axisCoordinate(foot, currentDirection.getAxis())
                - surfacePlane(remembered));
        if (normalDistance > SUPPORT_MISS_NORMAL_ALLOWANCE) return false;

        // Keep a tiny positive overlap so a numerically-zero edge touch cannot hang forever.
        return bodyOverlapsFaceTile(liveBox, remembered, 0.01D);
    }

    private static boolean shouldGraceTransientSupportMiss(PlayerEntity player,
                                                           Surface remembered,
                                                           AxisAlignedBB startBox,
                                                           AxisAlignedBB liveBox,
                                                           Direction currentDirection) {
        if (player == null || remembered == null || startBox == null || liveBox == null
                || currentDirection == null || remembered.direction != currentDirection
                || !isSurfaceStillPainted(player, remembered)) {
            return false;
        }

        Surface startSupport = findStrictSupport(player, startBox, currentDirection);
        if (startSupport == null || !sameSurface(startSupport, remembered)) return false;

        Vector3d liveFoot = gravityFootPoint(liveBox, currentDirection);
        double normalDistance = Math.abs(axisCoordinate(liveFoot, currentDirection.getAxis())
                - surfacePlane(remembered));
        if (normalDistance > SUPPORT_MISS_NORMAL_ALLOWANCE) return false;

        return tangentDistanceOutsideFace(liveFoot, remembered) <= SUPPORT_MISS_TANGENT_ALLOWANCE;
    }

    private static boolean sameSurface(Surface a, Surface b) {
        return a != null && b != null && a.direction == b.direction && a.pos.equals(b.pos);
    }

    private static double cornerTransferReach(PlayerEntity player, Surface base, Surface candidate) {
        double baseReach = isTrihedralConvexCorner(player, base, candidate)
                ? TRI_CORNER_TRANSFER_REACH
                : CORNER_TRANSFER_REACH;
        // Sneak/crouch movement advances in smaller steps and used to fall into the seam between
        // outside faces before the next painted face was accepted.
        return player != null && player.isShiftKeyDown() ? baseReach + 0.12D : baseReach;
    }

    /** True for the exact three-painted-face vertex of a coated solid block. */
    private static boolean isTrihedralConvexCorner(PlayerEntity player, Surface base, Surface candidate) {
        if (player == null || player.level == null || !isConvexCorner(base, candidate)) return false;
        BlockPos backing = backingBlock(base);
        boolean x = false, y = false, z = false;
        for (Direction direction : Direction.values()) {
            BlockPos gelPos = backing.relative(direction.getOpposite());
            if (!isPainted(player.level.getBlockState(gelPos), direction)) continue;
            switch (direction.getAxis()) {
                case X: x = true; break;
                case Y: y = true; break;
                case Z: z = true; break;
            }
        }
        return x && y && z;
    }

    private static double tangentDistanceOutsideFace(Vector3d point, Surface surface) {
        BlockPos p = surface.pos;
        switch (surface.direction.getAxis()) {
            case X:
                return Math.max(distanceOutside(point.y, p.getY(), p.getY() + 1.0D),
                        distanceOutside(point.z, p.getZ(), p.getZ() + 1.0D));
            case Y:
                return Math.max(distanceOutside(point.x, p.getX(), p.getX() + 1.0D),
                        distanceOutside(point.z, p.getZ(), p.getZ() + 1.0D));
            case Z:
                return Math.max(distanceOutside(point.x, p.getX(), p.getX() + 1.0D),
                        distanceOutside(point.y, p.getY(), p.getY() + 1.0D));
            default:
                return Double.POSITIVE_INFINITY;
        }
    }

    private static double distanceOutside(double value, double min, double max) {
        if (value < min) return min - value;
        if (value > max) return value - max;
        return 0.0D;
    }

    private static boolean openPortalIntersectsMovement(PlayerEntity player,
                                                        AxisAlignedBB startBox,
                                                        Vector3d movement) {
        if (player == null || player.level == null || startBox == null || movement == null) return false;
        AxisAlignedBB sweep = union(startBox, startBox.move(movement)).inflate(0.10D);
        try {
            return !PortalEntity.getOpenPortals(player.level, sweep, portal -> true).isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Surface findPortalImpactSurface(PlayerEntity player,
                                                   AxisAlignedBB liveBox,
                                                   long now) {
        PortalExitContact portal = PORTAL_EXIT.get(player);
        if (portal == null) return null;
        if (now - portal.gameTime > PORTAL_CONTACT_WINDOW_TICKS) {
            PORTAL_EXIT.remove(player);
            return null;
        }

        Vector3d movement = portal.movement;
        if (!isFinite(movement) || movement.lengthSqr() < 1.0E-7D) return null;
        AxisAlignedBB start = portal.startBox;
        if (start == null) start = TICK_START_BOX.get(player);
        if (start == null) start = liveBox;
        AxisAlignedBB predicted = start.move(movement);
        Direction currentDirection = GravityModCompat.getDirection(player);
        AxisAlignedBB bodySweep = union(union(start, predicted), liveBox).inflate(FACE_CONTACT_DEPTH);
        AxisAlignedBB headSweep = union(
                gravityHeadCap(start, currentDirection, FACE_CONTACT_DEPTH),
                gravityHeadCap(predicted, currentDirection, FACE_CONTACT_DEPTH));
        headSweep = union(headSweep, gravityHeadCap(liveBox, currentDirection, FACE_CONTACT_DEPTH)).inflate(0.035D);

        Surface best = null;
        double bestScore = 0.0D;
        for (Surface surface : paintedSurfacesInBox(player, bodySweep)) {
            Vector3d normal = directionVector(surface.direction);
            double into = movement.dot(normal);
            if (into < MIN_PORTAL_NORMAL_SPEED) continue;
            boolean oppositeCeiling = surface.direction == currentDirection.getOpposite();
            AxisAlignedBB relevantSweep = oppositeCeiling ? headSweep : bodySweep;
            AxisAlignedBB contact = surfaceContactSlab(surface, FACE_CONTACT_DEPTH);
            if (!contact.intersects(relevantSweep)) continue;
            double score = into * 5.0D + intersectionVolume(relevantSweep, contact);
            if (score > bestScore) {
                best = surface;
                bestScore = score;
            }
        }
        return best;
    }

    private static Iterable<Surface> paintedSurfacesInBox(PlayerEntity player, AxisAlignedBB box) {
        java.util.ArrayList<Surface> result = new java.util.ArrayList<>();
        if (player == null || player.level == null || box == null) return result;

        int minX = MathHelper.floor(box.minX);
        int minY = MathHelper.floor(box.minY);
        int minZ = MathHelper.floor(box.minZ);
        int maxX = MathHelper.floor(box.maxX);
        int maxY = MathHelper.floor(box.maxY);
        int maxZ = MathHelper.floor(box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState state = player.level.getBlockState(pos);
            if (state.getBlock() != BlockInit.ADHESION_GEL.get()) continue;
            for (Direction direction : Direction.values()) {
                if (isPainted(state, direction)) {
                    Surface surface = new Surface(pos.immutable(), direction);
                    // PortalMod must own traversal when a portal occupies the same
                    // painted face. Without this filter Adhesion can acquire that gel
                    // face first and rotate/hold the player instead of letting the open
                    // portal consume the movement.
                    if (!isCoveredByOpenPortal(player, surface)) {
                        result.add(surface);
                    }
                }
            }
        }
        return result;
    }

    private static boolean isCoveredByOpenPortal(PlayerEntity player, Surface surface) {
        if (player == null || player.level == null || surface == null) return false;
        // Slightly thicken the exact painted face so portals whose plane sits a tiny
        // fraction in front of the block are still treated as occupying that surface.
        AxisAlignedBB face = surfaceContactSlab(surface, 0.065D).inflate(0.035D);
        try {
            return !PortalEntity.getOpenPortals(player.level, face, portal -> true).isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isSurfaceStillPainted(PlayerEntity player, Surface surface) {
        if (player == null || player.level == null || surface == null) return false;
        return isPainted(player.level.getBlockState(surface.pos), surface.direction);
    }

    private static boolean isPainted(BlockState state, Direction direction) {
        if (state == null || state.getBlock() != BlockInit.ADHESION_GEL.get()) return false;
        BooleanProperty property = AbstractGelBlock.STATES.get(direction);
        return property != null && state.getValue(property);
    }

    private static boolean surfacesConnected(Surface a, Surface b) {
        if (a == null || b == null) return false;
        if (a.direction.getAxis() == b.direction.getAxis()) return false;

        // PortalMod stores gel in the empty cell on the player side of the backing block.
        if (isConcaveCorner(a, b) || isConvexCorner(a, b)) return true;

        // Retain a small geometric fallback for adjacent tile seams where the corresponding connected cells lie one block along the shared edge.
        AxisAlignedBB aa = surfaceContactSlab(a, 0.01D).inflate(CONNECTED_FACE_EPSILON);
        AxisAlignedBB bb = surfaceContactSlab(b, 0.01D).inflate(CONNECTED_FACE_EPSILON);
        return aa.intersects(bb);
    }

    private static boolean isConcaveCorner(Surface a, Surface b) {
        return a != null && b != null
                && a.direction.getAxis() != b.direction.getAxis()
                && a.pos.equals(b.pos);
    }

    private static boolean isConvexCorner(Surface a, Surface b) {
        if (a == null || b == null || a.direction.getAxis() == b.direction.getAxis()) return false;
        return backingBlock(a).equals(backingBlock(b));
    }

    private static BlockPos backingBlock(Surface surface) {
        return surface.pos.relative(surface.direction);
    }

    /** Positive means movement is taking the player into this connected corner. */
    private static double transitionApproach(Surface base,
                                             Surface candidate,
                                             Vector3d movement) {
        if (candidate == null || movement == null || !isFinite(movement)) return 0.0D;
        double dot = movement.dot(directionVector(candidate.direction));
        return isConvexCorner(base, candidate) ? -dot : dot;
    }

    /** Thin slab on the accessible/player side of the real backing-block plane. */
    private static AxisAlignedBB surfaceContactSlab(Surface surface, double depth) {
        BlockPos p = surface.pos;
        Direction d = surface.direction;
        double plane = surfacePlane(surface);
        double minX = p.getX();
        double minY = p.getY();
        double minZ = p.getZ();
        double maxX = p.getX() + 1.0D;
        double maxY = p.getY() + 1.0D;
        double maxZ = p.getZ() + 1.0D;
        double eps = 0.005D;

        switch (d) {
            case WEST:  return new AxisAlignedBB(plane - eps, minY, minZ, plane + depth, maxY, maxZ);
            case EAST:  return new AxisAlignedBB(plane - depth, minY, minZ, plane + eps, maxY, maxZ);
            case DOWN:  return new AxisAlignedBB(minX, plane - eps, minZ, maxX, plane + depth, maxZ);
            case UP:    return new AxisAlignedBB(minX, plane - depth, minZ, maxX, plane + eps, maxZ);
            case NORTH: return new AxisAlignedBB(minX, minY, plane - eps, maxX, maxY, plane + depth);
            case SOUTH: return new AxisAlignedBB(minX, minY, plane - depth, maxX, maxY, plane + eps);
            default:    return new AxisAlignedBB(p);
        }
    }

    private static double surfacePlane(Surface surface) {
        BlockPos p = surface.pos;
        switch (surface.direction) {
            case WEST:  return p.getX();
            case EAST:  return p.getX() + 1.0D;
            case DOWN:  return p.getY();
            case UP:    return p.getY() + 1.0D;
            case NORTH: return p.getZ();
            case SOUTH: return p.getZ() + 1.0D;
            default:    return 0.0D;
        }
    }

    private static Vector3d gravityFootPoint(AxisAlignedBB box, Direction direction) {
        double x = (box.minX + box.maxX) * 0.5D;
        double y = (box.minY + box.maxY) * 0.5D;
        double z = (box.minZ + box.maxZ) * 0.5D;
        switch (direction) {
            case WEST:  x = box.minX; break;
            case EAST:  x = box.maxX; break;
            case DOWN:  y = box.minY; break;
            case UP:    y = box.maxY; break;
            case NORTH: z = box.minZ; break;
            case SOUTH: z = box.maxZ; break;
        }
        return new Vector3d(x, y, z);
    }

    private static boolean bodyOverlapsFaceTile(AxisAlignedBB box, Surface surface, double epsilon) {
        if (box == null || surface == null) return false;
        BlockPos p = surface.pos;
        switch (surface.direction.getAxis()) {
            case X:
                return intervalOverlap(box.minY, box.maxY, p.getY(), p.getY() + 1.0D) > epsilon
                        && intervalOverlap(box.minZ, box.maxZ, p.getZ(), p.getZ() + 1.0D) > epsilon;
            case Y:
                return intervalOverlap(box.minX, box.maxX, p.getX(), p.getX() + 1.0D) > epsilon
                        && intervalOverlap(box.minZ, box.maxZ, p.getZ(), p.getZ() + 1.0D) > epsilon;
            case Z:
                return intervalOverlap(box.minX, box.maxX, p.getX(), p.getX() + 1.0D) > epsilon
                        && intervalOverlap(box.minY, box.maxY, p.getY(), p.getY() + 1.0D) > epsilon;
            default:
                return false;
        }
    }

    private static double intervalOverlap(double aMin, double aMax, double bMin, double bMax) {
        return Math.max(0.0D, Math.min(aMax, bMax) - Math.max(aMin, bMin));
    }

    private static boolean pointInsideFaceTile(Vector3d point,
                                               Surface surface,
                                               double epsilon) {
        BlockPos p = surface.pos;
        switch (surface.direction.getAxis()) {
            case X:
                return point.y >= p.getY() - epsilon && point.y <= p.getY() + 1.0D + epsilon
                        && point.z >= p.getZ() - epsilon && point.z <= p.getZ() + 1.0D + epsilon;
            case Y:
                return point.x >= p.getX() - epsilon && point.x <= p.getX() + 1.0D + epsilon
                        && point.z >= p.getZ() - epsilon && point.z <= p.getZ() + 1.0D + epsilon;
            case Z:
                return point.x >= p.getX() - epsilon && point.x <= p.getX() + 1.0D + epsilon
                        && point.y >= p.getY() - epsilon && point.y <= p.getY() + 1.0D + epsilon;
            default:
                return false;
        }
    }

    private static AxisAlignedBB gravityLowerBody(AxisAlignedBB box, Direction gravity) {
        double depth = Math.min(1.0D, axisLength(box, gravity.getAxis()));
        switch (gravity) {
            case DOWN:  return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, box.minY + depth, box.maxZ);
            case UP:    return new AxisAlignedBB(box.minX, box.maxY - depth, box.minZ, box.maxX, box.maxY, box.maxZ);
            case NORTH: return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.minZ + depth);
            case SOUTH: return new AxisAlignedBB(box.minX, box.minY, box.maxZ - depth, box.maxX, box.maxY, box.maxZ);
            case WEST:  return new AxisAlignedBB(box.minX, box.minY, box.minZ, box.minX + depth, box.maxY, box.maxZ);
            case EAST:  return new AxisAlignedBB(box.maxX - depth, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            default:    return box;
        }
    }

    private static double axisLength(AxisAlignedBB box, Direction.Axis axis) {
        switch (axis) {
            case X: return box.maxX - box.minX;
            case Y: return box.maxY - box.minY;
            case Z: return box.maxZ - box.minZ;
            default: return 1.0D;
        }
    }

    private static double axisCoordinate(Vector3d point, Direction.Axis axis) {
        switch (axis) {
            case X: return point.x;
            case Y: return point.y;
            case Z: return point.z;
            default: return 0.0D;
        }
    }

    private static Vector3d directionVector(Direction direction) {
        return Vector3d.atLowerCornerOf(direction.getNormal());
    }

    private static AxisAlignedBB union(AxisAlignedBB a, AxisAlignedBB b) {
        return new AxisAlignedBB(
                Math.min(a.minX, b.minX), Math.min(a.minY, b.minY), Math.min(a.minZ, b.minZ),
                Math.max(a.maxX, b.maxX), Math.max(a.maxY, b.maxY), Math.max(a.maxZ, b.maxZ));
    }

    private static double intersectionVolume(AxisAlignedBB a, AxisAlignedBB b) {
        double x = Math.min(a.maxX, b.maxX) - Math.max(a.minX, b.minX);
        double y = Math.min(a.maxY, b.maxY) - Math.max(a.minY, b.minY);
        double z = Math.min(a.maxZ, b.maxZ) - Math.max(a.minZ, b.minZ);
        return x <= 0.0D || y <= 0.0D || z <= 0.0D ? 0.0D : x * y * z;
    }

    private static boolean isFinite(Vector3d vector) {
        return vector != null
                && Double.isFinite(vector.x)
                && Double.isFinite(vector.y)
                && Double.isFinite(vector.z);
    }

    /** Returns a collision-free Gravity Mod anchor on the requested painted face, or null when solid world geometry leaves no room for the rotated player. */
    private static Vector3d findCollisionFreeSurfaceAnchor(PlayerEntity player, Surface surface) {
        if (player == null || player.level == null || surface == null) return null;

        Direction d = surface.direction;
        double plane = surfacePlane(surface);
        double targetNormal = d.getAxisDirection() == Direction.AxisDirection.NEGATIVE
                ? plane + PIVOT_PLANE_EPSILON
                : plane - PIVOT_PLANE_EPSILON;
        double inset = 0.002D;
        BlockPos p = surface.pos;

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        switch (d.getAxis()) {
            case X:
                x = targetNormal;
                y = clampToFaceTile(y, p.getY(), p.getY() + 1.0D, inset);
                z = clampToFaceTile(z, p.getZ(), p.getZ() + 1.0D, inset);
                break;
            case Y:
                y = targetNormal;
                x = clampToFaceTile(x, p.getX(), p.getX() + 1.0D, inset);
                z = clampToFaceTile(z, p.getZ(), p.getZ() + 1.0D, inset);
                break;
            case Z:
                z = targetNormal;
                x = clampToFaceTile(x, p.getX(), p.getX() + 1.0D, inset);
                y = clampToFaceTile(y, p.getY(), p.getY() + 1.0D, inset);
                break;
        }

        Vector3d base = new Vector3d(x, y, z);
        if (player.level.noCollision(player, gravityAdjustedPlayerBox(player, d, base))) {
            return base;
        }

        // Match the old safe outward-only unstick allowance, but test it BEFORE the gravity change.
        Vector3d outward = directionVector(d).scale(-1.0D);
        for (double extra = 0.01D; extra <= 0.12D; extra += 0.01D) {
            Vector3d candidate = base.add(outward.scale(extra));
            if (player.level.noCollision(player, gravityAdjustedPlayerBox(player, d, candidate))) {
                return candidate;
            }
        }
        return null;
    }

    /** Gravity Mod's EnumGravityDirection#getGravityAdjustedAABB, expressed with MC Direction. */
    private static AxisAlignedBB gravityAdjustedPlayerBox(PlayerEntity player,
                                                           Direction direction,
                                                           Vector3d anchor) {
        double halfWidth = player.getBbWidth() / 2.0D;
        double height = player.getBbHeight();
        double e = 1.0E-6D;
        AxisAlignedBB box;
        switch (direction) {
            case DOWN:
                box = new AxisAlignedBB(-halfWidth, 0.0D, -halfWidth, halfWidth, height, halfWidth);
                break;
            case UP:
                box = new AxisAlignedBB(-halfWidth, -height + e, -halfWidth, halfWidth, e, halfWidth);
                break;
            case NORTH:
                box = new AxisAlignedBB(-halfWidth, -halfWidth, 0.0D, halfWidth, halfWidth, height);
                break;
            case SOUTH:
                box = new AxisAlignedBB(-halfWidth, -halfWidth, -height + e, halfWidth, halfWidth, e);
                break;
            case WEST:
                box = new AxisAlignedBB(0.0D, -halfWidth, -halfWidth, height, halfWidth, halfWidth);
                break;
            case EAST:
            default:
                box = new AxisAlignedBB(-height + e, -halfWidth, -halfWidth, e, halfWidth, halfWidth);
                break;
        }
        return box.move(anchor.x, anchor.y, anchor.z);
    }

    /** Align the gravity-facing edge of the reshaped player box to the backing block plane. */
    private static void snapPlayerOutsideSurface(PlayerEntity player, Surface surface) {
        if (player == null || player.level == null || surface == null) return;
        Vector3d anchor = findCollisionFreeSurfaceAnchor(player, surface);
        if (anchor == null) return;
        player.setPos(anchor.x, anchor.y, anchor.z);
    }

    private static double clampToFaceTile(double value,
                                          double min,
                                          double max,
                                          double inset) {
        double lo = min + inset;
        double hi = max - inset;
        if (lo > hi) return (min + max) * 0.5D;
        return Math.max(lo, Math.min(hi, value));
    }

    private static void movePlayer(PlayerEntity player, Vector3d shift) {
        if (shift.lengthSqr() < 1.0E-12D) return;
        player.setPos(
                player.getX() + shift.x,
                player.getY() + shift.y,
                player.getZ() + shift.z);
    }

    private static final class Surface {
        private final BlockPos pos;
        private final Direction direction;

        private Surface(BlockPos pos, Direction direction) {
            this.pos = pos;
            this.direction = direction;
        }
    }

    private static final class BareTopDismount {
        private final Surface surface;
        private final Direction direction;
        private final Vector3d tangentMovement;

        private BareTopDismount(Surface surface, Direction direction, Vector3d tangentMovement) {
            this.surface = surface;
            this.direction = direction;
            this.tangentMovement = tangentMovement;
        }
    }

    private static final class ClientMovementInput {
        private final float strafe;
        private final float forward;
        private final boolean jumping;
        private final long gameTime;

        private ClientMovementInput(float strafe, float forward, boolean jumping, long gameTime) {
            this.strafe = strafe;
            this.forward = forward;
            this.jumping = jumping;
            this.gameTime = gameTime;
        }
    }

    private static final class PortalExitContact {
        private final AxisAlignedBB startBox;
        private final Vector3d movement;
        private final long gameTime;

        private PortalExitContact(AxisAlignedBB startBox, Vector3d movement, long gameTime) {
            this.startBox = startBox;
            this.movement = movement;
            this.gameTime = gameTime;
        }
    }
}
