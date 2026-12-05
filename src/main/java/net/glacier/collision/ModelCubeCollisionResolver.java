package net.glacier.collision;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.GlacierConfig;
import net.glacier.common.CubePhysicalProperties;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.common.OrbitRiderMovementCollisionContext;
import net.glacier.common.OrbitRiderPoseCollisionContext;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.GameRuleInit;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.glacier.util.IcePickConfig;
import net.glacier.util.WaterCubePassThrough;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlimeBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.cube.glacier.WireMeshCube;
import net.portalmod.common.sorted.portal.ITeleportable2;
import net.portalmod.common.sorted.gel.AbstractGelBlock;
import net.portalmod.common.sorted.gel.IGelAffected;
import net.portalmod.common.sorted.gel.RepulsionGelBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Stable narrow-phase movement for Glacier's shared Storage Cube collision. */
public final class ModelCubeCollisionResolver {
    private static final double EPSILON = 1.0E-6D;
    private static final double BLOCK_QUERY_MARGIN = 0.02D;
    private static final double MAX_CONTINUOUS_SWEEP_DISTANCE = 256.0D;
    private static final double SWEEP_STEP = 0.08D;
    private static final int MAX_SWEEP_STEPS = 3200;
    private static final int SWEEP_BINARY_STEPS = 13;
    private static final int SLIDE_ITERATIONS = 3;
    private static final int BLOCK_RESOLVE_ITERATIONS = 4;
    private static final int PAIR_RESOLVE_ITERATIONS = 3;
    private static final int ENTITY_PLATFORM_RESOLVE_ITERATIONS = 3;
    private static final double ENTITY_PLATFORM_QUERY_MARGIN = 0.12D;
    private static final double CUBE_RECOVERY_SLOP = 0.004D;
    private static final double HELD_CUBE_RECOVERY_SLOP = 1.0E-5D;
    private static final int HELD_CUBE_RESOLVE_ITERATIONS = 8;
    private static final double PLAYER_RECOVERY_SLOP = 0.025D;
    private static final double PLAYER_CONTACT_SLOP = 0.0005D;
    private static final double ROTATION_CONTACT_SLOP = 1.0E-6D;
    private static final double ROTATION_STEP_RADIANS = Math.toRadians(2.0D);
    private static final int ROTATION_BINARY_STEPS = 14;
    private static final double ROTATION_EPSILON_RADIANS = Math.toRadians(0.01D);
    private static final Vector3d DOWN_MODEL_UP = new Vector3d(0.0D, 1.0D, 0.0D);

    /** Last collision-safe body yaw for each live cube on this logical side. */
    private static final Map<Cube, Double> LAST_SAFE_YAW =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Physical Entity#move currently owned by the model narrow phase on this thread. */
    private static final ThreadLocal<Entity> ACTIVE_MODEL_MOVER = new ThreadLocal<>();
    private static final ThreadLocal<Vector3d> ACTIVE_REQUESTED_MOVEMENT = new ThreadLocal<>();
    private static final ThreadLocal<Vector3d> ACTIVE_PRECLIPPED_MOVEMENT = new ThreadLocal<>();

    /** The established Glacier drop fix restores the exact carried position and clears PortalMod's random release kick. */
    private static final int RECENT_DROP_MINIMUM_SUPPRESS_TICKS = 8;
    private static final int RECENT_DROP_COLLISION_GRACE_TICKS = 20;
    private static final double RECENT_DROP_CLEARANCE_MARGIN = 0.08D;
    private static final Map<Cube, RecentDropCollision> RECENT_DROPS =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Cached floor support for sleeping DOWN-gravity model Cubes. */
    private static final Map<Cube, RestingBlockSupport> RESTING_BLOCK_SUPPORT =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Marks the current move as the cheap already-grounded support path. */
    private static final ThreadLocal<Cube> RESTING_SUPPORT_FAST_PATH = new ThreadLocal<>();


    private ModelCubeCollisionResolver() {}

    public static boolean usesExclusivePlayerMovement(PlayerEntity player,
                                                      Vector3d requestedMovement) {
        return player != null
                && !PortalModNativeMomentumGuard.isProtected(player)
                && requestedMovement != null
                && requestedMovement.lengthSqr() > EPSILON * EPSILON
                && requestedMovement.length() <= MAX_CONTINUOUS_SWEEP_DISTANCE
                && player.level != null
                && !player.isSpectator()
                && !player.isPassenger();
    }

    public static void beginModelMovement(Entity entity,
                                          Vector3d requestedMovement) {
        boolean active = entity instanceof PlayerEntity
                ? usesExclusivePlayerMovement((PlayerEntity)entity, requestedMovement)
                : entity instanceof Cube
                && usesExclusiveCubeMovement((Cube)entity, requestedMovement);
        if (active) {
            ACTIVE_MODEL_MOVER.set(entity);
            Vector3d safeRequested = requestedMovement == null
                    ? Vector3d.ZERO
                    : requestedMovement;
            ACTIVE_REQUESTED_MOVEMENT.set(safeRequested);
            ACTIVE_PRECLIPPED_MOVEMENT.set(safeRequested);
        } else if (ACTIVE_MODEL_MOVER.get() == entity) {
            clearActiveModelMovement();
        }
    }

    public static void recordPreClippedMovement(Entity entity,
                                                Vector3d clippedMovement) {
        if (ACTIVE_MODEL_MOVER.get() != entity) {
            return;
        }
        ACTIVE_PRECLIPPED_MOVEMENT.set(
                clippedMovement == null ? Vector3d.ZERO : clippedMovement
        );
    }

    public static Vector3d getRequestedModelMovement(Entity entity) {
        return ACTIVE_MODEL_MOVER.get() == entity
                ? ACTIVE_REQUESTED_MOVEMENT.get()
                : null;
    }

    public static Vector3d getPreClippedModelMovement(Entity entity) {
        return ACTIVE_MODEL_MOVER.get() == entity
                ? ACTIVE_PRECLIPPED_MOVEMENT.get()
                : null;
    }

    public static boolean hasPreClippedModelMovement(Entity entity) {
        Vector3d requested = getRequestedModelMovement(entity);
        Vector3d clipped = getPreClippedModelMovement(entity);
        return requested != null
                && clipped != null
                && requested.subtract(clipped).lengthSqr() > EPSILON * EPSILON;
    }

    public static void endModelMovement(Entity entity) {
        if (ACTIVE_MODEL_MOVER.get() == entity) {
            clearActiveModelMovement();
        }
    }

    private static void clearActiveModelMovement() {
        ACTIVE_MODEL_MOVER.remove();
        ACTIVE_REQUESTED_MOVEMENT.remove();
        ACTIVE_PRECLIPPED_MOVEMENT.remove();
    }

    public static boolean isExclusivePlayerMovement(Entity entity) {
        return entity instanceof PlayerEntity && ACTIVE_MODEL_MOVER.get() == entity;
    }

