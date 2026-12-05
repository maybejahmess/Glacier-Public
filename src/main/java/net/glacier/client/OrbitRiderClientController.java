package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.compat.GravityModCompat;
import net.glacier.network.GlacierNetwork;
import net.glacier.util.CubeLockdown;
import net.glacier.util.PortalModNativeMomentumGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.util.MovementInput;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.mixin.glacier.EntityCollisionInvoker;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;

/** Carries the local player by the exact client-side movement of the one orbiting cube selected by the server. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class OrbitRiderClientController {
    private static final int PACKET_GRACE_TICKS = 3;
    /** A short packet gap is normal, but a client/server hitch can advance several local game ticks before the next reliable carry packet is handled. */
    private static final int LAG_SUPPORT_GRACE_TICKS = 40;
    private static final double LAG_SUPPORT_BELOW_FACE_TOLERANCE = 0.85D;
    private static final double LAG_SUPPORT_ABOVE_FACE_TOLERANCE = 0.75D;
    private static final double LAG_SUPPORT_TANGENTIAL_GAP_TOLERANCE = 0.35D;
    private static final double RIDER_JUMP_OFF_SPEED = 0.16D;
    private static final double RIDER_CONTACT_GAP = 0.001D;
    private static final double MAX_SUPPORT_CORRECTION = 0.60D;
    private static final double MAX_CLIENT_PLATFORM_STEP_SQR = 16.0D;
    private static final double RIDER_CROUCH_EDGE_OVERLAP = 0.05D;
    private static final double RIDER_STANDING_EDGE_OVERLAP = 0.001D;
    private static final int STAND_EDGE_RELEASE_GRACE_TICKS = 4;
    private static final double OUTWARD_MOVEMENT_EPSILON = 1.0E-4D;
    /** Tiny support/edge corrections are physical, not part of the rendered orbit path. */
    private static final double MAX_INSTANT_RENDER_CORRECTION = 0.05D;
    // Permit a full one-block recovery after a delayed platform packet.
    private static final double MAX_CLIENT_EDGE_CORRECTION_SQR = 1.0D;

    private static int platformEntityId = -1;
    private static Vector3d lastPlatformPosition = Vector3d.ZERO;
    private static long lastPacketGameTime = Long.MIN_VALUE;
    private static boolean active;
    private static boolean crouchInputActive;
    private static boolean lastSentCrouchInput;
    private static long lastCrouchInputSendTime = Long.MIN_VALUE;
    private static long edgeReleaseGuardUntilGameTime = Long.MIN_VALUE;
    /** Game tick in which the local player's own tick completed. */
    private static long localPlayerTickCompletedGameTime = Long.MIN_VALUE;
    private static long pendingInterpolationRepairGameTime = Long.MIN_VALUE;
    private static Vector3d pendingInterpolationRepair = Vector3d.ZERO;
    private static long lastActualPlatformCarryGameTime = Long.MIN_VALUE;

    /* Non-DOWN/mixed-gravity packet movement is staged until the authorized Cube actually begins its client tick. */
    private static int stagedNonDownPlatformEntityId = -1;
    private static Vector3d stagedNonDownPacketTarget = Vector3d.ZERO;
    private static int stagedNonDownLerpSteps;
    private static long successfulNonDownPreCarryGameTime = Long.MIN_VALUE;
    private static int successfulNonDownPreCarryPlatformEntityId = -1;
    private static Vector3d successfulNonDownPreCarryMovement = Vector3d.ZERO;
    private static Vector3d successfulNonDownPreCarryAppliedMovement = Vector3d.ZERO;

    private OrbitRiderClientController() {
    }

    public static void handleServerCarry(int platformId,
                                         Vector3d serverPlatformPosition,
                                         Vector3d serverPlayerPosition,
                                         Vector3d serverVelocity) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (player == null || player.level == null) {
            clear();
            return;
        }
        if (platformId < 0) {
            clear();
            return;
        }

        Entity platform = player.level.getEntity(platformId);
        if (platform == null || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            clear();
            return;
        }

        // Do not rebuild a server-space offset every packet.
        if (!active || platformEntityId != platformId) {
            platformEntityId = platformId;
            lastPlatformPosition = platform.position();
            stagedNonDownPlatformEntityId = -1;
            stagedNonDownPacketTarget = Vector3d.ZERO;
            stagedNonDownLerpSteps = 0;
            active = true;
        }

        lastPacketGameTime = player.level.getGameTime();
        OrbitRiderSupportTracker.markSupported(player, platform);
    }

    /** Packet-scoped replacement for the retired global Entity#setPos hook. */
    public static void beforePlatformLerpStep(Entity platform,
                                              Vector3d packetTargetPosition,
                                              int lerpSteps) {
        if (platform == null || packetTargetPosition == null) {
            return;
        }

        // Normal DOWN/DOWN riding must never derive player movement from the packet's future lerp target.
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player != null
                && !GravityModCompat.isNonDownGravity(player)
                && !GravityModCompat.isNonDownGravity(platform)) {
            stagedNonDownPlatformEntityId = -1;
            stagedNonDownPacketTarget = Vector3d.ZERO;
            stagedNonDownLerpSteps = 0;
            refreshDownPacketSupport(player, platform);
            return;
        }

        stageNonDownPlatformLerp(platform, packetTargetPosition, lerpSteps);
    }

    private static void stageNonDownPlatformLerp(Entity platform,
                                                  Vector3d packetTargetPosition,
                                                  int lerpSteps) {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (!active || player == null || player.level == null
                || platformEntityId != platform.getId()
                || platform.level != player.level
                || !platform.isAlive() || !player.isAlive()
                || player.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)
                || (!GravityModCompat.isNonDownGravity(player)
                    && !GravityModCompat.isNonDownGravity(platform))
                || !Double.isFinite(packetTargetPosition.x)
                || !Double.isFinite(packetTargetPosition.y)
                || !Double.isFinite(packetTargetPosition.z)) {
            return;
        }

        stagedNonDownPlatformEntityId = platform.getId();
        stagedNonDownPacketTarget = packetTargetPosition;
        stagedNonDownLerpSteps = Math.max(1, lerpSteps);
    }

    /** True only for the authorized non-DOWN/mixed-gravity platform. */
    public static boolean shouldCaptureNonDownPlatformClientTick(Entity platform) {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        return active
                && player != null
                && player.level != null
                && platform != null
                && platformEntityId == platform.getId()
                && platform.level == player.level
                && platform.isAlive()
                && player.isAlive()
                && !player.isPassenger()
                && !CubeLockdown.hasNoEntityCollision(platform)
                && hasLiveCarryAuthorization(player, platform)
                && (GravityModCompat.isNonDownGravity(player)
                    || GravityModCompat.isNonDownGravity(platform));
    }

    /** Consumes one staged interpolation step immediately before the Cube's real client tick. */
    public static Vector3d beforeNonDownPlatformClientTick(Entity platform) {
        successfulNonDownPreCarryGameTime = Long.MIN_VALUE;
        successfulNonDownPreCarryPlatformEntityId = -1;
        successfulNonDownPreCarryMovement = Vector3d.ZERO;
        successfulNonDownPreCarryAppliedMovement = Vector3d.ZERO;

        if (!shouldCaptureNonDownPlatformClientTick(platform)
                || stagedNonDownPlatformEntityId != platform.getId()
                || stagedNonDownLerpSteps <= 0) {
            return Vector3d.ZERO;
        }

        Vector3d currentPosition = platform.position();
        int steps = Math.max(1, stagedNonDownLerpSteps);
        Vector3d nextPosition = currentPosition.add(
                stagedNonDownPacketTarget.subtract(currentPosition)
                        .scale(1.0D / steps));
        Vector3d expectedMovement = nextPosition.subtract(currentPosition);
        double movementLengthSqr = expectedMovement.lengthSqr();
        if (!Double.isFinite(movementLengthSqr)
                || movementLengthSqr < 1.0E-12D
                || movementLengthSqr > MAX_CLIENT_PLATFORM_STEP_SQR) {
            stagedNonDownLerpSteps = 0;
            return Vector3d.ZERO;
        }

        stagedNonDownLerpSteps = Math.max(0, stagedNonDownLerpSteps - 1);
        beforePlatformPositionChange(platform, nextPosition);

        long gameTime = platform.level.getGameTime();
        if (successfulNonDownPreCarryGameTime == gameTime
                && successfulNonDownPreCarryPlatformEntityId == platform.getId()) {
            return successfulNonDownPreCarryMovement;
        }
        return Vector3d.ZERO;
    }

    /** Reconciles the staged rider-first step against the movement the Cube actually completed. */
    public static void afterNonDownPlatformClientTick(Entity platform,
                                                       Vector3d positionBeforeTick,
                                                       Vector3d preCarriedMovement) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (!active || player == null || player.level == null
                || platform == null || positionBeforeTick == null
                || platformEntityId != platform.getId()
                || platform.level != player.level
                || !platform.isAlive() || !player.isAlive()
                || player.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)
                || (!GravityModCompat.isNonDownGravity(player)
                    && !GravityModCompat.isNonDownGravity(platform))) {
            return;
        }

        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            return;
        }

        Vector3d currentPlatformPosition = platform.position();
        Vector3d actualMovement = currentPlatformPosition.subtract(positionBeforeTick);
        double movementLengthSqr = actualMovement.lengthSqr();
        if (!Double.isFinite(movementLengthSqr)
                || movementLengthSqr > MAX_CLIENT_PLATFORM_STEP_SQR) {
            return;
        }

        Vector3d alreadyCarried = preCarriedMovement == null
                ? Vector3d.ZERO
                : preCarriedMovement;
        Vector3d totalAppliedMovement = successfulNonDownPreCarryGameTime
                        == player.level.getGameTime()
                && successfulNonDownPreCarryPlatformEntityId == platform.getId()
                ? successfulNonDownPreCarryAppliedMovement
                : Vector3d.ZERO;

        Vector3d remainingMovement = actualMovement.subtract(alreadyCarried);
        if (remainingMovement.lengthSqr() > 1.0E-12D) {
            totalAppliedMovement = totalAppliedMovement.add(
                    carryPlayerByActualPlatformMovement(
                            player, platform, remainingMovement));
        }

        long gameTime = player.level.getGameTime();
        lastActualPlatformCarryGameTime = gameTime;
        lastPlatformPosition = currentPlatformPosition;

        // Match render history to only the real platform-following component.
        Vector3d renderCarry = platformFollowingComponent(
                actualMovement, totalAppliedMovement);
        Vector3d nonPlatformCorrection = totalAppliedMovement.subtract(renderCarry);
        if (localPlayerTickCompletedGameTime != gameTime) {
            if (renderCarry.lengthSqr() > 1.0E-12D) {
                if (pendingInterpolationRepairGameTime != gameTime) {
                    pendingInterpolationRepairGameTime = gameTime;
                    pendingInterpolationRepair = Vector3d.ZERO;
                }
                pendingInterpolationRepair = pendingInterpolationRepair.add(renderCarry);
            }
        } else if (nonPlatformCorrection.lengthSqr() > 1.0E-12D) {
            shiftInterpolationHistory(player, nonPlatformCorrection);
        }
    }

    private static void refreshDownPacketSupport(ClientPlayerEntity player,
                                                  Entity platform) {
        if (!active || player == null || player.level == null
                || platform == null || platformEntityId != platform.getId()
                || platform.level != player.level
                || !platform.isAlive() || !player.isAlive()
                || player.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)
                || !hasLiveCarryAuthorization(player, platform)) {
            return;
        }

        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            return;
        }
        OrbitRiderSupportTracker.markSupported(player, platform);
    }

    /** Carries the local rider before the authorized Orbit platform applies its next tracked position. */
    public static void beforePlatformPositionChange(Entity platform,
                                                    Vector3d targetPosition) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (!active || player == null || player.level == null
                || platform == null || targetPosition == null
                || platformEntityId != platform.getId()
                || platform.level != player.level
                || !platform.isAlive() || !player.isAlive()
                || player.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)
                || !hasLiveCarryAuthorization(player, platform)
                || !Double.isFinite(targetPosition.x)
                || !Double.isFinite(targetPosition.y)
                || !Double.isFinite(targetPosition.z)) {
            return;
        }

        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            return;
        }

        Vector3d fullPlatformMovement = targetPosition.subtract(platform.position());
        double movementLengthSqr = fullPlatformMovement.lengthSqr();
        if (!Double.isFinite(movementLengthSqr)
                || movementLengthSqr < 1.0E-12D
                || movementLengthSqr > MAX_CLIENT_PLATFORM_STEP_SQR) {
            return;
        }

        OrbitRiderSupportTracker.markSupported(player, platform);

        Vector3d upAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        boolean ordinaryDownPair = !GravityModCompat.isNonDownGravity(player)
                && !GravityModCompat.isNonDownGravity(platform);

        // DOWN/DOWN never moves from a packet target.
        if (ordinaryDownPair) {
            return;
        }

        Vector3d platformMovement = fullPlatformMovement;

        AxisAlignedBB futurePlatformBox = platform.getBoundingBox().move(platformMovement);
        AxisAlignedBB translatedPlayerBox = player.getBoundingBox().move(platformMovement);
        double supportCorrection = maximumProjection(futurePlatformBox, upAxis)
                + RIDER_CONTACT_GAP
                - minimumProjection(translatedPlayerBox, upAxis);
        if (!Double.isFinite(supportCorrection)) {
            return;
        }
        supportCorrection = Math.max(-MAX_SUPPORT_CORRECTION,
                Math.min(MAX_SUPPORT_CORRECTION, supportCorrection));

        Vector3d combinedMovement = platformMovement
                .add(upAxis.scale(supportCorrection));
        long gameTime = player.level.getGameTime();
        boolean crouchingNow = crouchInputActive
                || minecraft.options.keyShift.isDown();
        boolean releaseGuardActive = edgeReleaseGuardUntilGameTime != Long.MIN_VALUE
                && gameTime <= edgeReleaseGuardUntilGameTime;
        Vector3d supportedVelocity = new Vector3d(
                localVelocity.x, 0.0D, localVelocity.z);

        // Do not run predicted horizontal edge correction for normal DOWN riding.
        if (!ordinaryDownPair) {
            if (crouchingNow || releaseGuardActive) {
                double requiredOverlap = crouchingNow
                        ? RIDER_CROUCH_EDGE_OVERLAP
                        : RIDER_STANDING_EDGE_OVERLAP;
                combinedMovement = clampMovementToPlatformEdge(
                        player, futurePlatformBox, combinedMovement,
                        requiredOverlap, supportedVelocity, false);
            } else {
                combinedMovement = clampMovementToPlatformEdge(
                        player, futurePlatformBox, combinedMovement,
                        RIDER_STANDING_EDGE_OVERLAP, supportedVelocity, true);
            }
        }

        Vector3d appliedMovement = movePlayerWithWorldCollision(
                player, platform, combinedMovement);

        // This path now runs only for alternate/mixed-gravity pairings.
        successfulNonDownPreCarryGameTime = player.level.getGameTime();
        successfulNonDownPreCarryPlatformEntityId = platform.getId();
        successfulNonDownPreCarryMovement = platformMovement;
        successfulNonDownPreCarryAppliedMovement = appliedMovement;
        lastPlatformPosition = targetPosition;
        player.fallDistance = 0.0F;
        player.setOnGround(true);
        OrbitRiderSupportTracker.markSupported(player, platform);
    }


    /** Fast client-mixin gate so only the one server-authorized DOWN/DOWN Orbit platform stores a pre-tick position. */
    public static boolean shouldCapturePlatformClientTick(Entity platform) {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        return active
                && player != null
                && player.level != null
                && platform != null
                && platformEntityId == platform.getId()
                && platform.level == player.level
                && platform.isAlive()
                && player.isAlive()
                && !player.isPassenger()
                && !CubeLockdown.hasNoEntityCollision(platform)
                && hasLiveCarryAuthorization(player, platform)
                && !GravityModCompat.isNonDownGravity(player)
                && !GravityModCompat.isNonDownGravity(platform);
    }

    /** Applies normal DOWN/DOWN Orbit carry immediately after the tracked Cube has completed its real client tick. */
    public static void afterPlatformClientTick(Entity platform,
                                               Vector3d positionBeforeTick) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (!active || player == null || player.level == null
                || platform == null || positionBeforeTick == null
                || platformEntityId != platform.getId()
                || platform.level != player.level
                || !platform.isAlive() || !player.isAlive()
                || player.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)
                || GravityModCompat.isNonDownGravity(player)
                || GravityModCompat.isNonDownGravity(platform)) {
            return;
        }

        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            return;
        }

        Vector3d currentPlatformPosition = platform.position();
        Vector3d platformMovement = currentPlatformPosition.subtract(positionBeforeTick);
        double movementLengthSqr = platformMovement.lengthSqr();
        if (!Double.isFinite(movementLengthSqr)
                || movementLengthSqr < 1.0E-12D
                || movementLengthSqr > MAX_CLIENT_PLATFORM_STEP_SQR) {
            return;
        }

        OrbitRiderSupportTracker.markSupported(player, platform);
        Vector3d appliedMovement = carryPlayerByActualPlatformMovement(
                player, platform, platformMovement);

        long gameTime = player.level.getGameTime();
        lastActualPlatformCarryGameTime = gameTime;

        // Render only the part of the player's completed move that truly follows the platform.
        Vector3d renderCarry = platformFollowingComponent(
                platformMovement, appliedMovement);
        Vector3d nonPlatformCorrection = appliedMovement.subtract(renderCarry);

        if (localPlayerTickCompletedGameTime != gameTime) {
            // The player's own tick will overwrite its old coordinates after this carry.
            if (renderCarry.lengthSqr() > 1.0E-12D) {
                if (pendingInterpolationRepairGameTime != gameTime) {
                    pendingInterpolationRepairGameTime = gameTime;
                    pendingInterpolationRepair = Vector3d.ZERO;
                }
                pendingInterpolationRepair = pendingInterpolationRepair.add(renderCarry);
            }
        } else if (nonPlatformCorrection.lengthSqr() > 1.0E-12D) {
            // The player already ticked, so preserve its normal movement history and shift only the correction into both old-coordinate sets.
            shiftInterpolationHistory(player, nonPlatformCorrection);
        }

        // The exact movement that just happened has been consumed.
        lastPlatformPosition = currentPlatformPosition;
    }

    private static Vector3d platformFollowingComponent(Vector3d platformMovement,
                                                        Vector3d appliedMovement) {
        if (platformMovement == null || appliedMovement == null) {
            return Vector3d.ZERO;
        }
        return new Vector3d(
                platformFollowingComponent(platformMovement.x, appliedMovement.x),
                platformFollowingComponent(platformMovement.y, appliedMovement.y),
                platformFollowingComponent(platformMovement.z, appliedMovement.z));
    }

    private static double platformFollowingComponent(double platformMovement,
                                                       double appliedMovement) {
        if (!Double.isFinite(platformMovement) || !Double.isFinite(appliedMovement)
                || Math.abs(platformMovement) < 1.0E-12D) {
            return 0.0D;
        }

        // The open Ferris-wheel path should apply the complete platform component.
        if (Math.abs(appliedMovement - platformMovement)
                <= MAX_INSTANT_RENDER_CORRECTION) {
            return platformMovement;
        }
        if (Math.signum(platformMovement) != Math.signum(appliedMovement)) {
            return 0.0D;
        }
        return Math.copySign(
                Math.min(Math.abs(platformMovement), Math.abs(appliedMovement)),
                platformMovement);
    }

    private static void shiftInterpolationHistory(ClientPlayerEntity player,
                                                   Vector3d correction) {
        player.xo += correction.x;
        player.yo += correction.y;
        player.zo += correction.z;
        player.xOld += correction.x;
        player.yOld += correction.y;
        player.zOld += correction.z;
    }

    /** Preserves crouch intent while riding an active orbit platform. */
    @SubscribeEvent
    public static void onInputUpdate(InputUpdateEvent event) {
        if (!(event.getPlayer() instanceof ClientPlayerEntity)) {
            return;
        }

        ClientPlayerEntity player = (ClientPlayerEntity)event.getPlayer();
        MovementInput input = event.getMovementInput();
        boolean wasCrouchRequested = crouchInputActive || lastSentCrouchInput;
        crouchInputActive = false;

        // Use the server-authorized platform packet as the authority here rather than the short-lived local support record alone.
        if (!active || platformEntityId < 0 || player.level == null) {
            return;
        }

        Entity platform = player.level.getEntity(platformEntityId);
        if (platform == null || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)
                || !hasLiveCarryAuthorization(player, platform)) {
            return;
        }

        boolean crouchRequested = input.shiftKeyDown
                || Minecraft.getInstance().options.keyShift.isDown();
        crouchInputActive = crouchRequested;

        // Store the physical key state in the same transient support record used on the server.
        OrbitRiderSupportTracker.markCrouchIntent(
                player, platform, crouchRequested);

        // Standing up at the last sliver of the cube used to disable every edge safeguard immediately.
        long gameTime = player.level.getGameTime();
        if (wasCrouchRequested && !crouchRequested) {
            edgeReleaseGuardUntilGameTime = gameTime + STAND_EDGE_RELEASE_GRACE_TICKS;
        } else if (crouchRequested) {
            edgeReleaseGuardUntilGameTime = Long.MIN_VALUE;
        }

        // Send raw key intent separately from vanilla's ground-surface-derived shift flag.
        if (crouchRequested != lastSentCrouchInput
                || gameTime - lastCrouchInputSendTime >= 2L) {
            GlacierNetwork.sendOrbitRiderInput(platformEntityId, crouchRequested);
            lastSentCrouchInput = crouchRequested;
            lastCrouchInputSendTime = gameTime;
        }

        if (!crouchRequested) {
            return;
        }

        input.shiftKeyDown = true;
        player.setShiftKeyDown(true);
        if (!player.abilities.flying
                && !GravityModCompat.isNonDownGravity(player)
                && !GravityModCompat.isNonDownGravity(platform)) {
            player.setPose(Pose.CROUCHING);
        }

        // Do not rewrite forwardImpulse or leftImpulse here.
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player == null || event.player != player || player.level == null) {
            return;
        }

        long gameTime = player.level.getGameTime();
        if (pendingInterpolationRepairGameTime == gameTime
                && pendingInterpolationRepair.lengthSqr() > 1.0E-12D) {
            Vector3d repair = pendingInterpolationRepair;
            player.xo -= repair.x;
            player.yo -= repair.y;
            player.zo -= repair.z;
            player.xOld -= repair.x;
            player.yOld -= repair.y;
            player.zOld -= repair.z;
        }

        pendingInterpolationRepairGameTime = Long.MIN_VALUE;
        pendingInterpolationRepair = Vector3d.ZERO;
        localPlayerTickCompletedGameTime = gameTime;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (player == null || player.level == null || !player.isAlive() || player.isPassenger()) {
            clear();
            return;
        }
        if (PortalModNativeMomentumGuard.isProtected(player)) {
            clear();
            return;
        }

        Entity platform = player.level.getEntity(platformEntityId);
        if (platform == null || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)
                || !hasLiveCarryAuthorization(player, platform)) {
            clear();
            return;
        }

        OrbitRiderSupportTracker.markSupported(player, platform);

        // Preserve only the physical crouch request.
        if (crouchInputActive) {
            player.setShiftKeyDown(true);
            if (!player.abilities.flying
                    && !GravityModCompat.isNonDownGravity(player)
                    && !GravityModCompat.isNonDownGravity(platform)) {
                player.setPose(Pose.CROUCHING);
            }
        }

        // Preserve an intentional jump.
        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            clear();
            return;
        }

        Vector3d currentPlatformPosition = platform.position();
        Vector3d platformMovement = currentPlatformPosition.subtract(lastPlatformPosition);
        if (platformMovement.lengthSqr() > MAX_CLIENT_PLATFORM_STEP_SQR) {
            clear();
            return;
        }

        // The post-Cube-tick hook already carried this exact completed step.
        if (player.level.getGameTime() != lastActualPlatformCarryGameTime) {
            carryPlayerByActualPlatformMovement(
                    player, platform, platformMovement);
        }
        lastPlatformPosition = currentPlatformPosition;
    }


    /** Carries the local rider by a platform delta that has already occurred on the client. */
    private static Vector3d carryPlayerByActualPlatformMovement(
            ClientPlayerEntity player,
            Entity platform,
            Vector3d platformMovement) {
        Vector3d upAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        AxisAlignedBB platformBox = platform.getBoundingBox();
        AxisAlignedBB translatedPlayerBox = player.getBoundingBox().move(platformMovement);
        double supportCorrection = maximumProjection(platformBox, upAxis)
                + RIDER_CONTACT_GAP
                - minimumProjection(translatedPlayerBox, upAxis);
        if (!Double.isFinite(supportCorrection)) {
            return Vector3d.ZERO;
        }
        supportCorrection = Math.max(-MAX_SUPPORT_CORRECTION,
                Math.min(MAX_SUPPORT_CORRECTION, supportCorrection));

        Vector3d combinedMovement = platformMovement.add(upAxis.scale(supportCorrection));
        long gameTime = player.level.getGameTime();
        boolean crouchingNow = crouchInputActive
                || Minecraft.getInstance().options.keyShift.isDown();
        boolean releaseGuardActive = edgeReleaseGuardUntilGameTime != Long.MIN_VALUE
                && gameTime <= edgeReleaseGuardUntilGameTime;
        boolean lagRecoveryActive = isLagSupportRecoveryActive(player, platform);
        boolean intentionalHorizontalInput = hasIntentionalHorizontalInput(player);

        Vector3d supportedVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        supportedVelocity = new Vector3d(supportedVelocity.x, 0.0D, supportedVelocity.z);

        if (crouchingNow || releaseGuardActive) {
            double requiredOverlap = crouchingNow
                    ? RIDER_CROUCH_EDGE_OVERLAP
                    : RIDER_STANDING_EDGE_OVERLAP;
            combinedMovement = clampMovementToPlatformEdge(
                    player, platform, combinedMovement,
                    requiredOverlap, supportedVelocity, false);
        } else {
            // During a packet hitch, collision resolution can manufacture a tiny outward velocity even though the user supplied no movement input.
            boolean allowIntentionalDeparture = !lagRecoveryActive
                    || intentionalHorizontalInput;
            combinedMovement = clampMovementToPlatformEdge(
                    player, platform, combinedMovement,
                    RIDER_STANDING_EDGE_OVERLAP, supportedVelocity,
                    allowIntentionalDeparture);
        }

        Vector3d appliedMovement = movePlayerWithWorldCollision(
                player, platform, combinedMovement);

        if (crouchingNow || releaseGuardActive
                || (lagRecoveryActive && !intentionalHorizontalInput)) {
            double requiredOverlap = crouchingNow
                    ? RIDER_CROUCH_EDGE_OVERLAP
                    : RIDER_STANDING_EDGE_OVERLAP;
            supportedVelocity = stopOutwardEdgeVelocity(
                    player, platform, supportedVelocity, requiredOverlap);
        }

        if (crouchingNow) {
            player.setShiftKeyDown(true);
            if (!player.abilities.flying
                    && !GravityModCompat.isNonDownGravity(player)
                    && !GravityModCompat.isNonDownGravity(platform)) {
                player.setPose(Pose.CROUCHING);
            }
        }

        player.setDeltaMovement(GravityModCompat.localToWorld(player, supportedVelocity));
        player.fallDistance = 0.0F;
        player.setOnGround(true);
        OrbitRiderSupportTracker.markSupported(player, platform);
        return appliedMovement;
    }

    /** Keeps a supported player on the moving cube's real top-face footprint. */
    private static Vector3d clampMovementToPlatformEdge(ClientPlayerEntity player,
                                                         Entity platform,
                                                         Vector3d requestedMovement,
                                                         double requiredOverlap,
                                                         Vector3d localVelocity,
                                                         boolean allowIntentionalDeparture) {
        return clampMovementToPlatformEdge(
                player, platform.getBoundingBox(), requestedMovement,
                requiredOverlap, localVelocity, allowIntentionalDeparture);
    }

    private static Vector3d clampMovementToPlatformEdge(ClientPlayerEntity player,
                                                         AxisAlignedBB platformBox,
                                                         Vector3d requestedMovement,
                                                         double requiredOverlap,
                                                         Vector3d localVelocity,
                                                         boolean allowIntentionalDeparture) {
        Vector3d rightAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

        AxisAlignedBB targetPlayerBox = player.getBoundingBox().move(requestedMovement);
        Vector3d correction = edgeCorrection(
                platformBox, targetPlayerBox, rightAxis, requiredOverlap,
                localVelocity.x, allowIntentionalDeparture);
        targetPlayerBox = targetPlayerBox.move(correction);
        correction = correction.add(edgeCorrection(
                platformBox, targetPlayerBox, forwardAxis, requiredOverlap,
                localVelocity.z, allowIntentionalDeparture));

        if (correction.lengthSqr() < 0.0000001D
                || correction.lengthSqr() > MAX_CLIENT_EDGE_CORRECTION_SQR) {
            return requestedMovement;
        }
        return requestedMovement.add(correction);
    }

    private static Vector3d edgeCorrection(AxisAlignedBB platformBox,
                                           AxisAlignedBB playerBox,
                                           Vector3d axis,
                                           double requiredOverlap,
                                           double localVelocityComponent,
                                           boolean allowIntentionalDeparture) {
        double maximumCenterOffset = Math.max(0.0D,
                projectionRadius(platformBox, axis)
                        + projectionRadius(playerBox, axis)
                        - requiredOverlap);
        double centerOffset = playerBox.getCenter()
                .subtract(platformBox.getCenter())
                .dot(axis);

        if (allowIntentionalDeparture
                && ((centerOffset > maximumCenterOffset
                        && localVelocityComponent > OUTWARD_MOVEMENT_EPSILON)
                || (centerOffset < -maximumCenterOffset
                        && localVelocityComponent < -OUTWARD_MOVEMENT_EPSILON))) {
            return Vector3d.ZERO;
        }

        double clampedOffset = Math.max(-maximumCenterOffset,
                Math.min(maximumCenterOffset, centerOffset));
        return axis.scale(clampedOffset - centerOffset);
    }



    private static Vector3d stopOutwardEdgeVelocity(ClientPlayerEntity player,
                                                     Entity platform,
                                                     Vector3d localVelocity,
                                                     double requiredOverlap) {
        Vector3d rightAxis = GravityModCompat.localToWorld(
                player, new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 0.0D, 1.0D));
        if (rightAxis.lengthSqr() < 0.000001D || forwardAxis.lengthSqr() < 0.000001D) {
            rightAxis = new Vector3d(1.0D, 0.0D, 0.0D);
            forwardAxis = new Vector3d(0.0D, 0.0D, 1.0D);
        } else {
            rightAxis = rightAxis.normalize();
            forwardAxis = forwardAxis.normalize();
        }

        AxisAlignedBB platformBox = platform.getBoundingBox();
        AxisAlignedBB playerBox = player.getBoundingBox();
        Vector3d centerOffset = playerBox.getCenter().subtract(platformBox.getCenter());
        double maximumRightOffset = Math.max(0.0D,
                projectionRadius(platformBox, rightAxis)
                        + projectionRadius(playerBox, rightAxis)
                        - requiredOverlap);
        double maximumForwardOffset = Math.max(0.0D,
                projectionRadius(platformBox, forwardAxis)
                        + projectionRadius(playerBox, forwardAxis)
                        - requiredOverlap);
        double rightOffset = centerOffset.dot(rightAxis);
        double forwardOffset = centerOffset.dot(forwardAxis);
        double edgeTolerance = 0.0125D;

        double localX = localVelocity.x;
        double localZ = localVelocity.z;
        if ((rightOffset >= maximumRightOffset - edgeTolerance && localX > 0.0D)
                || (rightOffset <= -maximumRightOffset + edgeTolerance && localX < 0.0D)) {
            localX = 0.0D;
        }
        if ((forwardOffset >= maximumForwardOffset - edgeTolerance && localZ > 0.0D)
                || (forwardOffset <= -maximumForwardOffset + edgeTolerance && localZ < 0.0D)) {
            localZ = 0.0D;
        }
        return new Vector3d(localX, 0.0D, localZ);
    }

    /** Reliable network packets are still the primary authority. */
    private static boolean hasLiveCarryAuthorization(ClientPlayerEntity player,
                                                      Entity platform) {
        if (!active || player == null || player.level == null
                || platform == null || platformEntityId != platform.getId()
                || platform.level != player.level || !platform.isAlive()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            return false;
        }

        long packetAge = player.level.getGameTime() - lastPacketGameTime;
        if (packetAge < 0L) {
            return false;
        }
        if (packetAge <= PACKET_GRACE_TICKS) {
            return true;
        }
        if (packetAge > LAG_SUPPORT_GRACE_TICKS
                || !OrbitCube.isOwnedOrbitingEntity(platform)) {
            return false;
        }
        return isWithinLagSupportShell(player, platform);
    }

    private static boolean isLagSupportRecoveryActive(ClientPlayerEntity player,
                                                       Entity platform) {
        if (player == null || player.level == null || platform == null) {
            return false;
        }
        long packetAge = player.level.getGameTime() - lastPacketGameTime;
        return packetAge > PACKET_GRACE_TICKS
                && packetAge <= LAG_SUPPORT_GRACE_TICKS
                && OrbitCube.isOwnedOrbitingEntity(platform);
    }

    private static boolean isWithinLagSupportShell(ClientPlayerEntity player,
                                                    Entity platform) {
        Vector3d upAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 1.0D, 0.0D)),
                new Vector3d(0.0D, 1.0D, 0.0D));
        Vector3d rightAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = normalizedAxis(GravityModCompat.localToWorld(
                player, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

        AxisAlignedBB playerBox = player.getBoundingBox();
        AxisAlignedBB platformBox = platform.getBoundingBox();
        double supportGap = minimumProjection(playerBox, upAxis)
                - maximumProjection(platformBox, upAxis);
        if (supportGap < -LAG_SUPPORT_BELOW_FACE_TOLERANCE
                || supportGap > LAG_SUPPORT_ABOVE_FACE_TOLERANCE) {
            return false;
        }

        return projectionOverlap(platformBox, playerBox, rightAxis)
                >= -LAG_SUPPORT_TANGENTIAL_GAP_TOLERANCE
                && projectionOverlap(platformBox, playerBox, forwardAxis)
                >= -LAG_SUPPORT_TANGENTIAL_GAP_TOLERANCE;
    }

    private static boolean hasIntentionalHorizontalInput(ClientPlayerEntity player) {
        if (player == null || player.input == null) {
            return false;
        }
        return Math.abs(player.input.leftImpulse) > 1.0E-4F
                || Math.abs(player.input.forwardImpulse) > 1.0E-4F;
    }

    private static double projectionOverlap(AxisAlignedBB first,
                                            AxisAlignedBB second,
                                            Vector3d axis) {
        return Math.min(maximumProjection(first, axis),
                        maximumProjection(second, axis))
                - Math.max(minimumProjection(first, axis),
                           minimumProjection(second, axis));
    }

    private static Vector3d normalizedAxis(Vector3d axis, Vector3d fallback) {
        return axis == null || axis.lengthSqr() < 0.000001D
                ? fallback
                : axis.normalize();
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

    /** Applies a custom platform translation only after Minecraft clips it against blocks and collision shapes. */
    private static Vector3d movePlayerWithWorldCollision(ClientPlayerEntity player,
                                                          Entity platform,
                                                          Vector3d requestedMovement) {
        if (requestedMovement == null || requestedMovement.lengthSqr() < 1.0E-12D) {
            return Vector3d.ZERO;
        }

        Vector3d clipped;
        OrbitRiderCarryCollisionContext.enter(player, platform);
        try {
            if (GravityModCompat.isNonDownGravity(player)) {
                GravityModCompat.setBackedOffMoveDelta(player, requestedMovement);
                try {
                    clipped = ((EntityCollisionInvoker)player)
                            .glacier$clipMovementAgainstCollisions(requestedMovement);
                } finally {
                    GravityModCompat.clearBackedOffMoveDelta(player);
                }
            } else {
                clipped = ((EntityCollisionInvoker)player)
                        .glacier$clipMovementAgainstCollisions(requestedMovement);
            }
        } finally {
            OrbitRiderCarryCollisionContext.exit(player, platform);
        }
        if (clipped == null
                || !Double.isFinite(clipped.x)
                || !Double.isFinite(clipped.y)
                || !Double.isFinite(clipped.z)) {
            return Vector3d.ZERO;
        }

        if (clipped.lengthSqr() > 1.0E-12D) {
            Vector3d destination = player.position().add(clipped);
            player.setPos(destination.x, destination.y, destination.z);
        }
        return clipped;
    }

    private static void clear() {
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player != null) {
            OrbitRiderSupportTracker.clear(player);
            if (active && platformEntityId >= 0 && lastSentCrouchInput) {
                GlacierNetwork.sendOrbitRiderInput(platformEntityId, false);
            }
        }
        active = false;
        platformEntityId = -1;
        lastPlatformPosition = Vector3d.ZERO;
        lastPacketGameTime = Long.MIN_VALUE;
        crouchInputActive = false;
        lastSentCrouchInput = false;
        lastCrouchInputSendTime = Long.MIN_VALUE;
        edgeReleaseGuardUntilGameTime = Long.MIN_VALUE;
        localPlayerTickCompletedGameTime = Long.MIN_VALUE;
        pendingInterpolationRepairGameTime = Long.MIN_VALUE;
        pendingInterpolationRepair = Vector3d.ZERO;
        lastActualPlatformCarryGameTime = Long.MIN_VALUE;
        stagedNonDownPlatformEntityId = -1;
        stagedNonDownPacketTarget = Vector3d.ZERO;
        stagedNonDownLerpSteps = 0;
        successfulNonDownPreCarryGameTime = Long.MIN_VALUE;
        successfulNonDownPreCarryPlatformEntityId = -1;
        successfulNonDownPreCarryMovement = Vector3d.ZERO;
        successfulNonDownPreCarryAppliedMovement = Vector3d.ZERO;
    }
}