    /** Registers the exact player/Cube release pair for a very short collision grace. */
    public static void registerRecentPlayerDrop(Cube cube, PlayerEntity player) {
        if (cube == null || player == null || cube.level == null || cube.level != player.level) {
            return;
        }
        if (cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_HOPPING)) {
            RECENT_DROPS.remove(cube);
            return;
        }
        long now = cube.level.getGameTime();
        RECENT_DROPS.put(cube, new RecentDropCollision(
                player.getUUID(),
                now + RECENT_DROP_MINIMUM_SUPPRESS_TICKS,
                now + RECENT_DROP_COLLISION_GRACE_TICKS
        ));
        // The Gravity Mod control bridge caches one result per server tick. A
        // release may occur after it already cached TRUE for this cube, so clear
        // that cached ownership decision immediately at the dismount transition.
        GravityModCompat.invalidateCubePhysicsControlSnapshot(cube);
    }

    /**
     * Suppress Gravity Mod's rigid-body ownership only for an actively carried Cube
     * and its short post-release window when cube hopping is disabled.
     *
     * This deliberately does not depend on the model-collision profile or on the
     * player's world gravity: Gravity Mod's own CubePhysics can take over the Cube
     * as soon as it stops riding its holder, bypassing PortalMod's normal cube-floor
     * and push filters.  For this short interval, CubePhysics#controls(Entity)
     * must return false, just as it does when its global cube-physics option is off.
     * The existing PortalMod/Glacier movement paths then handle the release.
     *
     * This predicate is constant-time and must not call GravityModCompat's
     * isCubePhysicsControlling(), which itself invokes CubePhysics#controls.
     */
    public static boolean shouldSuspendGravityCubePhysics(Cube cube) {
        if (cube == null || cube.level == null || !cube.isAlive()
                || cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_HOPPING)) {
            return false;
        }

        Entity carrier = cube.getVehicle();
        if (carrier instanceof PlayerEntity) {
            return true;
        }

        RecentDropCollision release = RECENT_DROPS.get(cube);
        if (release == null) {
            return false;
        }
        long gameTime = cube.level.getGameTime();
        if (gameTime >= release.expiresAtGameTime || carrier != null) {
            RECENT_DROPS.remove(cube);
            return false;
        }
        // Keep the Gravity Mod rigid-body solver off for the entire short release
        // window. The narrower former-holder collision filters independently regain
        // normal physical contact as soon as the bodies safely separate.
        return true;
    }

    /**
     * Final release-position guard for the genuine under-feet drop exploit.
     *
     * Filtering cube collision after release does not cover every foreign solver:
     * PortalMod and Gravity Mod can both promote a freshly dropped entity to a
     * supporting platform during the same dismount frame. For that special geometry,
     * move the CUBE sideways to the nearest unobstructed non-overlap position rather
     * than letting a solver displace the PLAYER upward. Ordinary forward throws and
     * cubes not directly under the player's feet are completely unchanged.
     */
    public static boolean separateDroppedCubeFromHolder(Cube cube, PlayerEntity holder) {
        if (cube == null || holder == null || cube.level == null || holder.level != cube.level
                || cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_HOPPING)) {
            return false;
        }
        AxisAlignedBB playerBox = holder.getBoundingBox();
        AxisAlignedBB cubeBox = cube.getBoundingBox();
        Vector3d up = GravityModCompat.localToWorld(holder, new Vector3d(0.0D, 1.0D, 0.0D)).normalize();
        Vector3d right = GravityModCompat.localToWorld(holder, new Vector3d(1.0D, 0.0D, 0.0D)).normalize();
        Vector3d forward = GravityModCompat.localToWorld(holder, new Vector3d(0.0D, 0.0D, 1.0D)).normalize();
        if (up.lengthSqr() < 0.9D || right.lengthSqr() < 0.9D || forward.lengthSqr() < 0.9D) {
            return false;
        }

        double supportGap = maximumProjection(cubeBox, up) - minimumProjection(playerBox, up);
        // Just below/inside the player's support plane, never an ordinary throw
        // beside the player or a cube carried above their feet.
        if (supportGap < -0.40D || supportGap > 0.85D
                || projectionOverlap(cubeBox, playerBox, right) <= 0.0D
                || projectionOverlap(cubeBox, playerBox, forward) <= 0.0D) {
            return false;
        }

        Vector3d eyeForward = holder.getLookAngle();
        Vector3d horizontalLook = eyeForward.subtract(up.scale(eyeForward.dot(up)));
        Vector3d preferred = horizontalLook.lengthSqr() > 1.0E-6D
                ? horizontalLook.normalize() : forward;
        Vector3d[] directions = new Vector3d[]{
                preferred, preferred.scale(-1.0D),
                right, right.scale(-1.0D), forward, forward.scale(-1.0D)
        };
        for (Vector3d direction : directions) {
            if (direction.lengthSqr() < 0.9D) continue;
            double centerOffset = cubeBox.getCenter().subtract(playerBox.getCenter()).dot(direction);
            double needed = projectionRadius(cubeBox, direction) + projectionRadius(playerBox, direction)
                    - centerOffset + 0.12D;
            if (needed <= 0.0D || needed > 2.5D) continue;
            Vector3d offset = direction.scale(needed);
            AxisAlignedBB destination = cubeBox.move(offset);
            if (destination.intersects(playerBox) || !cube.level.noCollision(cube, destination)) continue;
            cube.setPos(cube.getX() + offset.x, cube.getY() + offset.y, cube.getZ() + offset.z);
            cube.hasImpulse = true;
            return true;
        }
        // In a sealed chamber there may be no safe displacement. The existing
        // former-holder collision suppression continues to guard that pair.
        return false;
    }

    /**
     * A PortalMod-held Cube is a passenger of the holder.  With cube hopping disabled it must
     * not become a movable floor/platform for that same player (especially under Gravity Mod's
     * relative collision solve).  The gamerule intentionally restores the exploit when enabled.
     */
    public static boolean shouldSuppressHeldCubeCollision(PlayerEntity player, Cube cube) {
        if (player == null || cube == null || player.level == null || cube.level != player.level) return false;
        if (player.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_HOPPING)) return false;
        return cube.isPassenger() && cube.getVehicle() == player;
    }

    public static boolean shouldSuppressPlayerCubeCollision(PlayerEntity player, Cube cube) {
        return shouldSuppressHeldCubeCollision(player, cube)
                || shouldSuppressRecentDropCollision(player, cube);
    }

    /** Holder-only and short-lived; normal players and later Cube contact remain physical. */
    public static boolean shouldSuppressRecentDropCollision(PlayerEntity player, Cube cube) {
        if (player == null || cube == null || player.level == null || cube.level != player.level) {
            return false;
        }
        if (player.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_HOPPING)) {
            RECENT_DROPS.remove(cube);
            return false;
        }

        RecentDropCollision recent = RECENT_DROPS.get(cube);
        if (recent == null) {
            return false;
        }
        long now = player.level.getGameTime();
        if (!cube.isAlive() || now >= recent.expiresAtGameTime) {
            RECENT_DROPS.remove(cube);
            return false;
        }
        if (!recent.playerId.equals(player.getUUID())) {
            return false;
        }
        if (cube.isPassenger()) {
            // A release registration can begin *before* the parent stopRiding() has
            // detached its player. Keep that short-lived guard if it is still being
            // released from this same holder. A different carrier invalidates it.
            if (cube.getVehicle() == player) return true;
            RECENT_DROPS.remove(cube);
            return false;
        }

        /*
         * Suppress for a guaranteed short release window first.  This is intentionally
         * independent of Glacier's model-collision feature: doCubeHopping is a gameplay
         * rule and must also cover PortalMod's legacy AABB path and Gravity Mod fallback.
         * After the minimum window, keep suppressing only while the former holder has not
         * actually cleared the dropped cube, with the one-second hard timeout above.
         */
        if (now < recent.minimumSuppressUntilGameTime) {
            return true;
        }

        AxisAlignedBB cubeBounds = getPhysicalBounds(cube);
        if (cubeBounds == null) {
            cubeBounds = cube.getBoundingBox();
        }
        AxisAlignedBB clearance = cubeBounds.inflate(RECENT_DROP_CLEARANCE_MARGIN);
        if (!player.getBoundingBox().inflate(PLAYER_CONTACT_SLOP).intersects(clearance)) {
            RECENT_DROPS.remove(cube);
            return false;
        }
        return true;
    }

    /** Clips full three-dimensional player movement against the complete rotated cube model. */
    public static Vector3d clipPlayerMovement(PlayerEntity player,
                                              Vector3d requestedMovement) {
        if (!usesExclusivePlayerMovement(player, requestedMovement)) {
            return requestedMovement;
        }

        AxisAlignedBB startBox = player.getBoundingBox();

        // Most player movement happens nowhere near a Cube.  Without this broad phase, a
        // diagonal move can enter vertical + combined tangent + X/Z + Z/X narrow phases,
        // each issuing its own entity query merely to learn that no model Cube is present.
        // One deliberately generous query safely rejects the common no-Cube case.
        if (!hasPotentialPlayerModelCollision(player, startBox, requestedMovement)) {
            return requestedMovement;
        }

        // DOWN is the reference behavior: support movement is resolved before tangent movement.
        Vector3d localRequested = GravityModCompat.worldToLocal(player, requestedMovement);
        Vector3d localVertical = new Vector3d(0.0D, localRequested.y, 0.0D);
        Vector3d vertical = GravityModCompat.localToWorld(player, localVertical);

        Vector3d acceptedVertical = Vector3d.ZERO;
        if (vertical.lengthSqr() > EPSILON * EPSILON) {
            acceptedVertical = clipPlayerMovementSegment(
                    player,
                    startBox,
                    vertical
            );
        }

        Vector3d localTangent = new Vector3d(localRequested.x, 0.0D, localRequested.z);
        Vector3d acceptedTangent = Vector3d.ZERO;
        if (localTangent.lengthSqr() > EPSILON * EPSILON) {
            acceptedTangent = clipPlayerTangentMovement(
                    player,
                    startBox.move(acceptedVertical),
                    localTangent
            );
        }

        Vector3d base = acceptedVertical.add(acceptedTangent);
        Vector3d stepped = tryPlayerModelStep(
                player,
                startBox,
                localRequested,
                localTangent,
                acceptedVertical,
                acceptedTangent,
                base
        );
        return stepped == null ? base : stepped;
    }

    private static boolean hasPotentialPlayerModelCollision(
            PlayerEntity player,
            AxisAlignedBB startBox,
            Vector3d requestedMovement) {
        if (player == null || player.level == null || startBox == null) {
            return false;
        }
        Vector3d movement = requestedMovement == null ? Vector3d.ZERO : requestedMovement;
        AxisAlignedBB query = startBox.expandTowards(movement).inflate(1.25D);
        Entity suppressed = getSuppressedOrbitPlatform(player);
        return !player.level.getEntities(
                player,
                query,
                entity -> entity instanceof Cube
                        && entity != suppressed
                        && !player.isPassengerOfSameVehicle(entity)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)entity)
                        && entity.isAlive()
                        && ModelCubeCollisionProfiles.usesModelCollision(entity)
                        && !CubeLockdown.hasNoEntityCollision(entity)
        ).isEmpty();
    }

    /** Sweeps one movement component and removes only velocity entering the first contacted surface. */
    private static Vector3d clipPlayerMovementSegment(PlayerEntity player,
                                                       AxisAlignedBB startBox,
                                                       Vector3d requestedMovement) {
        Vector3d accepted = Vector3d.ZERO;
        Vector3d remaining = requestedMovement;

        for (int iteration = 0; iteration < SLIDE_ITERATIONS; iteration++) {
            if (remaining.lengthSqr() <= EPSILON * EPSILON) {
                break;
            }

            AxisAlignedBB iterationBox = startBox.move(accepted);
            SweepHit hit = findFirstPlayerHit(player, iterationBox, remaining);
            if (hit == null) {
                accepted = accepted.add(remaining);
                break;
            }

            Vector3d advance = remaining.scale(hit.safeT);
            accepted = accepted.add(advance);

            Vector3d leftover = remaining.scale(1.0D - hit.safeT);
            double intoSurface = leftover.dot(hit.normal);
            if (intoSurface < 0.0D) {
                leftover = leftover.subtract(hit.normal.scale(intoSurface));
            }

            if (advance.lengthSqr() <= EPSILON * EPSILON
                    && leftover.subtract(remaining).lengthSqr() <= EPSILON * EPSILON) {
                break;
            }
            remaining = leftover;
        }
        return accepted;
    }

    /** Preserves player strafing along a Cube face. */
    private static Vector3d clipPlayerTangentMovement(PlayerEntity player,
                                                       AxisAlignedBB startBox,
                                                       Vector3d localTangent) {
        Vector3d worldTangent = GravityModCompat.localToWorld(player, localTangent);
        Vector3d combined = clipPlayerMovementSegment(player, startBox, worldTangent);

        Vector3d localX = new Vector3d(localTangent.x, 0.0D, 0.0D);
        Vector3d localZ = new Vector3d(0.0D, 0.0D, localTangent.z);
        Vector3d worldX = GravityModCompat.localToWorld(player, localX);
        Vector3d worldZ = GravityModCompat.localToWorld(player, localZ);

        Vector3d xThenZ = clipPlayerMovementInOrder(player, startBox, worldX, worldZ);
        Vector3d zThenX = clipPlayerMovementInOrder(player, startBox, worldZ, worldX);

        Vector3d best = combined;
        best = betterPlayerSlide(best, xThenZ, worldTangent);
        best = betterPlayerSlide(best, zThenX, worldTangent);
        return best;
    }

    private static Vector3d clipPlayerMovementInOrder(PlayerEntity player,
                                                       AxisAlignedBB startBox,
                                                       Vector3d first,
                                                       Vector3d second) {
        Vector3d acceptedFirst = first.lengthSqr() <= EPSILON * EPSILON
                ? Vector3d.ZERO
                : clipPlayerMovementSegment(player, startBox, first);
        Vector3d acceptedSecond = second.lengthSqr() <= EPSILON * EPSILON
                ? Vector3d.ZERO
                : clipPlayerMovementSegment(player, startBox.move(acceptedFirst), second);
        return acceptedFirst.add(acceptedSecond);
    }

    private static Vector3d betterPlayerSlide(Vector3d current,
                                               Vector3d candidate,
                                               Vector3d requested) {
        if (candidate == null) {
            return current == null ? Vector3d.ZERO : current;
        }
        if (current == null) {
            return candidate;
        }

        double currentProgress = current.dot(requested);
        double candidateProgress = candidate.dot(requested);
        if (candidateProgress > currentProgress + EPSILON) {
            return candidate;
        }
        if (Math.abs(candidateProgress - currentProgress) <= EPSILON
                && candidate.lengthSqr() > current.lengthSqr() + EPSILON) {
            return candidate;
        }
        return current;
    }


    /** Restores vanilla/Gravity Mod step-up semantics for exact model bodies. */
    private static Vector3d tryPlayerModelStep(PlayerEntity player,
                                                AxisAlignedBB startBox,
                                                Vector3d localRequested,
                                                Vector3d localTangent,
                                                Vector3d acceptedVertical,
                                                Vector3d acceptedTangent,
                                                Vector3d base) {
        if (player == null
                || player.maxUpStep <= 0.0F
                || localTangent.lengthSqr() <= EPSILON * EPSILON) {
            return null;
        }

        Vector3d requestedTangent = GravityModCompat.localToWorld(player, localTangent);
        if (acceptedTangent.subtract(requestedTangent).lengthSqr() <= EPSILON * EPSILON) {
            return null;
        }

        Vector3d localAcceptedVertical = GravityModCompat.worldToLocal(player, acceptedVertical);
        boolean clippedWhileFalling = localRequested.y < -EPSILON
                && Math.abs(localAcceptedVertical.y - localRequested.y) > EPSILON;
        if (!player.isOnGround() && !clippedWhileFalling) {
            return null;
        }

        double stepHeight = Math.max(0.0D, player.maxUpStep);
        Vector3d requestedLift = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, stepHeight, 0.0D));
        Vector3d acceptedLift = clipPlayerMovementSegment(player, startBox, requestedLift);
        double acceptedLocalLift = GravityModCompat.worldToLocal(player, acceptedLift).y;
        if (acceptedLocalLift <= EPSILON) {
            return null;
        }

        AxisAlignedBB liftedBox = startBox.move(acceptedLift);
        Vector3d steppedTangent = clipPlayerTangentMovement(
                player, liftedBox, localTangent);
        Vector3d stepped = acceptedLift.add(steppedTangent);

        // Settle back toward the original requested local-Y displacement.
        double steppedLocalY = GravityModCompat.worldToLocal(player, stepped).y;
        double settleLocalY = localRequested.y - steppedLocalY;
        Vector3d settleRequest = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, settleLocalY, 0.0D));
        Vector3d settled = settleRequest.lengthSqr() <= EPSILON * EPSILON
                ? Vector3d.ZERO
                : clipPlayerMovementSegment(
                        player, startBox.move(stepped), settleRequest);
        Vector3d candidate = stepped.add(settled);

        double baseProgress = localHorizontalDistanceSqr(player, base);
        double candidateProgress = localHorizontalDistanceSqr(player, candidate);
        if (candidateProgress <= baseProgress + EPSILON) {
            return null;
        }

        // A step candidate must not exceed the entity's configured step height above the originally requested local vertical displacement.
        double candidateLocalY = GravityModCompat.worldToLocal(player, candidate).y;
        if (candidateLocalY - localRequested.y > stepHeight + 1.0E-4D) {
            return null;
        }
        return candidate;
    }

    private static double localHorizontalDistanceSqr(Entity entity, Vector3d movement) {
        Vector3d local = GravityModCompat.worldToLocal(entity, movement);
        return local.x * local.x + local.z * local.z;
    }

    /** True when Glacier fully owns this cube movement and vanilla AABB collision must be bypassed. */
    public static boolean usesExclusiveCubeMovement(Cube cube,
                                                    Vector3d requestedMovement) {
        if (cube == null
                || requestedMovement == null
                || ModelCubeCollisionProfiles.getProfile(cube) == null
                || cube.level == null
                || CubeLockdown.hasNoEntityCollision(cube)
                || GravityModCompat.isCubePhysicsControlling(cube)
                || requestedMovement.length() > MAX_CONTINUOUS_SWEEP_DISTANCE) {
            return false;
        }
        return !(cube instanceof ITeleportable2)
                || !((ITeleportable2)cube).hasJustUsedPortal();
    }

    /** Clips every Cube movement before Entity#move. */
    public static Vector3d clipCubeMovement(Cube cube,
                                            Vector3d requestedMovement) {
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null
                || cube.level == null
                || CubeLockdown.hasNoEntityCollision(cube)
                || GravityModCompat.isCubePhysicsControlling(cube)) {
            // Gravity Mod's rigid-body solver owns movement/impulses for its controlled cubes.
            // Glacier keeps the oriented model profile active for interaction/hitbox queries only.
            return requestedMovement;
        }

        if (cube instanceof ITeleportable2
                && ((ITeleportable2)cube).hasJustUsedPortal()) {
            LAST_SAFE_YAW.put(
                    cube,
                    ModelCubeCollisionProfile.getEntityYawRadians(cube)
            );
            return requestedMovement;
        }

        // PortalMod rotates held cubes before it calls Entity#move.
        clipCubeRotation(cube, profile);

        if (requestedMovement == null
                || requestedMovement.lengthSqr() <= EPSILON * EPSILON
                || requestedMovement.length() > MAX_CONTINUOUS_SWEEP_DISTANCE) {
            return requestedMovement;
        }

        Vector3d startPosition = cube.position();

        // A model profile is only returned for DOWN-gravity Cubes, so this hot path is
        // already in world coordinates. Avoid reflective Gravity Mod vector transforms.
        Vector3d localRequested = requestedMovement;

        // Sleeping Cubes receive gravity's tiny downward move every tick. Running that
        // request through the continuous sweep + 13-step binary search is the dominant
        // idle MBC cost. If the Cube is already grounded on the same unchanged block,
        // the correct accepted movement is exactly zero and one cached BlockState check
        // is enough. Removed/changed support immediately falls back to the full solver.
        double tangentSqr = localRequested.x * localRequested.x
                + localRequested.z * localRequested.z;
        if (cube.isOnGround()
                && localRequested.y < -EPSILON
                && tangentSqr <= EPSILON * EPSILON
                && hasStableRestingBlockSupport(cube, profile)) {
            RESTING_SUPPORT_FAST_PATH.set(cube);
            return Vector3d.ZERO;
        }
        if (RESTING_SUPPORT_FAST_PATH.get() == cube) {
            RESTING_SUPPORT_FAST_PATH.remove();
        }

        Vector3d vertical = new Vector3d(0.0D, localRequested.y, 0.0D);
        Vector3d tangent = new Vector3d(localRequested.x, 0.0D, localRequested.z);

        Vector3d accepted = Vector3d.ZERO;
        if (vertical.lengthSqr() > EPSILON * EPSILON) {
            Vector3d clippedVertical = clipCubeMovementSegment(
                    cube,
                    profile,
                    startPosition,
                    vertical
            );
            accepted = accepted.add(clippedVertical);
        }

        if (tangent.lengthSqr() > EPSILON * EPSILON) {
            Vector3d clippedTangent = clipCubeMovementSegment(
                    cube,
                    profile,
                    startPosition.add(accepted),
                    tangent
            );
            accepted = accepted.add(clippedTangent);
        }
        return accepted;
    }

    /**
     * Block-only continuous sweep for a cube-specific scripted movement that must respect
     * Glacier's current MBC body even while Gravity Mod owns the cube's normal rigid-body solve.
     *
     * This is intentionally NOT the normal cube movement solver: it does not touch velocity,
     * grounding, entity/cube impulses, yaw, recovery, or Gravity Mod state. It only returns the
     * largest safe fraction of one requested translation before the current Glacier model body
     * would enter a block. Orbit Cube uses this for its explicit hover/repulsion correction so
     * that scripted move cannot tunnel through a ceiling after normal MBC pre-clipping is
     * correctly bypassed for Gravity-Mod-controlled cubes.
     */
    public static Vector3d clipScriptedModelMovementAgainstBlocks(Cube cube,
                                                                   Vector3d requestedMovement) {
        if (cube == null || requestedMovement == null
                || requestedMovement.lengthSqr() <= EPSILON * EPSILON) {
            return requestedMovement == null ? Vector3d.ZERO : requestedMovement;
        }
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null || cube.level == null) {
            return requestedMovement;
        }

        Vector3d startPosition = cube.position();
        int steps = sweepSteps(requestedMovement);
        double previousT = 0.0D;
        for (int step = 1; step <= steps; step++) {
            double currentT = (double)step / (double)steps;
            Vector3d samplePosition = startPosition.add(requestedMovement.scale(currentT));
            if (!hasModelBlockOverlapAt(cube, profile, samplePosition, requestedMovement)) {
                previousT = currentT;
                continue;
            }

            double low = previousT;
            double high = currentT;
            for (int i = 0; i < SWEEP_BINARY_STEPS; i++) {
                double middle = (low + high) * 0.5D;
                Vector3d probePosition = startPosition.add(requestedMovement.scale(middle));
                if (hasModelBlockOverlapAt(cube, profile, probePosition, requestedMovement)) {
                    high = middle;
                } else {
                    low = middle;
                }
            }
            return requestedMovement.scale(low);
        }
        return requestedMovement;
    }

    private static boolean hasModelBlockOverlapAt(Cube cube,
                                                   ModelCubeCollisionProfile profile,
                                                   Vector3d entityPosition,
                                                   Vector3d requestedMovement) {
        List<OrientedCollisionBox> pieces = profile.buildDownGravityCube(
                cube, entityPosition, ModelCubeCollisionProfile.getEntityYawRadians(cube));
        AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
        if (bounds == null) {
            return false;
        }
        for (AxisAlignedBB blockBox : getBlockCollisionBoxes(
                cube, bounds.inflate(BLOCK_QUERY_MARGIN))) {
            for (OrientedCollisionBox piece : pieces) {
                Vector3d correction = piece.getCorrectionFrom(blockBox);
                if (correction == null) {
                    continue;
                }
                // Existing floor/support overlap is harmless while the scripted controller is
                // moving AWAY from it. Only a separating correction that points against the
                // requested translation is a blocking contact for this sweep.
                if (requestedMovement == null
                        || requestedMovement.lengthSqr() <= EPSILON * EPSILON
                        || correction.dot(requestedMovement) < -EPSILON) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Vector3d clipCubeMovementSegment(Cube cube,
                                                     ModelCubeCollisionProfile profile,
                                                     Vector3d startPosition,
                                                     Vector3d requestedMovement) {
        Vector3d accepted = Vector3d.ZERO;
        Vector3d remaining = requestedMovement;

        for (int iteration = 0; iteration < SLIDE_ITERATIONS; iteration++) {
            if (remaining.lengthSqr() <= EPSILON * EPSILON) {
                break;
            }

            Vector3d iterationStart = startPosition.add(accepted);
            SweepHit hit = findFirstCubeHit(cube, profile, iterationStart, remaining);
            if (hit == null) {
                accepted = accepted.add(remaining);
                break;
            }

            Vector3d advance = remaining.scale(hit.safeT);
            accepted = accepted.add(advance);

            Vector3d leftover = remaining.scale(1.0D - hit.safeT);
            double intoSurface = leftover.dot(hit.normal);
            if (intoSurface < 0.0D) {
                leftover = leftover.subtract(hit.normal.scale(intoSurface));
            }

            if (advance.lengthSqr() <= EPSILON * EPSILON
                    && leftover.subtract(remaining).lengthSqr() <= EPSILON * EPSILON) {
                break;
            }
            remaining = leftover;
        }
        return accepted;
    }


    /** Sweeps a cube's body yaw from its last accepted orientation to the orientation PortalMod requested this tick. */
    private static void clipCubeRotation(Cube cube,
                                         ModelCubeCollisionProfile profile) {
        double targetYaw = ModelCubeCollisionProfile.getEntityYawRadians(cube);
        if (!Double.isFinite(targetYaw)) {
            return;
        }

        Double storedYaw = LAST_SAFE_YAW.get(cube);

        // The overwhelmingly common case is a Cube whose body yaw has not changed.
        // Rotation collision exists only to constrain an actual yaw change; re-scanning
        // blocks and nearby entities for an unchanged orientation every tick is wasted work.
        if (storedYaw != null && Double.isFinite(storedYaw)) {
            double unchangedStart = unwrapNear(storedYaw, targetYaw);
            double unchangedDelta = wrapRadians(targetYaw - unchangedStart);
            if (Math.abs(unchangedDelta) <= ROTATION_EPSILON_RADIANS) {
                LAST_SAFE_YAW.put(cube, targetYaw);
                return;
            }
        }

        double startYaw;
        if (storedYaw != null && Double.isFinite(storedYaw)) {
            startYaw = storedYaw;
        } else {
            double oldYaw = Math.toRadians(cube.yBodyRotO);
            startYaw = Double.isFinite(oldYaw) ? oldYaw : targetYaw;

            // A newly observed cube may already have a valid target yaw (spawn, chunk load, or portal discontinuity).
            if (hasRotationCollision(cube, profile, startYaw)
                    && !hasRotationCollision(cube, profile, targetYaw)) {
                startYaw = targetYaw;
            }
        }

        startYaw = unwrapNear(startYaw, targetYaw);
        double yawDelta = wrapRadians(targetYaw - startYaw);
        if (Math.abs(yawDelta) <= ROTATION_EPSILON_RADIANS) {
            if (hasRotationCollision(cube, profile, targetYaw)
                    && !hasRotationCollision(cube, profile, startYaw)) {
                setCubeYaw(cube, startYaw);
                LAST_SAFE_YAW.put(cube, startYaw);
            } else {
                LAST_SAFE_YAW.put(cube, targetYaw);
            }
            return;
        }

        if (hasRotationCollision(cube, profile, startYaw)) {
            // Deep-overlap recovery remains responsible for an externally teleported/spawned invalid state.
            LAST_SAFE_YAW.put(cube, targetYaw);
            return;
        }

        int steps = Math.max(1, (int)Math.ceil(
                Math.abs(yawDelta) / ROTATION_STEP_RADIANS
        ));
        double previousT = 0.0D;

        for (int step = 1; step <= steps; step++) {
            double currentT = (double)step / (double)steps;
            double sampleYaw = startYaw + yawDelta * currentT;
            if (!hasRotationCollision(cube, profile, sampleYaw)) {
                previousT = currentT;
                continue;
            }

            double low = previousT;
            double high = currentT;
            for (int i = 0; i < ROTATION_BINARY_STEPS; i++) {
                double middle = (low + high) * 0.5D;
                double probeYaw = startYaw + yawDelta * middle;
                if (hasRotationCollision(cube, profile, probeYaw)) {
                    high = middle;
                } else {
                    low = middle;
                }
            }

            double safeYaw = startYaw + yawDelta * low;
            setCubeYaw(cube, safeYaw);
            LAST_SAFE_YAW.put(cube, safeYaw);
            return;
        }

        LAST_SAFE_YAW.put(cube, targetYaw);
    }

    private static boolean hasRotationCollision(Cube cube,
                                                ModelCubeCollisionProfile profile,
                                                double yawRadians) {
        List<OrientedCollisionBox> pieces = profile.build(
                cube,
                cube.position(),
                yawRadians
        );
        AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
        if (bounds == null) {
            return false;
        }

        Vector3d cubeSupportAxis = DOWN_MODEL_UP;
        for (AxisAlignedBB blockBox : getBlockCollisionBoxes(
                cube,
                bounds.inflate(BLOCK_QUERY_MARGIN))) {
            // A floor/platform touching only the model's bottom support plane must not pin yaw.
            // Treating that contact as a tangent rotation collision is what made frictionless
            // cubes slowly settle onto one magic angle and stop gliding.
            if (isPureDownSupportContact(bounds, blockBox)) continue;
            for (OrientedCollisionBox piece : pieces) {
                Vector3d correction =
                        piece.getTangentCorrectionFrom(blockBox, cubeSupportAxis);
                if (correction != null
                        && correction.length() > ROTATION_CONTACT_SLOP) {
                    return true;
                }
            }
        }

        for (AxisAlignedBB entityBox : getStandableEntityCollisionBoxes(
                cube, bounds.inflate(ENTITY_PLATFORM_QUERY_MARGIN))) {
            if (isPureDownSupportContact(bounds, entityBox)) continue;
            for (OrientedCollisionBox piece : pieces) {
                Vector3d correction = piece.getTangentCorrectionFrom(
                        entityBox, cubeSupportAxis);
                if (correction != null
                        && correction.length() > ROTATION_CONTACT_SLOP) {
                    return true;
                }
            }
        }

        List<Entity> nearby = cube.level.getEntities(
                cube,
                bounds.inflate(0.30D),
                entity -> isSpecialCubeCollisionCandidate(cube, entity)
        );

        for (Entity entity : nearby) {
            if (entity instanceof PlayerEntity) {
                PlayerEntity player = (PlayerEntity)entity;
                AxisAlignedBB playerBox = getCubePlayerCollisionBox(cube, player, bounds);
                if (!bounds.intersects(playerBox)) {
                    continue;
                }
                for (OrientedCollisionBox piece : pieces) {
                    Vector3d correction = piece.getTangentCorrectionFrom(
                            playerBox,
                            getLocalUp(player)
                    );
                    if (correction != null
                            && correction.length() > ROTATION_CONTACT_SLOP) {
                        return true;
                    }
                }
                continue;
            }

            Cube other = (Cube)entity;
            if (other == cube) {
                continue;
            }

            ModelCubeCollisionProfile otherProfile =
                    ModelCubeCollisionProfiles.getProfile(other);
            if (otherProfile == null) {
                continue;
            }

            List<OrientedCollisionBox> otherPieces = otherProfile.buildDownGravityCube(other);
            AxisAlignedBB otherBounds =
                    ModelCubeCollisionProfile.getBounds(otherPieces);
            if (otherBounds == null || !bounds.intersects(otherBounds)) {
                continue;
            }

            for (OrientedCollisionBox piece : pieces) {
                for (OrientedCollisionBox otherPiece : otherPieces) {
                    Vector3d correction =
                            piece.getTangentCorrectionFrom(otherPiece, cubeSupportAxis);
                    if (correction != null
                            && correction.length() > ROTATION_CONTACT_SLOP) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isPureDownSupportContact(AxisAlignedBB modelBounds, AxisAlignedBB obstacle) {
        if (modelBounds == null || obstacle == null) return false;
        double gap = modelBounds.minY - obstacle.maxY;
        if (gap < -0.040D || gap > 0.055D) return false;
        double overlapX = Math.min(modelBounds.maxX, obstacle.maxX) - Math.max(modelBounds.minX, obstacle.minX);
        double overlapZ = Math.min(modelBounds.maxZ, obstacle.maxZ) - Math.max(modelBounds.minZ, obstacle.minZ);
        return overlapX > 0.005D && overlapZ > 0.005D;
    }

    /** Returns the player body that an incoming model-collision cube should use. */
    private static AxisAlignedBB getCubePlayerCollisionBox(Cube cube,
                                                            PlayerEntity player,
                                                            AxisAlignedBB cubeBounds) {
        AxisAlignedBB current = player.getBoundingBox();
        if (cubeBounds == null) {
            return current;
        }

        // A 3.0x-or-larger cube is always a crushing body.
        if (!CubePhysicalProperties.isThreeXOrLarger(cube)
                && isCubeHeadCollisionEnabled(cube)) {
            return isBoundsOnPlayerHeadSide(player, current, cubeBounds)
                    ? getPlayerCollisionBoxForPose(player, Pose.STANDING)
                    : current;
        }

        AxisAlignedBB crawling = getPlayerCollisionBoxForPose(player, Pose.SWIMMING);
        return isBoundsAtOrBeyondPoseHead(player, crawling, cubeBounds)
                ? crawling
                : current;
    }

    /** Used only during canEnterPose(STANDING). */
    public static boolean isCubeHeadPoseCollisionCandidate(PlayerEntity player,
                                                            Entity candidate,
                                                            AxisAlignedBB requestedStandingBox) {
        if (!(candidate instanceof Cube)
                || player == null
                || requestedStandingBox == null
                || candidate.level != player.level
                || !candidate.isAlive()
                || !isCubeHeadCollisionEnabled(candidate)
                || CubePhysicalProperties.isThreeXOrLarger((Cube)candidate)
                || !ModelCubeCollisionProfiles.usesModelCollision(candidate)
                || CubeLockdown.hasNoEntityCollision(candidate)) {
            return false;
        }

        Cube cube = (Cube)candidate;
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        AxisAlignedBB cubeBounds = profile == null ? null : profile.getBoundsDownGravityCube(cube);
        return cubeBounds != null
                && cubeBounds.intersects(requestedStandingBox.inflate(0.002D))
                && isBoundsOnPlayerHeadSide(player, requestedStandingBox, cubeBounds);
    }


    /** Classifies a cube against the head plane of a specific pose box. */
    private static boolean isBoundsAtOrBeyondPoseHead(PlayerEntity player,
                                                       AxisAlignedBB poseBox,
                                                       AxisAlignedBB cubeBounds) {
        final double margin = 0.025D;
        Direction gravity = GravityModCompat.getDirection(player);
        switch (gravity) {
            case UP:
                return overlaps(cubeBounds.minX, cubeBounds.maxX, poseBox.minX, poseBox.maxX)
                        && overlaps(cubeBounds.minZ, cubeBounds.maxZ, poseBox.minZ, poseBox.maxZ)
                        && cubeBounds.maxY <= poseBox.minY + margin;
            case NORTH:
                return overlaps(cubeBounds.minX, cubeBounds.maxX, poseBox.minX, poseBox.maxX)
                        && overlaps(cubeBounds.minY, cubeBounds.maxY, poseBox.minY, poseBox.maxY)
                        && cubeBounds.minZ >= poseBox.maxZ - margin;
            case SOUTH:
                return overlaps(cubeBounds.minX, cubeBounds.maxX, poseBox.minX, poseBox.maxX)
                        && overlaps(cubeBounds.minY, cubeBounds.maxY, poseBox.minY, poseBox.maxY)
                        && cubeBounds.maxZ <= poseBox.minZ + margin;
            case WEST:
                return overlaps(cubeBounds.minY, cubeBounds.maxY, poseBox.minY, poseBox.maxY)
                        && overlaps(cubeBounds.minZ, cubeBounds.maxZ, poseBox.minZ, poseBox.maxZ)
                        && cubeBounds.minX >= poseBox.maxX - margin;
            case EAST:
                return overlaps(cubeBounds.minY, cubeBounds.maxY, poseBox.minY, poseBox.maxY)
                        && overlaps(cubeBounds.minZ, cubeBounds.maxZ, poseBox.minZ, poseBox.maxZ)
                        && cubeBounds.maxX <= poseBox.minX + margin;
            case DOWN:
            default:
                return overlaps(cubeBounds.minX, cubeBounds.maxX, poseBox.minX, poseBox.maxX)
                        && overlaps(cubeBounds.minZ, cubeBounds.maxZ, poseBox.minZ, poseBox.maxZ)
                        && cubeBounds.minY >= poseBox.maxY - margin;
        }
    }

    private static boolean overlaps(double firstMin,
                                    double firstMax,
                                    double secondMin,
                                    double secondMax) {
        return firstMax > secondMin + EPSILON
                && firstMin < secondMax - EPSILON;
    }

    private static boolean isCubeHeadCollisionEnabled(Entity entity) {
        return entity != null
                && entity.level != null
                && entity.level.getGameRules().getBoolean(GameRuleInit.CUBE_HEAD_COLLISION);
    }

    private static boolean isBoundsOnPlayerHeadSide(PlayerEntity player,
                                                     AxisAlignedBB playerBox,
                                                     AxisAlignedBB cubeBounds) {
        Vector3d localUp = GravityModCompat.localToWorld(
                player,
                new Vector3d(0.0D, 1.0D, 0.0D)
        );
        if (localUp.lengthSqr() <= EPSILON * EPSILON) {
            localUp = new Vector3d(0.0D, 1.0D, 0.0D);
        }

        Vector3d playerCenter = new Vector3d(
                (playerBox.minX + playerBox.maxX) * 0.5D,
                (playerBox.minY + playerBox.maxY) * 0.5D,
                (playerBox.minZ + playerBox.maxZ) * 0.5D
        );
        Vector3d cubeCenter = new Vector3d(
                (cubeBounds.minX + cubeBounds.maxX) * 0.5D,
                (cubeBounds.minY + cubeBounds.maxY) * 0.5D,
                (cubeBounds.minZ + cubeBounds.maxZ) * 0.5D
        );
        return cubeCenter.subtract(playerCenter).dot(localUp.normalize()) > 0.05D;
    }

    /** Builds a pose-height box anchored to the player's gravity-relative feet. */
    private static AxisAlignedBB getPlayerCollisionBoxForPose(PlayerEntity player,
                                                               Pose targetPose) {
        AxisAlignedBB current = player.getBoundingBox();
        Direction gravity = GravityModCompat.getDirection(player);

        double currentExtent;
        switch (gravity.getAxis()) {
            case X:
                currentExtent = current.maxX - current.minX;
                break;
            case Z:
                currentExtent = current.maxZ - current.minZ;
                break;
            case Y:
            default:
                currentExtent = current.maxY - current.minY;
                break;
        }

        float targetBaseHeight = player.getDimensions(targetPose).height;
        float currentBaseHeight = player.getDimensions(player.getPose()).height;
        double targetExtent = currentBaseHeight > EPSILON
                ? currentExtent * ((double)targetBaseHeight / (double)currentBaseHeight)
                : targetBaseHeight;
        targetExtent = Math.max(EPSILON, targetExtent);

        switch (gravity) {
            case UP:
                return new AxisAlignedBB(
                        current.minX, current.maxY - targetExtent, current.minZ,
                        current.maxX, current.maxY, current.maxZ
                );
            case NORTH:
                return new AxisAlignedBB(
                        current.minX, current.minY, current.minZ,
                        current.maxX, current.maxY, current.minZ + targetExtent
                );
            case SOUTH:
                return new AxisAlignedBB(
                        current.minX, current.minY, current.maxZ - targetExtent,
                        current.maxX, current.maxY, current.maxZ
                );
            case WEST:
                return new AxisAlignedBB(
                        current.minX, current.minY, current.minZ,
                        current.minX + targetExtent, current.maxY, current.maxZ
                );
            case EAST:
                return new AxisAlignedBB(
                        current.maxX - targetExtent, current.minY, current.minZ,
                        current.maxX, current.maxY, current.maxZ
                );
            case DOWN:
            default:
                return new AxisAlignedBB(
                        current.minX, current.minY, current.minZ,
                        current.maxX, current.minY + targetExtent, current.maxZ
                );
        }
    }

    private static Vector3d getLocalUp(Entity entity) {
        Vector3d up = GravityModCompat.localToWorld(
                entity,
                new Vector3d(0.0D, 1.0D, 0.0D)
        );
        return up == null || up.lengthSqr() <= EPSILON * EPSILON
                ? new Vector3d(0.0D, 1.0D, 0.0D)
                : up.normalize();
    }

    private static void setCubeYaw(Cube cube, double yawRadians) {
        float yawDegrees = (float)Math.toDegrees(yawRadians);
        cube.yRot = yawDegrees;
        cube.yBodyRot = yawDegrees;
        cube.yHeadRot = yawDegrees;
    }

    private static double wrapRadians(double radians) {
        while (radians <= -Math.PI) {
            radians += Math.PI * 2.0D;
        }
        while (radians > Math.PI) {
            radians -= Math.PI * 2.0D;
        }
        return radians;
    }

    private static double unwrapNear(double radians, double reference) {
        return reference - wrapRadians(reference - radians);
    }

    /** Applies velocity/ground state after a pre-movement clip. */
    public static void finishClippedMovement(Entity entity,
                                             Vector3d requested,
                                             Vector3d clipped) {
        if (entity == null || requested == null || clipped == null) {
            return;
        }

        Vector3d outward = clipped.subtract(requested);
        if (outward.lengthSqr() <= EPSILON * EPSILON) {
            return;
        }

        Vector3d velocityBeforeCancel = entity.getDeltaMovement();
        boolean restingSupportFastPath = entity instanceof Cube
                && RESTING_SUPPORT_FAST_PATH.get() == entity;
        if (restingSupportFastPath) {
            RESTING_SUPPORT_FAST_PATH.remove();
        }

        // A Cube using Glacier's model profile is necessarily DOWN gravity. Keep the
        // player/other-entity path gravity-aware, but do not reflect through Gravity Mod
        // again for an already-established DOWN model Cube.
        boolean activeDownModelCube = entity instanceof Cube
                && ACTIVE_MODEL_MOVER.get() == entity;
        Vector3d localRequested = activeDownModelCube
                ? requested
                : GravityModCompat.worldToLocal(entity, requested);
        Vector3d localClipped = activeDownModelCube
                ? clipped
                : GravityModCompat.worldToLocal(entity, clipped);
        boolean localLandingCollision = localRequested.y < -EPSILON
                && Math.abs(localClipped.y - localRequested.y) > EPSILON;

        // Gravity Mod owns alternate-direction collision flags and movement noise inside Entity#move.
        if (!activeDownModelCube && GravityModCompat.isNonDownGravity(entity)) {
            cancelVelocityInto(entity, outward);
            if (localLandingCollision) {
                entity.setOnGround(true);
                if (entity instanceof Cube) {
                    applyCubeModelLandingCallbacks((Cube)entity, velocityBeforeCancel);
                } else {
                    entity.fallDistance = 0.0F;
                }
            }
            return;
        }

        boolean horizontalCollision = Math.abs(clipped.x - requested.x) > EPSILON
                || Math.abs(clipped.z - requested.z) > EPSILON;
        boolean verticalCollision = Math.abs(clipped.y - requested.y) > EPSILON;

        if (horizontalCollision) {
            entity.horizontalCollision = true;
        }
        if (verticalCollision) {
            entity.verticalCollision = true;
        }

        cancelVelocityInto(entity, outward);

        if (verticalCollision && requested.y < -EPSILON) {
            if (entity instanceof Cube) {
                Cube cube = (Cube)entity;
                if (restingSupportFastPath) {
                    // This was not a new landing; gravity merely pushed an already sleeping
                    // Cube into its unchanged cached support. Do not rescan the support or
                    // replay fallOn/updateEntityAfterFallOn callbacks 20 times per second.
                    cube.setOnGround(true);
                    cube.fallDistance = 0.0F;
                } else {
                    // Use the real block touched by the model body.
                    applyCubeModelLandingCallbacks(cube, velocityBeforeCancel);
                }
            } else {
                // The removed legacy Cube AABB used to route player/model landings through vanilla's fall-damage path.
                if (entity instanceof net.minecraft.entity.LivingEntity
                        && entity.level != null
                        && !entity.level.isClientSide
                        && entity.fallDistance > 0.0F) {
                    ((net.minecraft.entity.LivingEntity)entity)
                            .causeFallDamage(entity.fallDistance, 1.0F);
                }
                entity.setOnGround(true);
                entity.fallDistance = 0.0F;
            }
        }
    }

    /** Runs the vanilla landing hook against the block actually supporting the Cube's model body. */
    private static void applyCubeModelLandingCallbacks(Cube cube,
                                                        Vector3d preImpactVelocity) {
        if (cube == null || cube.level == null) return;
        ModelBlockContact support = findModelSupportBlock(cube, 0.055D);
        float accumulatedFall = cube.fallDistance;

        if (support != null) {
            rememberRestingBlockSupport(cube, support);
            support.state.getBlock().fallOn(
                    cube.level, support.pos, cube, accumulatedFall);
            cube.setOnGround(true);
            cube.fallDistance = 0.0F;

            // Entity#move normally calls updateEntityAfterFallOn with the impact velocity still available.
            Vector3d currentLocal = GravityModCompat.worldToLocal(
                    cube, cube.getDeltaMovement());
            Vector3d impactLocal = GravityModCompat.worldToLocal(
                    cube, preImpactVelocity == null ? Vector3d.ZERO : preImpactVelocity);
            cube.setDeltaMovement(GravityModCompat.localToWorld(
                    cube, new Vector3d(currentLocal.x, impactLocal.y, currentLocal.z)));
            support.state.getBlock().updateEntityAfterFallOn(cube.level, cube);

            // SlimeBlock's vanilla callback is tied to the entity collision/landing path that model collision replaces.
            if (support.state.getBlock() instanceof SlimeBlock && impactLocal.y < -EPSILON) {
                Vector3d bouncedLocal = GravityModCompat.worldToLocal(
                        cube, cube.getDeltaMovement());
                if (bouncedLocal.y <= EPSILON) {
                    bouncedLocal = new Vector3d(
                            bouncedLocal.x, -impactLocal.y, bouncedLocal.z);
                    cube.setDeltaMovement(GravityModCompat.localToWorld(cube, bouncedLocal));
                }
                cube.setOnGround(false);
                cube.verticalCollision = false;
            }
            cube.hasImpulse = true;
            return;
        }

        // No real support block means this was a player/Cube/entity support case.
        RESTING_BLOCK_SUPPORT.remove(cube);
        cube.setOnGround(true);
        cube.fallDistance = 0.0F;
    }

    /** Clears sleeping collision state after an external launcher such as an Aerial Faith Plate changes cube motion. */
    public static void wakeAfterExternalLaunch(Cube cube) {
        if (cube == null) return;
        ModelCubeCollisionProfiles.beginFaithPlateLaunch(cube);
        RESTING_BLOCK_SUPPORT.remove(cube);
        RECENT_DROPS.remove(cube);
        RESTING_SUPPORT_FAST_PATH.remove();
        LAST_SAFE_YAW.put(cube, ModelCubeCollisionProfile.getEntityYawRadians(cube));
        cube.setOnGround(false);
        cube.verticalCollision = false;
        cube.horizontalCollision = false;
        cube.hasImpulse = true;
    }

    /** Restores block-contact callbacks that vanilla normally derives from an entity's AABB. */
    public static void processModelBlockInteractions(Cube cube,
                                                      Vector3d tickStartPosition) {
        if (cube == null || cube.level == null || !cube.isAlive()
                || !ModelCubeCollisionProfiles.usesModelCollision(cube)) {
            return;
        }

        Vector3d tickMovement = tickStartPosition == null
                ? Vector3d.ZERO
                : cube.position().subtract(tickStartPosition);
        Vector3d motion = cube.getDeltaMovement();
        boolean movedThisTick = tickMovement.lengthSqr() > 1.0E-10D;
        boolean activeMotion = motion.x * motion.x + motion.z * motion.z > 1.0E-8D
                || (!cube.isOnGround() && motion.y * motion.y > 1.0E-8D);
        boolean idleInteractionProbe = ((cube.tickCount + cube.getId()) % 5) == 0;
        if (!movedThisTick && !activeMotion && !idleInteractionProbe) {
            return;
        }

        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null) return;
        boolean gravityRigidBody = GravityModCompat.isCubePhysicsControlling(cube);
        List<OrientedCollisionBox> physicalPieces = profile.buildDownGravityCube(cube);
        AxisAlignedBB physicalBounds = ModelCubeCollisionProfile.getBounds(physicalPieces);
        if (physicalBounds == null) return;
        AxisAlignedBB legacyBounds = cube.getBoundingBox();
        final double contactTolerance = 0.02D;
        boolean modelRepulsionBounceApplied = false;

        int minX = MathHelper.floor(physicalBounds.minX - contactTolerance);
        int minY = MathHelper.floor(physicalBounds.minY - contactTolerance);
        int minZ = MathHelper.floor(physicalBounds.minZ - contactTolerance);
        int maxX = MathHelper.floor(physicalBounds.maxX + contactTolerance);
        int maxY = MathHelper.floor(physicalBounds.maxY + contactTolerance);
        int maxZ = MathHelper.floor(physicalBounds.maxZ + contactTolerance);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = cube.level.getBlockState(pos);
                    if (state.isAir()) continue;
                    ResourceLocation id = state.getBlock().getRegistryName();
                    boolean vanilla = id != null && "minecraft".equals(id.getNamespace());
                    boolean portalButton = id != null
                            && "portalmod".equals(id.getNamespace())
                            && "super_button".equals(id.getPath());
                    boolean repulsionGel = state.getBlock() instanceof RepulsionGelBlock;
                    if (!vanilla && !portalButton && !repulsionGel) continue;

                    AxisAlignedBB cell = new AxisAlignedBB(
                            x, y, z, x + 1.0D, y + 1.0D, z + 1.0D);
                    if (!isPhysicalBodyTouching(physicalPieces, physicalBounds, cell, contactTolerance)) continue;

                    // PortalMod normally discovers blue-gel contact from the entity's legacy AABB,
                    // and its horizontalBounce() then applies another center-distance check based on
                    // that same legacy width.  If only the oriented model body reaches a painted wall
                    // face, use the exact gel face shape and PortalMod's bounce constants/state instead.
                    if (repulsionGel && !modelRepulsionBounceApplied && !gravityRigidBody) {
                        modelRepulsionBounceApplied = applyModelRepulsionWallBounce(
                                cube, state, pos, physicalPieces, physicalBounds, contactTolerance);
                        if (modelRepulsionBounceApplied) continue;
                    }

                    // Super Buttons always need the model-body wakeup because their actual trigger is a thin orientation-specific region.
                    if (portalButton || !legacyBounds.intersects(cell)) {
                        state.entityInside(cube.level, pos, cube);
                    }
                }
            }
        }

        if (tickStartPosition != null && !gravityRigidBody) {
            // Glacier's support/stepOn resolver is DOWN-gravity movement logic. Gravity Mod's
            // rigid-body system owns support contacts for its controlled cubes, so do not apply a
            // second floor decision from world X/Z here.
            Vector3d localMoved = tickMovement;
            if (localMoved.x * localMoved.x + localMoved.z * localMoved.z > 1.0E-8D) {
                ModelBlockContact support = findModelSupportBlock(
                        cube, 0.055D, physicalPieces, physicalBounds);
                if (support != null) {
                    support.state.getBlock().stepOn(cube.level, support.pos, cube);
                }
            }
        }
    }


    /**
     * PortalMod's wall-gel bounce is gated by the legacy entity width.  Model collision can put a
     * rotated cube corner into the painted face before that legacy body is close enough, so evaluate
     * the actual gel face against the OBB pieces and then apply PortalMod's normal wall-bounce math.
     */
    private static boolean applyModelRepulsionWallBounce(Cube cube,
                                                          BlockState state,
                                                          BlockPos pos,
                                                          List<OrientedCollisionBox> pieces,
                                                          AxisAlignedBB bounds,
                                                          double tolerance) {
        if (cube == null || state == null || pos == null || pieces == null || bounds == null
                || cube.isShiftKeyDown() || !(cube instanceof IGelAffected)) {
            return false;
        }

        IGelAffected gelAffected = (IGelAffected)cube;
        if (gelAffected.getHorizontalBounced()) return false;

        Vector3d previousMotion = gelAffected.getLastDeltaMovement();
        if (previousMotion == null) previousMotion = cube.getDeltaMovement();

        Direction bestDirection = null;
        double bestIncomingSpeed = 0.1D;
        Direction[] horizontal = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (Direction direction : horizontal) {
            if (!state.getValue(AbstractGelBlock.STATES.get(direction))) continue;
            net.portalmod.core.math.VoxelShapeGroup faceGroup = AbstractGelBlock.SHAPES.get(direction);
            if (faceGroup == null) continue;

            boolean touchesFace = false;
            for (AxisAlignedBB localFace : faceGroup.getShape().toAabbs()) {
                AxisAlignedBB worldFace = localFace.move(pos);
                if (isPhysicalBodyTouching(pieces, bounds, worldFace, tolerance)) {
                    touchesFace = true;
                    break;
                }
            }
            if (!touchesFace) continue;

            double incomingSpeed;
            switch (direction) {
                case NORTH: incomingSpeed = -previousMotion.z; break;
                case EAST:  incomingSpeed =  previousMotion.x; break;
                case SOUTH: incomingSpeed =  previousMotion.z; break;
                case WEST:  incomingSpeed = -previousMotion.x; break;
                default: incomingSpeed = 0.0D;
            }
            if (incomingSpeed > bestIncomingSpeed) {
                bestIncomingSpeed = incomingSpeed;
                bestDirection = direction;
            }
        }

        if (bestDirection == null) return false;

        Vector3d bounceDir = new Vector3d(
                bestDirection.getOpposite().getStepX(), 0.0D, bestDirection.getOpposite().getStepZ());
        Vector3d parallel = new Vector3d(Math.abs(bounceDir.z), 0.0D, Math.abs(bounceDir.x));
        double speedBonus = previousMotion.multiply(parallel).length() < 2.0D ? 1.4D : 1.0D;
        Vector3d bounced = bounceDir.scale(0.7D)
                .add(0.0D, Math.max(0.25D, cube.getDeltaMovement().y), 0.0D)
                .add(previousMotion.multiply(parallel).scale(speedBonus));

        cube.setDeltaMovement(bounced);
        RepulsionGelBlock.playBounceSound(cube);
        gelAffected.setHorizontalBounced(true);
        cube.hasImpulse = true;
        return true;
    }

    /** Returns the collision block directly supporting the model body in local gravity. */
    private static ModelBlockContact findModelSupportBlock(Cube cube, double tolerance) {
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null || cube.level == null) return null;
        List<OrientedCollisionBox> pieces = profile.buildDownGravityCube(cube);
        AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
        if (bounds == null) return null;
        return findModelSupportBlock(cube, tolerance, pieces, bounds);
    }

    private static ModelBlockContact findModelSupportBlock(
            Cube cube,
            double tolerance,
            List<OrientedCollisionBox> pieces,
            AxisAlignedBB bounds) {
        if (cube == null || cube.level == null || pieces == null || pieces.isEmpty() || bounds == null) {
            return null;
        }

        Vector3d up = DOWN_MODEL_UP;
        Vector3d right = new Vector3d(1.0D, 0.0D, 0.0D);
        Vector3d forward = new Vector3d(0.0D, 0.0D, 1.0D);

        int minX = MathHelper.floor(bounds.minX - tolerance - 0.08D);
        int minY = MathHelper.floor(bounds.minY - tolerance - 0.08D);
        int minZ = MathHelper.floor(bounds.minZ - tolerance - 0.08D);
        int maxX = MathHelper.floor(bounds.maxX + tolerance + 0.08D);
        int maxY = MathHelper.floor(bounds.maxY + tolerance + 0.08D);
        int maxZ = MathHelper.floor(bounds.maxZ + tolerance + 0.08D);

        ModelBlockContact best = null;
        double bestGap = Double.POSITIVE_INFINITY;
        double modelBottom = minimumProjection(bounds, up);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = cube.level.getBlockState(pos);
                    if (WaterCubePassThrough.shouldPassThrough(cube, state)) continue;
                    VoxelShape shape = state.getCollisionShape(
                            cube.level, pos, ISelectionContext.of(cube));
                    if (shape.isEmpty()) continue;
                    for (AxisAlignedBB local : shape.toAabbs()) {
                        AxisAlignedBB worldBox = local.move(pos);
                        if (!isPhysicalBodyTouching(pieces, bounds, worldBox, tolerance)) continue;
                        double gap = modelBottom - maximumProjection(worldBox, up);
                        if (gap < -tolerance || gap > tolerance * 2.0D) continue;
                        if (projectionOverlap(bounds, worldBox, right) <= 0.005D
                                || projectionOverlap(bounds, worldBox, forward) <= 0.005D) continue;
                        double score = Math.abs(gap);
                        if (score < bestGap) {
                            bestGap = score;
                            best = new ModelBlockContact(pos, state, worldBox);
                        }
                    }
                }
            }
        }
        return best;
    }

    /** A freshly thrown zero-gravity Cube may begin in exact support contact with the floor. */
    public static void prepareZeroGravityThrow(Cube cube, Vector3d throwMotion) {
        if (cube == null || cube.level == null || throwMotion == null
                || !ModelCubeCollisionProfiles.usesModelCollision(cube)) return;
        Vector3d localThrow = GravityModCompat.worldToLocal(cube, throwMotion);
        if (localThrow.y < -1.0E-4D) return;
        if (findModelSupportBlock(cube, 0.055D) == null) return;

        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        Vector3d lift = GravityModCompat.localToWorld(
                cube, new Vector3d(0.0D, 0.03D, 0.0D));
        Vector3d target = cube.position().add(lift);
        Vector3d blockingCorrection = findSmallestBlockCorrection(
                cube, profile, target, lift, true);
        if (blockingCorrection != null) return;
        applyPositionCorrection(cube, lift, true);
    }

    private static boolean hasStableRestingBlockSupport(
            Cube cube,
            ModelCubeCollisionProfile profile) {
        RestingBlockSupport cached = RESTING_BLOCK_SUPPORT.get(cube);
        if (cached != null && cached.matches(cube)) {
            BlockState current = cube.level.getBlockState(cached.pos);
            if (current.equals(cached.state)
                    && !WaterCubePassThrough.shouldPassThrough(cube, current)) {
                return true;
            }
            RESTING_BLOCK_SUPPORT.remove(cube);
        }

        List<OrientedCollisionBox> pieces = profile.buildDownGravityCube(cube);
        AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
        ModelBlockContact support = bounds == null
                ? null
                : findModelSupportBlock(cube, 0.055D, pieces, bounds);
        if (support == null) {
            RESTING_BLOCK_SUPPORT.remove(cube);
            return false;
        }
        rememberRestingBlockSupport(cube, support);
        return true;
    }

    private static void rememberRestingBlockSupport(Cube cube,
                                                     ModelBlockContact support) {
        if (cube == null || cube.level == null || support == null) {
            return;
        }
        RESTING_BLOCK_SUPPORT.put(cube, new RestingBlockSupport(
                cube.level,
                support.pos,
                support.state,
                cube.position(),
                ModelCubeCollisionProfile.getEntityYawRadians(cube),
                cube.getBbWidth(),
                cube.getBbHeight()
        ));
    }

    private static final class RestingBlockSupport {
        private final World level;
        private final BlockPos pos;
        private final BlockState state;
        private final Vector3d cubePosition;
        private final double yawRadians;
        private final float width;
        private final float height;

        private RestingBlockSupport(World level,
                                    BlockPos pos,
                                    BlockState state,
                                    Vector3d cubePosition,
                                    double yawRadians,
                                    float width,
                                    float height) {
            this.level = level;
            this.pos = pos.immutable();
            this.state = state;
            this.cubePosition = cubePosition;
            this.yawRadians = yawRadians;
            this.width = width;
            this.height = height;
        }

        private boolean matches(Cube cube) {
            if (cube == null || cube.level != this.level || !cube.isAlive()) {
                return false;
            }
            Vector3d current = cube.position();
            if (current.distanceToSqr(this.cubePosition) > 1.0E-12D) {
                return false;
            }
            if (Math.abs(cube.getBbWidth() - this.width) > 1.0E-6F
                    || Math.abs(cube.getBbHeight() - this.height) > 1.0E-6F) {
                return false;
            }
            double currentYaw = ModelCubeCollisionProfile.getEntityYawRadians(cube);
            return Math.abs(wrapRadians(currentYaw - this.yawRadians))
                    <= ROTATION_EPSILON_RADIANS;
        }
    }

    private static final class ModelBlockContact {
        private final BlockPos pos;
        private final BlockState state;
        @SuppressWarnings("unused")
        private final AxisAlignedBB box;

        private ModelBlockContact(BlockPos pos, BlockState state, AxisAlignedBB box) {
            this.pos = pos;
            this.state = state;
            this.box = box;
        }
    }

    /** Recovery only. */
    public static void afterCubeTick(Cube cube,
                                     Vector3d startPosition) {
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null
                || cube.level == null
                || cube.isPassenger()
                || CubeLockdown.hasNoEntityCollision(cube)
                || GravityModCompat.isCubePhysicsControlling(cube)) {
            // Never clamp yaw or run Glacier penetration recovery over Gravity Mod's active
            // rigid-body solve. The shared profile still follows that rigid orientation elsewhere.
            return;
        }

        boolean portalDiscontinuity = cube instanceof ITeleportable2
                && ((ITeleportable2)cube).hasJustUsedPortal();
        if (portalDiscontinuity) {
            LAST_SAFE_YAW.put(
                    cube,
                    ModelCubeCollisionProfile.getEntityYawRadians(cube)
            );
            return;
        }

        // Also validate direct/network yaw changes that did not pass through Entity#move on this logical side.
        clipCubeRotation(cube, profile);

        Vector3d movement = cube.position().subtract(startPosition);

        // The exact movement sweep already resolves active movers.  These are recovery
        // passes for direct positioning/external overlap, so an idle Cube does not need
        // three world/entity scans at 20 Hz.  Moving Cubes still recover every tick; truly
        // idle Cubes keep a staggered 5 Hz safety probe for piston/platform/resize edge cases.
        boolean movedThisTick = movement.lengthSqr() > 1.0E-10D;
        Vector3d motion = cube.getDeltaMovement();
        // A grounded Cube may retain a tiny gravity-axis velocity even though collision
        // has already stopped it. That is not active movement and must not wake all three
        // deep-recovery queries every tick.
        boolean hasMotion = motion.x * motion.x + motion.z * motion.z > 1.0E-8D
                || (!cube.isOnGround() && motion.y * motion.y > 1.0E-8D);
        boolean idleSafetyProbe = ((cube.tickCount + cube.getId()) & 3) == 0;
        if (movedThisTick || hasMotion || idleSafetyProbe) {
            resolveCurrentBlockPenetration(cube, profile, movement);
            resolveStandableEntityPenetration(cube, profile);
            resolveCubePairs(cube, profile);
        }
    }

    /** Final held-pose recovery for PortalMod's direct passenger positioning. */
    public static void resolveHeldCubeAfterRideTick(Cube cube) {
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null
                || cube.level == null
                || !cube.isPassenger()
                || CubeLockdown.hasNoEntityCollision(cube)
                || GravityModCompat.isCubePhysicsControlling(cube)) {
            return;
        }

        if (cube instanceof ITeleportable2
                && ((ITeleportable2)cube).hasJustUsedPortal()) {
            LAST_SAFE_YAW.put(cube, ModelCubeCollisionProfile.getEntityYawRadians(cube));
            return;
        }

        clipCubeRotation(cube, profile);
        resolveCurrentBlockPenetration(
                cube,
                profile,
                Vector3d.ZERO,
                HELD_CUBE_RECOVERY_SLOP,
                HELD_CUBE_RESOLVE_ITERATIONS
        );
    }

    /** Rare deep-overlap recovery for players. */
    public static void resolvePlayer(PlayerEntity player) {
        if (player == null
                || player.level == null
                || player.isSpectator()
                || player.isPassenger()
                || PortalModNativeMomentumGuard.isProtected(player)) {
            return;
        }

        AxisAlignedBB query = player.getBoundingBox().inflate(0.85D);
        List<Entity> nearby = player.level.getEntities(
                player,
                query,
                entity -> entity instanceof Cube
                        && !player.isPassengerOfSameVehicle(entity)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)entity)
                        && ModelCubeCollisionProfiles.usesModelCollision(entity)
                        && !CubeLockdown.hasNoEntityCollision(entity)
        );

        for (Entity entity : nearby) {
            Cube cube = (Cube)entity;
            if (!cube.isAlive() || isSuppressedOrbitPlatform(player, cube)) {
                continue;
            }

            AxisAlignedBB playerBox = player.getBoundingBox();
            ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
            List<OrientedCollisionBox> pieces = profile == null
                    ? Collections.emptyList()
                    : profile.buildDownGravityCube(cube);
            Vector3d correction = pieces.isEmpty()
                    ? null
                    : findPlayerCompoundRecoveryCorrection(
                            playerBox,
                            pieces,
                            getLocalUp(player)
                    );
            if (correction == null || correction.length() <= PLAYER_RECOVERY_SLOP) {
                continue;
            }

            Vector3d safeCorrection = clipPlayerCorrectionAgainstBlocks(player, correction);
            if (safeCorrection.length() <= PLAYER_RECOVERY_SLOP
                    || !clearsPlayerFromPieces(playerBox.move(safeCorrection), pieces)) {
                safeCorrection = findPlayerBoundsEscape(
                        player, playerBox, ModelCubeCollisionProfile.getBounds(pieces), pieces);
            }
            if (safeCorrection == null
                    || safeCorrection.length() <= PLAYER_RECOVERY_SLOP) {
                continue;
            }

            applyPositionCorrection(player, safeCorrection, true);
            cancelVelocityInto(player, safeCorrection);
        }
    }

    public static boolean shouldSuppressVanillaPush(Entity first, Entity second) {
        boolean firstModelCube = first instanceof Cube
                && ModelCubeCollisionProfiles.usesModelCollision(first);
        boolean secondModelCube = second instanceof Cube
                && ModelCubeCollisionProfiles.usesModelCollision(second);

        if (firstModelCube && secondModelCube) {
            return true;
        }

        return (firstModelCube && second instanceof PlayerEntity)
                || (secondModelCube && first instanceof PlayerEntity);
    }


    /** Conservative world-space bounds for the Cube's actual physical body. */
    /** Returns the exact model-collision Cube currently supporting the player's gravity-relative feet. */
    public static Cube findSupportingModelCube(PlayerEntity player,
                                                double tolerance) {
        if (player == null || player.level == null || !player.isAlive()
                || PortalModNativeMomentumGuard.isProtected(player)) return null;
        AxisAlignedBB playerBox = player.getBoundingBox();
        double allowed = Math.max(0.025D, tolerance);
        Cube best = null;
        double bestDistance = Double.POSITIVE_INFINITY;

        for (Entity entity : player.level.getEntities(
                player,
                playerBox.inflate(1.0D),
                candidate -> candidate instanceof Cube
                        && candidate.isAlive()
                        && ModelCubeCollisionProfiles.usesModelCollision(candidate)
                        && !CubeLockdown.hasNoEntityCollision(candidate)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)candidate))) {
            Cube cube = (Cube)entity;
            ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
            if (profile == null) continue;

            // Do not use the rotated model's broad world AABB as a floor. AABB support
            // is the source of the 'sputter' on side faces: the player alternates between
            // standing on empty broad-box space and being pushed out by the real OBB.
            AxisAlignedBB footProbe = buildGravityFootProbe(player, playerBox, allowed);
            if (footProbe == null) continue;

            boolean touching = false;
            double closest = Double.POSITIVE_INFINITY;
            Vector3d localUp = getLocalUp(player);
            double feet = minimumProjection(playerBox, localUp);
            for (OrientedCollisionBox piece : profile.buildDownGravityCube(cube)) {
                if (!piece.touches(footProbe, 0.004D)) continue;
                touching = true;
                AxisAlignedBB pieceBounds = piece.getBounds();
                double gap = Math.abs(feet - maximumProjection(pieceBounds, localUp));
                closest = Math.min(closest, gap);
            }
            if (!touching) continue;
            if (closest < bestDistance) {
                bestDistance = closest;
                best = cube;
            }
        }
        return best;
    }

    /** Vanilla sneak-edge protection asks whether there is still collision just below the player's feet after a proposed horizontal move. */
    public static boolean hasModelSupportBelow(PlayerEntity player,
                                               Cube cube,
                                               AxisAlignedBB playerBox,
                                               double probeDepth) {
        if (player == null || cube == null || playerBox == null
                || player.level == null || cube.level != player.level
                || !cube.isAlive() || CubeLockdown.hasNoEntityCollision(cube)
                || shouldSuppressPlayerCubeCollision(player, cube)) {
            return false;
        }

        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null) {
            return false;
        }

        AxisAlignedBB footProbe = buildGravityFootProbe(
                player, playerBox, Math.max(0.025D, probeDepth));
        if (footProbe == null) {
            return false;
        }

        for (OrientedCollisionBox piece : profile.buildDownGravityCube(cube)) {
            if (piece.touches(footProbe, 0.0025D)) {
                return true;
            }
        }
        return false;
    }

    /** Recreates PlayerEntity#maybeBackOffFromEdge for an entity-backed model platform. */
    public static Vector3d clampSneakMovementToModelSupport(PlayerEntity player,
                                                             Cube cube,
                                                             Vector3d requestedMovement) {
        if (player == null || cube == null || requestedMovement == null) {
            return requestedMovement == null ? Vector3d.ZERO : requestedMovement;
        }

        Vector3d local = GravityModCompat.worldToLocal(player, requestedMovement);
        if (local.y > 0.16D) {
            return requestedMovement;
        }

        double x = local.x;
        double z = local.z;
        final double step = 0.025D;
        AxisAlignedBB baseBox = player.getBoundingBox();

        while (Math.abs(x) > EPSILON
                && !hasModelSupportBelow(player, cube,
                baseBox.move(GravityModCompat.localToWorld(
                        player, new Vector3d(x, 0.0D, 0.0D))), 0.11D)) {
            x = approachZero(x, step);
        }

        while (Math.abs(z) > EPSILON
                && !hasModelSupportBelow(player, cube,
                baseBox.move(GravityModCompat.localToWorld(
                        player, new Vector3d(0.0D, 0.0D, z))), 0.11D)) {
            z = approachZero(z, step);
        }

        while (Math.abs(x) > EPSILON && Math.abs(z) > EPSILON
                && !hasModelSupportBelow(player, cube,
                baseBox.move(GravityModCompat.localToWorld(
                        player, new Vector3d(x, 0.0D, z))), 0.11D)) {
            x = approachZero(x, step);
            z = approachZero(z, step);
        }

        Vector3d clampedLocal = new Vector3d(x, local.y, z);
        return GravityModCompat.localToWorld(player, clampedLocal);
    }

    private static double approachZero(double value, double step) {
        if (value > 0.0D) return Math.max(0.0D, value - step);
        if (value < 0.0D) return Math.min(0.0D, value + step);
        return 0.0D;
    }

    private static AxisAlignedBB buildGravityFootProbe(PlayerEntity player,
                                                        AxisAlignedBB box,
                                                        double depth) {
        Vector3d up = getLocalUp(player);
        double cap = 0.0125D;
        double inset = 0.001D;

        if (Math.abs(up.x) > 0.5D) {
            double minY = box.minY + inset;
            double maxY = box.maxY - inset;
            double minZ = box.minZ + inset;
            double maxZ = box.maxZ - inset;
            if (up.x > 0.0D) {
                return new AxisAlignedBB(box.minX - depth, minY, minZ,
                        box.minX + cap, maxY, maxZ);
            }
            return new AxisAlignedBB(box.maxX - cap, minY, minZ,
                    box.maxX + depth, maxY, maxZ);
        }

        if (Math.abs(up.z) > 0.5D) {
            double minX = box.minX + inset;
            double maxX = box.maxX - inset;
            double minY = box.minY + inset;
            double maxY = box.maxY - inset;
            if (up.z > 0.0D) {
                return new AxisAlignedBB(minX, minY, box.minZ - depth,
                        maxX, maxY, box.minZ + cap);
            }
            return new AxisAlignedBB(minX, minY, box.maxZ - cap,
                    maxX, maxY, box.maxZ + depth);
        }

        double minX = box.minX + inset;
        double maxX = box.maxX - inset;
        double minZ = box.minZ + inset;
        double maxZ = box.maxZ - inset;
        if (up.y >= 0.0D) {
            return new AxisAlignedBB(minX, box.minY - depth, minZ,
                    maxX, box.minY + cap, maxZ);
        }
        return new AxisAlignedBB(minX, box.maxY - cap, minZ,
                maxX, box.maxY + depth, maxZ);
    }

    /** Sneak-edge support lookup. */
    public static Cube findSneakEdgeSupportingModelCube(PlayerEntity player,
                                                         double verticalTolerance,
                                                         double edgeTolerance) {
        if (player == null || player.level == null || !player.isAlive()) return null;
        Vector3d up = getLocalUp(player);
        Vector3d right = GravityModCompat.localToWorld(
                player, new Vector3d(1.0D, 0.0D, 0.0D)).normalize();
        Vector3d forward = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 0.0D, 1.0D)).normalize();
        AxisAlignedBB playerBox = player.getBoundingBox();
        double playerFeet = minimumProjection(playerBox, up);
        double allowedVertical = Math.max(0.02D, verticalTolerance);
        double allowedEdge = Math.max(0.01D, edgeTolerance);
        Cube best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Entity entity : player.level.getEntities(
                player,
                playerBox.inflate(1.25D),
                candidate -> candidate instanceof Cube
                        && candidate.isAlive()
                        && ModelCubeCollisionProfiles.usesModelCollision(candidate)
                        && !CubeLockdown.hasNoEntityCollision(candidate)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)candidate))) {
            Cube cube = (Cube)entity;
            AxisAlignedBB bounds = getPhysicalBounds(cube);
            if (bounds == null) continue;
            double gap = playerFeet - maximumProjection(bounds, up);
            if (gap < -allowedVertical || gap > allowedVertical * 2.0D) continue;
            double rightOverlap = projectionOverlap(bounds, playerBox, right);
            double forwardOverlap = projectionOverlap(bounds, playerBox, forward);
            if (rightOverlap < -allowedEdge || forwardOverlap < -allowedEdge) continue;
            double score = Math.abs(gap)
                    + Math.max(0.0D, -rightOverlap)
                    + Math.max(0.0D, -forwardOverlap);
            if (score < bestScore) {
                bestScore = score;
                best = cube;
            }
        }
        return best;
    }

    private static double minimumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) - projectionRadius(box, axis);
    }

    private static double maximumProjection(AxisAlignedBB box, Vector3d axis) {
        return box.getCenter().dot(axis) + projectionRadius(box, axis);
    }

    private static double projectionOverlap(AxisAlignedBB first,
                                            AxisAlignedBB second,
                                            Vector3d axis) {
        double centerDistance = Math.abs(first.getCenter().subtract(second.getCenter()).dot(axis));
        return projectionRadius(first, axis) + projectionRadius(second, axis) - centerDistance;
    }

    private static double projectionRadius(AxisAlignedBB box, Vector3d axis) {
        return Math.abs(axis.x) * box.getXsize() * 0.5D
                + Math.abs(axis.y) * box.getYsize() * 0.5D
                + Math.abs(axis.z) * box.getZsize() * 0.5D;
    }

    public static AxisAlignedBB getPhysicalBounds(Cube cube) {
        if (cube == null) {
            return null;
        }
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        AxisAlignedBB modelBounds = profile == null ? null : profile.getBoundsDownGravityCube(cube);
        return modelBounds == null ? cube.getBoundingBox() : modelBounds;
    }

    /** Nearest portal-gun ray hit against the exact model-collision pieces. */
    public static ModelRayHit rayTraceModelCubes(World level, Entity source, Vector3d from, Vector3d to) {
        if (level == null || from == null || to == null) return null;
        AxisAlignedBB query = new AxisAlignedBB(
                Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z),
                Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z))
                .inflate(1.5D);
        ModelRayHit best = null;
        for (Entity entity : level.getEntities(source, query,
                e -> e instanceof Cube && e.isAlive() && !(e instanceof WireMeshCube))) {
            // Wire Mesh Cubes are grate-like: portal-gun shots pass through them just
            // like PortalMod's wire_mesh blocks. DirtyWireMeshCube inherits this too.
            Cube cube = (Cube)entity;
            ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
            if (profile == null || !ModelCubeCollisionProfiles.usesModelCollision(cube)) continue;
            for (OrientedCollisionBox piece : profile.buildDownGravityCube(cube)) {
                ModelRayHit hit = rayTracePiece(cube, piece, from, to);
                if (hit != null && (best == null || hit.distanceSqr < best.distanceSqr)) {
                    best = hit;
                }
            }
        }
        return best;
    }

    public static boolean isModelCubeImpactAt(World level, Vector3d point) {
        if (level == null || point == null) return false;
        AxisAlignedBB probe = new AxisAlignedBB(
                point.x - 0.035D, point.y - 0.035D, point.z - 0.035D,
                point.x + 0.035D, point.y + 0.035D, point.z + 0.035D);
        for (Entity entity : level.getEntities((Entity) null, probe.inflate(1.5D),
                e -> e instanceof Cube && e.isAlive())) {
            Cube cube = (Cube)entity;
            if (ModelCubeCollisionProfiles.usesModelCollision(cube)
                    && isPhysicalBodyTouching(cube, probe, 0.045D)) return true;
        }
        return false;
    }

    private static ModelRayHit rayTracePiece(Cube cube, OrientedCollisionBox piece,
                                              Vector3d from, Vector3d to) {
        Vector3d delta = to.subtract(from);
        Vector3d relative = from.subtract(piece.getCenter());
        Vector3d[] axes = {piece.getAxisX(), piece.getAxisY(), piece.getAxisZ()};
        double[] half = {piece.getHalfX(), piece.getHalfY(), piece.getHalfZ()};
        double tMin = 0.0D;
        double tMax = 1.0D;
        Vector3d enterNormal = null;

        for (int i = 0; i < 3; i++) {
            double origin = relative.dot(axes[i]);
            double direction = delta.dot(axes[i]);
            if (Math.abs(direction) <= 1.0E-10D) {
                if (origin < -half[i] || origin > half[i]) return null;
                continue;
            }

            double near = (-half[i] - origin) / direction;
            double far = (half[i] - origin) / direction;
            Vector3d nearNormal = axes[i].scale(-1.0D);
            if (near > far) {
                double swap = near; near = far; far = swap;
                nearNormal = axes[i];
            }
            if (near > tMin) {
                tMin = near;
                enterNormal = nearNormal;
            }
            tMax = Math.min(tMax, far);
            if (tMin > tMax) return null;
        }

        if (tMin < 0.0D || tMin > 1.0D) return null;
        Vector3d hit = from.add(delta.scale(tMin));
        if (enterNormal == null) {
            enterNormal = delta.lengthSqr() <= 1.0E-12D
                    ? new Vector3d(0.0D, 1.0D, 0.0D)
                    : delta.normalize().scale(-1.0D);
        }
        return new ModelRayHit(cube, hit, enterNormal, from.distanceToSqr(hit));
    }

    public static final class ModelRayHit {
        public final Cube cube;
        public final Vector3d location;
        public final Vector3d normal;
        public final double distanceSqr;

        private ModelRayHit(Cube cube, Vector3d location, Vector3d normal, double distanceSqr) {
            this.cube = cube;
            this.location = location;
            this.normal = normal;
            this.distanceSqr = distanceSqr;
        }
    }

    /** Gameplay contact test against the true model bodies. */
    /** True when the Cube's actual model body touches a world AABB. */
    public static boolean isPhysicalBodyTouching(Cube cube,
                                                  AxisAlignedBB worldBox,
                                                  double tolerance) {
        if (cube == null || worldBox == null || !cube.isAlive()) {
            return false;
        }
        double allowedGap = Math.max(0.0D, tolerance);
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        List<OrientedCollisionBox> pieces = profile == null
                ? Collections.emptyList()
                : profile.buildDownGravityCube(cube);
        if (pieces.isEmpty()) {
            return cube.getBoundingBox().inflate(allowedGap).intersects(worldBox);
        }
        AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
        return isPhysicalBodyTouching(pieces, bounds, worldBox, allowedGap);
    }

    /** Fast contact path for callers that already built the current model body. */
    private static boolean isPhysicalBodyTouching(
            List<OrientedCollisionBox> pieces,
            AxisAlignedBB bounds,
            AxisAlignedBB worldBox,
            double tolerance) {
        if (pieces == null || pieces.isEmpty() || bounds == null || worldBox == null) {
            return false;
        }
        double allowedGap = Math.max(0.0D, tolerance);
        if (!bounds.inflate(allowedGap).intersects(worldBox)) {
            return false;
        }
        for (OrientedCollisionBox piece : pieces) {
            if (piece.touches(worldBox, allowedGap)) {
                return true;
            }
        }
        return false;
    }

    public static boolean arePhysicalBodiesTouching(Cube first,
                                                     Cube second,
                                                     double tolerance) {
        if (first == null
                || second == null
                || first == second
                || first.level == null
                || first.level != second.level
                || !first.isAlive()
                || !second.isAlive()) {
            return false;
        }

        double allowedGap = Math.max(0.0D, tolerance);
        ModelCubeCollisionProfile firstProfile = ModelCubeCollisionProfiles.getProfile(first);
        ModelCubeCollisionProfile secondProfile = ModelCubeCollisionProfiles.getProfile(second);
        List<OrientedCollisionBox> firstPieces = firstProfile == null
                ? Collections.emptyList()
                : firstProfile.buildDownGravityCube(first);
        List<OrientedCollisionBox> secondPieces = secondProfile == null
                ? Collections.emptyList()
                : secondProfile.buildDownGravityCube(second);

        AxisAlignedBB firstBounds = firstPieces.isEmpty()
                ? first.getBoundingBox()
                : ModelCubeCollisionProfile.getBounds(firstPieces);
        AxisAlignedBB secondBounds = secondPieces.isEmpty()
                ? second.getBoundingBox()
                : ModelCubeCollisionProfile.getBounds(secondPieces);
        if (firstBounds == null
                || secondBounds == null
                || !firstBounds.inflate(allowedGap).intersects(secondBounds)) {
            return false;
        }

        if (firstPieces.isEmpty() && secondPieces.isEmpty()) {
            return firstBounds.inflate(allowedGap).intersects(secondBounds);
        }
        if (firstPieces.isEmpty()) {
            for (OrientedCollisionBox secondPiece : secondPieces) {
                if (secondPiece.touches(firstBounds, allowedGap)) {
                    return true;
                }
            }
            return false;
        }
        if (secondPieces.isEmpty()) {
            for (OrientedCollisionBox firstPiece : firstPieces) {
                if (firstPiece.touches(secondBounds, allowedGap)) {
                    return true;
                }
            }
            return false;
        }

        for (OrientedCollisionBox firstPiece : firstPieces) {
            for (OrientedCollisionBox secondPiece : secondPieces) {
                if (firstPiece.touches(secondPiece, allowedGap)) {
                    return true;
                }
            }
        }
        return false;
    }


    private static Vector3d findInitialPlayerCorrection(PlayerEntity player,
                                                         AxisAlignedBB playerBox) {
        AxisAlignedBB query = playerBox.inflate(1.0D);
        Entity suppressed = getSuppressedOrbitPlatform(player);
        List<Entity> candidates = player.level.getEntities(
                player,
                query,
                entity -> entity instanceof Cube
                        && entity != suppressed
                        && !player.isPassengerOfSameVehicle(entity)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)entity)
                        && entity.isAlive()
                        && ModelCubeCollisionProfiles.usesModelCollision(entity)
                        && !CubeLockdown.hasNoEntityCollision(entity)
        );
        return candidates.isEmpty()
                ? null
                : findPlayerCorrectionForCubes(
                        playerBox,
                        candidates,
                        Vector3d.ZERO,
                        false,
                        getLocalUp(player)
                );
    }

    private static SweepHit findFirstPlayerHit(PlayerEntity player,
                                                AxisAlignedBB startBox,
                                                Vector3d movement) {
        AxisAlignedBB query = startBox.expandTowards(movement).inflate(1.0D);
        Entity suppressed = getSuppressedOrbitPlatform(player);
        List<Entity> candidates = player.level.getEntities(
                player,
                query,
                entity -> entity instanceof Cube
                        && entity != suppressed
                        && !player.isPassengerOfSameVehicle(entity)
                        && !shouldSuppressPlayerCubeCollision(player, (Cube)entity)
                        && entity.isAlive()
                        && ModelCubeCollisionProfiles.usesModelCollision(entity)
                        && !CubeLockdown.hasNoEntityCollision(entity)
        );
        if (candidates.isEmpty()) {
            return null;
        }

        Vector3d supportAxis = getLocalUp(player);
        int steps = sweepSteps(movement);
        double previousT = 0.0D;
        for (int step = 1; step <= steps; step++) {
            double currentT = (double)step / (double)steps;
            AxisAlignedBB sampleBox = startBox.move(movement.scale(currentT));
            Vector3d correction = findPlayerCorrectionForCubes(
                    sampleBox,
                    candidates,
                    movement,
                    true,
                    supportAxis
            );
            if (correction == null) {
                previousT = currentT;
                continue;
            }

            double low = previousT;
            double high = currentT;
            for (int i = 0; i < SWEEP_BINARY_STEPS; i++) {
                double middle = (low + high) * 0.5D;
                AxisAlignedBB probeBox = startBox.move(movement.scale(middle));
                if (findPlayerCorrectionForCubes(
                        probeBox,
                        candidates,
                        movement,
                        true,
                        supportAxis
                ) != null) {
                    high = middle;
                } else {
                    low = middle;
                }
            }

            AxisAlignedBB collisionBox = startBox.move(movement.scale(high));
            Vector3d collisionCorrection = findPlayerCorrectionForCubes(
                    collisionBox,
                    candidates,
                    movement,
                    true,
                    supportAxis
            );
            if (collisionCorrection == null || collisionCorrection.lengthSqr() <= EPSILON * EPSILON) {
                collisionCorrection = correction;
            }
            return new SweepHit(low, collisionCorrection.normalize());
        }
        return null;
    }

    private static Vector3d findPlayerCorrectionForCubes(AxisAlignedBB playerBox,
                                                          List<Entity> candidates,
                                                          Vector3d movement,
                                                          boolean requireMovingInto,
                                                          Vector3d supportAxis) {
        Vector3d best = null;
        double bestLength = Double.POSITIVE_INFINITY;

        for (Entity entity : candidates) {
            Cube cube = (Cube)entity;

            ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
            if (profile == null) {
                continue;
            }

            Vector3d correction = findPlayerCorrection(
                    playerBox,
                    profile.buildDownGravityCube(cube),
                    movement,
                    requireMovingInto,
                    supportAxis
            );
            if (correction == null) {
                continue;
            }
            double length = correction.length();
            if (length < bestLength) {
                best = correction;
                bestLength = length;
            }
        }
        return best;
    }

    private static Vector3d findPlayerCorrection(AxisAlignedBB playerBox,
                                                  List<OrientedCollisionBox> pieces,
                                                  Vector3d movement,
                                                  boolean requireMovingInto,
                                                  Vector3d supportAxis) {
        Vector3d best = null;
        double bestLength = Double.POSITIVE_INFINITY;
        for (OrientedCollisionBox piece : pieces) {
            // getCorrectionFrom returns the translation that would move the cube piece out of the player.
            Vector3d movePiece = piece.getSupportAwareCorrectionFrom(
                    playerBox,
                    supportAxis
            );
            if (movePiece == null) {
                continue;
            }
            Vector3d movePlayer = movePiece.scale(-1.0D);
            if (requireMovingInto
                    && movement.lengthSqr() > EPSILON * EPSILON
                    && movePlayer.dot(movement) >= -EPSILON) {
                continue;
            }
            double length = movePlayer.length();
            if (length < bestLength) {
                best = movePlayer;
                bestLength = length;
            }
        }
        return best;
    }

    private static SweepHit findFirstCubeHit(Cube cube,
                                              ModelCubeCollisionProfile profile,
                                              Vector3d startPosition,
                                              Vector3d movement) {
        double yaw = ModelCubeCollisionProfile.getEntityYawRadians(cube);
        AxisAlignedBB startBounds = profile.getBoundsDownGravityCube(cube, startPosition, yaw);
        AxisAlignedBB endBounds = profile.getBoundsDownGravityCube(cube, startPosition.add(movement), yaw);
        if (startBounds == null || endBounds == null) {
            return null;
        }

        AxisAlignedBB query = startBounds.minmax(endBounds).inflate(0.30D);
        List<Entity> collisionCandidates = cube.level.getEntities(
                cube,
                query,
                entity -> isSpecialCubeCollisionCandidate(cube, entity)
        );
        List<AxisAlignedBB> standableEntityBoxes =
                getStandableEntityCollisionBoxes(cube, query);

        int steps = sweepSteps(movement);
        double previousT = 0.0D;
        for (int step = 1; step <= steps; step++) {
            double currentT = (double)step / (double)steps;
            Vector3d samplePosition = startPosition.add(movement.scale(currentT));
            Vector3d correction = findCubeCorrectionAt(
                    cube,
                    profile,
                    samplePosition,
                    movement,
                    collisionCandidates,
                    standableEntityBoxes,
                    true
            );
            if (correction == null) {
                previousT = currentT;
                continue;
            }

            double low = previousT;
            double high = currentT;
            for (int i = 0; i < SWEEP_BINARY_STEPS; i++) {
                double middle = (low + high) * 0.5D;
                Vector3d probePosition = startPosition.add(movement.scale(middle));
                if (findCubeCorrectionAt(
                        cube,
                        profile,
                        probePosition,
                        movement,
                        collisionCandidates,
                        standableEntityBoxes,
                        true
                ) != null) {
                    high = middle;
                } else {
                    low = middle;
                }
            }

            Vector3d collisionPosition = startPosition.add(movement.scale(high));
            Vector3d collisionCorrection = findCubeCorrectionAt(
                    cube,
                    profile,
                    collisionPosition,
                    movement,
                    collisionCandidates,
                    standableEntityBoxes,
                    true
            );
            if (collisionCorrection == null || collisionCorrection.lengthSqr() <= EPSILON * EPSILON) {
                collisionCorrection = correction;
            }
            return new SweepHit(low, collisionCorrection.normalize());
        }
        return null;
    }

    private static Vector3d findCubeCorrectionAt(Cube cube,
                                                  ModelCubeCollisionProfile profile,
                                                  Vector3d entityPosition,
                                                  Vector3d movement,
                                                  List<Entity> collisionCandidates,
                                                  List<AxisAlignedBB> standableEntityBoxes,
                                                  boolean requireMovingInto) {
        Vector3d best = findSmallestBlockCorrection(
                cube,
                profile,
                entityPosition,
                movement,
                requireMovingInto
        );
        double bestLength = best == null ? Double.POSITIVE_INFINITY : best.length();

        List<OrientedCollisionBox> movingPieces = profile.build(
                cube,
                entityPosition,
                ModelCubeCollisionProfile.getEntityYawRadians(cube)
        );
        AxisAlignedBB movingBounds = ModelCubeCollisionProfile.getBounds(movingPieces);
        if (movingBounds == null) {
            return best;
        }

        for (AxisAlignedBB entityBox : standableEntityBoxes) {
            if (!movingBounds.intersects(entityBox)) {
                continue;
            }
            for (OrientedCollisionBox movingPiece : movingPieces) {
                Vector3d correction = movingPiece.getSupportAwareCorrectionFrom(
                        entityBox, DOWN_MODEL_UP);
                if (correction == null) {
                    continue;
                }
                if (requireMovingInto
                        && movement.lengthSqr() > EPSILON * EPSILON
                        && correction.dot(movement) >= -EPSILON) {
                    continue;
                }
                double length = correction.length();
                if (length < bestLength) {
                    best = correction;
                    bestLength = length;
                }
            }
        }

        for (Entity entity : collisionCandidates) {
            if (entity instanceof PlayerEntity) {
                PlayerEntity player = (PlayerEntity)entity;
                AxisAlignedBB playerBox = getCubePlayerCollisionBox(cube, player, movingBounds);
                if (!movingBounds.intersects(playerBox)) {
                    continue;
                }
                for (OrientedCollisionBox movingPiece : movingPieces) {
                    Vector3d correction = movingPiece.getSupportAwareCorrectionFrom(
                            playerBox,
                            DOWN_MODEL_UP
                    );
                    if (correction == null) {
                        continue;
                    }
                    if (requireMovingInto
                            && movement.lengthSqr() > EPSILON * EPSILON
                            && correction.dot(movement) >= -EPSILON) {
                        continue;
                    }
                    double length = correction.length();
                    if (length < bestLength) {
                        best = correction;
                        bestLength = length;
                    }
                }
                continue;
            }

            Cube other = (Cube)entity;
            if (other == cube || !other.isAlive()) {
                continue;
            }

            ModelCubeCollisionProfile otherProfile = ModelCubeCollisionProfiles.getProfile(other);
            if (otherProfile == null) {
                continue;
            }
            List<OrientedCollisionBox> otherPieces = otherProfile.buildDownGravityCube(other);
            AxisAlignedBB otherBounds = ModelCubeCollisionProfile.getBounds(otherPieces);
            if (otherBounds == null || !movingBounds.intersects(otherBounds)) {
                continue;
            }

            for (OrientedCollisionBox movingPiece : movingPieces) {
                for (OrientedCollisionBox otherPiece : otherPieces) {
                    Vector3d correction = movingPiece.getSupportAwareCorrectionFrom(otherPiece);
                    if (correction == null) {
                        continue;
                    }
                    if (requireMovingInto
                            && movement.lengthSqr() > EPSILON * EPSILON
                            && correction.dot(movement) >= -EPSILON) {
                        continue;
                    }
                    double length = correction.length();
                    if (length < bestLength) {
                        best = correction;
                        bestLength = length;
                    }
                }
            }
        }
        return best;
    }

    private static boolean isWaterWireMeshPair(Entity first, Entity second) {
        return (first instanceof WaterCube && second instanceof WireMeshCube)
                || (first instanceof WireMeshCube && second instanceof WaterCube);
    }

    private static boolean isSpecialCubeCollisionCandidate(Cube cube, Entity entity) {
        if (cube == null || entity == null || entity == cube || !entity.isAlive()
                || isWaterWireMeshPair(cube, entity)) {
            return false;
        }
        if (entity == cube.getVehicle() || cube.isPassengerOfSameVehicle(entity)) {
            return false;
        }
        if (entity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity)entity;
            return !player.isSpectator()
                    && !shouldSuppressPlayerCubeCollision(player, cube);
        }
        return entity instanceof Cube
                && ModelCubeCollisionProfiles.usesModelCollision(entity)
                && !CubeLockdown.hasNoEntityCollision(entity);
    }

    /** Collects the exact entity collision shapes supplied by Minecraft and addon mixins, then supplements them with collidable entity AABBs. */
    private static List<AxisAlignedBB> getStandableEntityCollisionBoxes(
            Cube cube, AxisAlignedBB query) {
        List<AxisAlignedBB> boxes = new ArrayList<>();
        if (cube == null || cube.level == null || query == null) {
            return boxes;
        }

        cube.level.getEntityCollisions(
                cube,
                query,
                entity -> isGenericStandableEntity(cube, entity)
        ).forEach(shape -> {
            if (shape == null || shape.isEmpty()) {
                return;
            }
            for (AxisAlignedBB box : shape.toAabbs()) {
                addUniqueBox(boxes, box);
            }
        });

        for (Entity entity : cube.level.getEntities(
                cube, query, candidate -> isGenericStandableEntity(cube, candidate))) {
            addUniqueBox(boxes, entity.getBoundingBox());
        }
        return boxes;
    }

    private static boolean isGenericStandableEntity(Cube cube, Entity entity) {
        if (cube == null || entity == null || entity == cube || !entity.isAlive()
                || entity instanceof Cube || entity instanceof PlayerEntity) {
            return false;
        }
        if (entity == cube.getVehicle() || cube.isPassengerOfSameVehicle(entity)) {
            return false;
        }
        AxisAlignedBB box = entity.getBoundingBox();
        if (box == null
                || box.getXsize() <= EPSILON
                || box.getYsize() <= EPSILON
                || box.getZsize() <= EPSILON) {
            return false;
        }

        // Aperture Props carries riders with direct setPos updates and its panel entities do not advertise the normal vanilla canCollideWith.
        if (isExplicitAperturePropsPlatform(entity)) {
            return true;
        }

        return entity.canBeCollidedWith()
                && entity.canCollideWith(cube);
    }

    private static boolean isExplicitAperturePropsPlatform(Entity entity) {
        if (entity == null || entity.getType() == null) {
            return false;
        }
        ResourceLocation id = entity.getType().getRegistryName();
        if (id == null || !"apertureprops".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        return "piston_panel".equals(path)
                || "heavy_duty_panel".equals(path)
                || "elevator_platform".equals(path);
    }

    private static void addUniqueBox(List<AxisAlignedBB> boxes, AxisAlignedBB box) {
        if (box == null
                || box.getXsize() <= EPSILON
                || box.getYsize() <= EPSILON
                || box.getZsize() <= EPSILON) {
            return;
        }
        for (AxisAlignedBB existing : boxes) {
            if (Math.abs(existing.minX - box.minX) <= EPSILON
                    && Math.abs(existing.minY - box.minY) <= EPSILON
                    && Math.abs(existing.minZ - box.minZ) <= EPSILON
                    && Math.abs(existing.maxX - box.maxX) <= EPSILON
                    && Math.abs(existing.maxY - box.maxY) <= EPSILON
                    && Math.abs(existing.maxZ - box.maxZ) <= EPSILON) {
                return;
            }
        }
        boxes.add(box);
    }

    /** Resolves a deep overlap caused by a moving standable entity entering the Cube between its own ticks. */
    private static void resolveStandableEntityPenetration(
            Cube cube,
            ModelCubeCollisionProfile profile) {
        for (int iteration = 0; iteration < ENTITY_PLATFORM_RESOLVE_ITERATIONS; iteration++) {
            List<OrientedCollisionBox> pieces = profile.buildDownGravityCube(cube);
            AxisAlignedBB bounds = ModelCubeCollisionProfile.getBounds(pieces);
            if (bounds == null) {
                return;
            }

            Vector3d best = null;
            double bestLength = Double.POSITIVE_INFINITY;
            for (AxisAlignedBB entityBox : getStandableEntityCollisionBoxes(
                    cube, bounds.inflate(ENTITY_PLATFORM_QUERY_MARGIN))) {
                if (!bounds.intersects(entityBox)) {
                    continue;
                }
                for (OrientedCollisionBox piece : pieces) {
                    Vector3d correction = piece.getSupportAwareCorrectionFrom(
                            entityBox, DOWN_MODEL_UP);
                    if (correction == null) {
                        continue;
                    }
                    double length = correction.length();
                    if (length < bestLength) {
                        best = correction;
                        bestLength = length;
                    }
                }
            }

            if (best == null || best.length() <= CUBE_RECOVERY_SLOP) {
                return;
            }
            applyPositionCorrection(cube, best, true);
            cancelVelocityInto(cube, best);
        }
    }

    /** Deep-overlap recovery must clear the complete compound model at once. */
    private static Vector3d findPlayerCompoundRecoveryCorrection(
            AxisAlignedBB playerBox,
            List<OrientedCollisionBox> pieces,
            Vector3d supportAxis) {
        AxisAlignedBB probe = playerBox;
        Vector3d total = Vector3d.ZERO;
        for (int iteration = 0; iteration < 6; iteration++) {
            Vector3d correction = findPlayerCorrection(
                    probe, pieces, Vector3d.ZERO, false, supportAxis);
            if (correction == null || correction.length() <= PLAYER_CONTACT_SLOP) {
                break;
            }
            total = total.add(correction);
            probe = playerBox.move(total);
        }

        if (total.lengthSqr() <= EPSILON * EPSILON) {
            return null;
        }
        return total;
    }

    /** Last-resort recovery tries every broad-bounds exit, shortest first, and accepts only a block-clipped translation that clears every model piece. */
    private static Vector3d findPlayerBoundsEscape(
            PlayerEntity player,
            AxisAlignedBB playerBox,
            AxisAlignedBB modelBounds,
            List<OrientedCollisionBox> pieces) {
        if (player == null || playerBox == null || modelBounds == null
                || !playerBox.intersects(modelBounds)) {
            return null;
        }

        Vector3d[] candidates = {
                new Vector3d(modelBounds.minX - playerBox.maxX, 0.0D, 0.0D),
                new Vector3d(modelBounds.maxX - playerBox.minX, 0.0D, 0.0D),
                new Vector3d(0.0D, modelBounds.minY - playerBox.maxY, 0.0D),
                new Vector3d(0.0D, modelBounds.maxY - playerBox.minY, 0.0D),
                new Vector3d(0.0D, 0.0D, modelBounds.minZ - playerBox.maxZ),
                new Vector3d(0.0D, 0.0D, modelBounds.maxZ - playerBox.minZ)
        };
        Vector3d localUp = getLocalUp(player);
        boolean[] tried = new boolean[candidates.length];
        for (int phase = 0; phase < 2; phase++) {
            for (int attempt = 0; attempt < candidates.length; attempt++) {
                int bestIndex = -1;
                double bestLength = Double.POSITIVE_INFINITY;
                for (int index = 0; index < candidates.length; index++) {
                    if (tried[index]) continue;
                    Vector3d candidate = candidates[index];
                    double length = candidate.length();
                    if (length <= PLAYER_CONTACT_SLOP) continue;
                    boolean gravityAxis = Math.abs(candidate.scale(1.0D / length).dot(localUp)) > 0.5D;
                    if ((phase == 0 && gravityAxis) || (phase == 1 && !gravityAxis)) continue;
                    if (length < bestLength) {
                        bestIndex = index;
                        bestLength = length;
                    }
                }
                if (bestIndex < 0) break;
                tried[bestIndex] = true;

                Vector3d safe = clipPlayerCorrectionAgainstBlocks(
                        player, candidates[bestIndex]);
                if (safe.length() <= PLAYER_RECOVERY_SLOP) continue;
                if (clearsPlayerFromPieces(playerBox.move(safe), pieces)) {
                    return safe;
                }
            }
        }
        return null;
    }

    private static boolean clearsPlayerFromPieces(
            AxisAlignedBB playerBox,
            List<OrientedCollisionBox> pieces) {
        if (playerBox == null || pieces == null) return true;
        for (OrientedCollisionBox piece : pieces) {
            if (piece != null && piece.getCorrectionFrom(playerBox) != null) {
                return false;
            }
        }
        return true;
    }

    private static int sweepSteps(Vector3d movement) {
        return Math.min(
                MAX_SWEEP_STEPS,
                Math.max(1, (int)Math.ceil(movement.length() / SWEEP_STEP))
        );
    }

    private static void resolveCurrentBlockPenetration(Cube cube,
                                                       ModelCubeCollisionProfile profile,
                                                       Vector3d attemptedMovement) {
        resolveCurrentBlockPenetration(
                cube,
                profile,
                attemptedMovement,
                CUBE_RECOVERY_SLOP,
                BLOCK_RESOLVE_ITERATIONS
        );
    }

    private static void resolveCurrentBlockPenetration(Cube cube,
                                                       ModelCubeCollisionProfile profile,
                                                       Vector3d attemptedMovement,
                                                       double recoverySlop,
                                                       int maxIterations) {
        double safeSlop = Math.max(EPSILON, recoverySlop);
        int iterations = Math.max(1, maxIterations);
        for (int iteration = 0; iteration < iterations; iteration++) {
            Vector3d correction = findSmallestBlockCorrection(
                    cube,
                    profile,
                    cube.position(),
                    attemptedMovement,
                    false
            );
            if (correction == null || correction.length() <= safeSlop) {
                return;
            }

            applyPositionCorrection(cube, correction, true);
            cancelVelocityInto(cube, correction);
        }
    }

    private static Vector3d findSmallestBlockCorrection(Cube cube,
                                                            ModelCubeCollisionProfile profile,
                                                            Vector3d entityPosition,
                                                            Vector3d attemptedMovement,
                                                            boolean requireMovingInto) {
        double yaw = ModelCubeCollisionProfile.getEntityYawRadians(cube);
        List<OrientedCollisionBox> pieces = profile.buildDownGravityCube(cube, entityPosition, yaw);
        AxisAlignedBB profileBounds = ModelCubeCollisionProfile.getBounds(pieces);
        if (profileBounds == null) {
            return null;
        }

        Vector3d best = null;
        double bestLength = Double.POSITIVE_INFINITY;
        Vector3d bestTangent = null;
        double bestTangentLength = Double.POSITIVE_INFINITY;
        Vector3d bestSupport = null;
        double bestSupportLength = Double.POSITIVE_INFINITY;
        Vector3d localUp = DOWN_MODEL_UP;
        boolean tangentOnlyAttempt = attemptedMovement != null
                && Math.abs(attemptedMovement.y) <= EPSILON
                && (attemptedMovement.x * attemptedMovement.x + attemptedMovement.z * attemptedMovement.z)
                > EPSILON * EPSILON;

        for (AxisAlignedBB blockBox : getBlockCollisionBoxes(cube, profileBounds.inflate(BLOCK_QUERY_MARGIN))) {
            // Horizontal glide across an already-supporting floor must not be interpreted as
            // a wall collision merely because a rotated model corner has a shallow overlap.
            if (tangentOnlyAttempt && isPureDownSupportContact(profileBounds, blockBox)) {
                continue;
            }
            for (OrientedCollisionBox piece : pieces) {
                Vector3d correction = piece.getSupportAwareCorrectionFrom(blockBox);

                // A shallow contact at the very top/bottom corner of a block is not stable floor support.
                if (correction == null) {
                    Vector3d tangentCorrection =
                            piece.getTangentPlaneCorrectionFrom(blockBox, localUp);
                    if (tangentCorrection != null
                            && (!requireMovingInto
                            || attemptedMovement == null
                            || attemptedMovement.lengthSqr() <= EPSILON * EPSILON
                            || tangentCorrection.dot(attemptedMovement) < -EPSILON)) {
                        correction = tangentCorrection;
                    }
                }
                if (correction == null) {
                    continue;
                }
                if (requireMovingInto
                        && attemptedMovement != null
                        && attemptedMovement.lengthSqr() > EPSILON * EPSILON
                        && correction.dot(attemptedMovement) >= -EPSILON) {
                    continue;
                }

                double length = correction.length();
                if (length < bestLength) {
                    best = correction;
                    bestLength = length;
                }

                double supportAmount = Math.abs(correction.dot(localUp));
                double tangentAmount = correction.subtract(
                        localUp.scale(correction.dot(localUp))
                ).length();
                boolean supportCorrection = supportAmount > tangentAmount;
                if (supportCorrection) {
                    if (length < bestSupportLength) {
                        bestSupport = correction;
                        bestSupportLength = length;
                    }
                } else if (length < bestTangentLength) {
                    bestTangent = correction;
                    bestTangentLength = length;
                }
            }
        }

        // Deep-overlap recovery must clear a real wall penetration before a shallow block-top contact is allowed to support the cube.
        if (!requireMovingInto && bestTangent != null && bestSupport != null) {
            return bestTangent;
        }
        return best;
    }

    private static void resolveCubePairs(Cube first,
                                         ModelCubeCollisionProfile firstProfile) {
        AxisAlignedBB firstBounds = firstProfile.getBoundsDownGravityCube(first);
        if (firstBounds == null) {
            return;
        }

        List<Entity> nearby = first.level.getEntities(
                first,
                firstBounds.inflate(0.25D),
                entity -> entity instanceof Cube
                        && entity.getId() < first.getId()
                        && !isWaterWireMeshPair(first, entity)
                        && !entity.isPassenger()
                        && ModelCubeCollisionProfiles.usesModelCollision(entity)
                        && !CubeLockdown.hasNoEntityCollision(entity)
        );

        for (Entity entity : nearby) {
            Cube second = (Cube)entity;
            if (!second.isAlive()) {
                continue;
            }

            ModelCubeCollisionProfile secondProfile = ModelCubeCollisionProfiles.getProfile(second);
            if (secondProfile == null) {
                continue;
            }

            for (int iteration = 0; iteration < PAIR_RESOLVE_ITERATIONS; iteration++) {
                Vector3d correction = findProfileCorrection(first, firstProfile, second, secondProfile);
                if (correction == null || correction.length() <= CUBE_RECOVERY_SLOP) {
                    break;
                }

                // Deep-overlap recovery only.
                Vector3d firstCorrection = correction.scale(0.5D);
                Vector3d secondCorrection = correction.scale(-0.5D);
                applyPositionCorrection(first, firstCorrection, true);
                applyPositionCorrection(second, secondCorrection, true);
                cancelVelocityInto(first, firstCorrection);
                cancelVelocityInto(second, secondCorrection);
            }
        }
    }

    private static Vector3d findProfileCorrection(Cube first,
                                                   ModelCubeCollisionProfile firstProfile,
                                                   Cube second,
                                                   ModelCubeCollisionProfile secondProfile) {
        List<OrientedCollisionBox> firstPieces = firstProfile.buildDownGravityCube(first);
        List<OrientedCollisionBox> secondPieces = secondProfile.buildDownGravityCube(second);
        AxisAlignedBB firstBounds = ModelCubeCollisionProfile.getBounds(firstPieces);
        AxisAlignedBB secondBounds = ModelCubeCollisionProfile.getBounds(secondPieces);
        if (firstBounds == null || secondBounds == null || !firstBounds.intersects(secondBounds)) {
            return null;
        }

        Vector3d best = null;
        double bestLength = Double.POSITIVE_INFINITY;
        for (OrientedCollisionBox firstPiece : firstPieces) {
            for (OrientedCollisionBox secondPiece : secondPieces) {
                Vector3d correction = firstPiece.getCorrectionFrom(secondPiece);
                if (correction == null) {
                    continue;
                }
                double length = correction.length();
                if (length < bestLength) {
                    best = correction;
                    bestLength = length;
                }
            }
        }
        return best;
    }

    private static Vector3d clipPlayerCorrectionAgainstBlocks(PlayerEntity player,
                                                               Vector3d correction) {
        if (!hasBlockingBlockCollision(player, player.getBoundingBox().move(correction))) {
            return correction;
        }

        double low = 0.0D;
        double high = 1.0D;
        for (int i = 0; i < 12; i++) {
            double middle = (low + high) * 0.5D;
            Vector3d probe = correction.scale(middle);
            if (hasBlockingBlockCollision(player, player.getBoundingBox().move(probe))) {
                high = middle;
            } else {
                low = middle;
            }
        }
        return correction.scale(low);
    }

    private static boolean hasBlockingBlockCollision(Entity entity, AxisAlignedBB box) {
        return entity.level.getBlockCollisions(entity, box, (state, pos) -> true)
                .findAny()
                .isPresent();
    }

    private static List<AxisAlignedBB> getBlockCollisionBoxes(Entity context,
                                                               AxisAlignedBB bounds) {
        List<AxisAlignedBB> boxes = new ArrayList<>();
        World level = context.level;
        int minX = MathHelper.floor(bounds.minX - EPSILON);
        int minY = MathHelper.floor(bounds.minY - EPSILON);
        int minZ = MathHelper.floor(bounds.minZ - EPSILON);
        int maxX = MathHelper.floor(bounds.maxX + EPSILON);
        int maxY = MathHelper.floor(bounds.maxY + EPSILON);
        int maxZ = MathHelper.floor(bounds.maxZ + EPSILON);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (WaterCubePassThrough.shouldPassThrough(context, state)) {
                        continue;
                    }
                    // Preserve the moving Cube as the selection context.
                    VoxelShape shape = state.getCollisionShape(
                            level, pos, ISelectionContext.of(context));
                    if (shape.isEmpty()) {
                        continue;
                    }
                    for (AxisAlignedBB local : shape.toAabbs()) {
                        AxisAlignedBB world = local.move(pos);
                        if (world.intersects(bounds)) {
                            boxes.add(world);
                        }
                    }
                }
            }
        }
        return boxes;
    }

    private static Entity getSuppressedOrbitPlatform(PlayerEntity player) {
        Entity platform = OrbitRiderCarryCollisionContext.getSuppressedPlatform(player);
        if (platform != null) {
            return platform;
        }
        platform = OrbitRiderMovementCollisionContext.getPlatform(player);
        if (platform != null) {
            return platform;
        }
        return OrbitRiderPoseCollisionContext.getSuppressedPlatform(player);
    }

    private static boolean isSuppressedOrbitPlatform(PlayerEntity player, Entity entity) {
        return entity != null && entity == getSuppressedOrbitPlatform(player);
    }

    private static void applyPositionCorrection(Entity entity,
                                                Vector3d correction,
                                                boolean preserveRenderHistory) {
        if (correction == null || correction.lengthSqr() <= EPSILON * EPSILON) {
            return;
        }

        // Model-collision corrections are direct setPos moves and so bypass Entity#collide.
        correction = ClipbrushZoneManager.clipMovement(entity, correction);
        if (correction == null || correction.lengthSqr() <= EPSILON * EPSILON) {
            return;
        }

        Vector3d target = entity.position().add(correction);
        entity.setPos(target.x, target.y, target.z);
        entity.hasImpulse = true;

        if (preserveRenderHistory) {
            entity.xo += correction.x;
            entity.yo += correction.y;
            entity.zo += correction.z;
            entity.xOld += correction.x;
            entity.yOld += correction.y;
            entity.zOld += correction.z;
        }
    }

    private static void cancelVelocityInto(Entity entity, Vector3d correction) {
        if (correction == null || correction.lengthSqr() <= EPSILON * EPSILON) {
            return;
        }

        Vector3d normal = correction.normalize();
        Vector3d velocity = entity.getDeltaMovement();
        double into = velocity.dot(normal);
        if (into < 0.0D) {
            entity.setDeltaMovement(velocity.subtract(normal.scale(into)));
        }
    }

    private static final class RecentDropCollision {
        private final UUID playerId;
        private final long minimumSuppressUntilGameTime;
        private final long expiresAtGameTime;

        private RecentDropCollision(UUID playerId,
                                    long minimumSuppressUntilGameTime,
                                    long expiresAtGameTime) {
            this.playerId = playerId;
            this.minimumSuppressUntilGameTime = minimumSuppressUntilGameTime;
            this.expiresAtGameTime = expiresAtGameTime;
        }
    }

    private static final class SweepHit {
        private final double safeT;
        private final Vector3d normal;

        private SweepHit(double safeT, Vector3d normal) {
            this.safeT = MathHelper.clamp(safeT, 0.0D, 1.0D);
            this.normal = normal;
        }
    }
}
