package net.portalmod.common.sorted.cube.glacier;

import net.glacier.common.CubeBuoyancyState;
import net.glacier.common.OrbitRiderCarryCollisionContext;
import net.glacier.event.CubeAdhesionGelHandler;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.glacier.init.GameRuleInit;
import net.glacier.network.GlacierNetwork;
import net.glacier.util.CubeLockdown;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.IcePickConfig;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.mixin.glacier.EntityCollisionInvoker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A zero-gravity, zero-drag cube that hovers half a block above its local gravity surface and makes nearby visible cubes and PortalMod. */
public class OrbitCube extends SpaceCube {
    /** Five blocks outward on every axis: an 11x11x11 acquisition volume. */
    private static final double ACQUISITION_RANGE = 5.0D;
    private static final double ORBIT_RADIUS = 2.90D;
    private static final double ORBIT_ANGULAR_SPEED = Math.PI / 160.0D;
    private static final int MAX_ORBITING_CUBES = 6; // Shared total for cubes and turrets.
    private static final double FULL_ROTATION = Math.PI * 2.0D;
    private static final double ORBIT_SLOT_ANGLE = FULL_ROTATION / MAX_ORBITING_CUBES;
    private static final double ORBITER_CLEARANCE = 0.04D;
    private static final int ORBIT_PATH_SAMPLES = 12;
    private static final int ACQUISITION_INTERVAL_TICKS = 5;
    private static final int COLLISION_REACQUIRE_COOLDOWN_TICKS = 20 * 5;
    /** Minimum empty space between the Orbit Cube AABB and its gravity-relative floor. */
    private static final double HOVER_CLEARANCE = 0.75D;
    private static final double HOVER_SCAN_DISTANCE = 3.0D;
    private static final float RING_FADE_IN_PER_TICK = 1.0F / 20.0F;
    private static final double BLOCK_COLLISION_EPSILON = 1.0E-4D;
    private static final double MAX_ORBIT_MOVE_PER_TICK = 0.24D;
    private static final double RIDER_QUERY_INFLATION = 1.50D;
    private static final double RIDER_BELOW_TOP_TOLERANCE = 0.28D;
    private static final double RIDER_ABOVE_TOP_TOLERANCE = 0.32D;
    /** A physically valid edge rider may have only a hair of top-face overlap. */
    private static final double RIDER_MIN_HORIZONTAL_OVERLAP = 0.001D;
    /** One-tick support hysteresis for the platform already carrying the player. */
    private static final double RIDER_ACTIVE_CAPTURE_MARGIN = 0.10D;
    private static final double RIDER_ACTIVE_PLATFORM_SCORE_BIAS = 1000.0D;
    private static final double RIDER_CROUCH_EDGE_OVERLAP = 0.05D;
    private static final double RIDER_STANDING_EDGE_OVERLAP = 0.001D;
    private static final double RIDER_OUTWARD_MOVEMENT_EPSILON = 1.0E-4D;
    /** Covers one complete maximum orbit step plus local crouch movement. */
    private static final double RIDER_CROUCH_CAPTURE_MARGIN =
            MAX_ORBIT_MOVE_PER_TICK + 0.25D;
    private static final double RIDER_JUMP_OFF_SPEED = 0.16D;
    private static final double RIDER_CONTACT_GAP = 0.001D;
    /** Seven blocks outward on every axis: a 15x15x15 owner/orbiter no-push volume. */
    private static final double ORBIT_OWNER_COLLISION_IGNORE_RANGE = 7.0D;

    private static final DataParameter<String> DATA_ORBITING_CUBE_UUIDS =
            EntityDataManager.defineId(OrbitCube.class, DataSerializers.STRING);

    private static final String NBT_ORBIT_OWNER = "GlacierOrbitOwner";
    private static final String NBT_ORBIT_COOLDOWN_UNTIL = "GlacierOrbitCooldownUntil";
    private static final String NBT_ORIGINAL_NO_GRAVITY = "GlacierOrbitOriginalNoGravity";
    private static final String NBT_ORIGINAL_NO_GRAVITY_STORED = "GlacierOrbitOriginalNoGravityStored";

    private final Map<UUID, Double> orbitPhaseOffsets = new LinkedHashMap<>();
    /** Persisted orbiter ownership survives world saves; this runtime map does not, so rebuild it once after load. */
    private boolean orbitOwnershipReconciled;
    private float ringVisibility = 1.0F;
    private float ringVisibilityOld = 1.0F;

    public OrbitCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        this.setNoGravity(true);
        ResourceLocation id = entityType.getRegistryName();
        if (id != null && "orbit_cube".equals(id.getPath())) {
            IcePickConfig.setFlag(this, IcePickConfig.ZERO_GRAVITY, true);
        }
    }

    /** Real Orbit Cubes are always active. */
    protected boolean isOrbitControllerActive() {
        return IcePickConfig.isZeroGravity(this);
    }

    /** The dedicated Orbit renderer uses Entity#yRot directly rather than the LivingRenderer body-yaw field. */
    public final boolean glacier$usesOrbitRendererYaw() {
        return isOrbitControllerActive();
    }

    /** Used by candidate filtering so active copied Orbit Cubes cannot orbit another controller and cannot be captured by one. */
    public static boolean isActiveOrbitControllerEntity(Entity entity) {
        return entity instanceof OrbitCube
                && ((OrbitCube)entity).isOrbitControllerActive();
    }

    /** True while an entity carries the main Orbit Cube ownership marker. */
    public static boolean isAuthoritativelyOwnedOrbitingEntity(Entity entity) {
        return entity != null
                && entity.isAlive()
                && entity.getPersistentData().hasUUID(NBT_ORBIT_OWNER);
    }

    public static boolean isOwnedOrbitingEntity(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }

        // The main server ownership marker is the fast path.
        if (isAuthoritativelyOwnedOrbitingEntity(entity)) {
            return true;
        }

        // Persistent entity data is not automatically synchronized to clients.
        if (entity.level == null) {
            return false;
        }
        AxisAlignedBB search = entity.getBoundingBox()
                .inflate(ORBIT_OWNER_COLLISION_IGNORE_RANGE);
        List<OrbitCube> controllers = entity.level.getEntitiesOfClass(
                OrbitCube.class,
                search,
                owner -> owner != entity
                        && owner.isAlive()
                        && owner.isOrbitControllerActive());
        for (OrbitCube owner : controllers) {
            if (owner.isOrbitCollisionSuppressedFor(entity)) {
                return true;
            }
        }
        return false;
    }

    /** Detaches an entity from a previous Orbit Cube before it becomes an active Orbit controller itself. */
    protected static void detachFromCurrentOrbitController(Entity entity) {
        if (entity == null || !(entity.level instanceof ServerWorld)) {
            return;
        }

        CompoundNBT data = entity.getPersistentData();
        if (!data.hasUUID(NBT_ORBIT_OWNER)) {
            return;
        }

        UUID ownerId = data.getUUID(NBT_ORBIT_OWNER);
        Entity ownerEntity = ((ServerWorld)entity.level).getEntity(ownerId);
        if (ownerEntity instanceof OrbitCube) {
            OrbitCube owner = (OrbitCube)ownerEntity;
            owner.releaseOrbiter(entity, false);
            owner.orbitPhaseOffsets.remove(entity.getUUID());
            owner.syncOrbitingCubeIds();
            return;
        }

        data.remove(NBT_ORBIT_OWNER);
        if (data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            entity.setNoGravity(data.getBoolean(NBT_ORIGINAL_NO_GRAVITY));
        }
        data.remove(NBT_ORIGINAL_NO_GRAVITY);
        data.remove(NBT_ORIGINAL_NO_GRAVITY_STORED);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ORBITING_CUBE_UUIDS, "");
    }

    @Override
    public void tick() {
        // Ring visibility is a visual property of the Orbit Cube model, not of its zero-gravity/orbiting functionality.
        updateRingVisibility();
        if (!isOrbitControllerActive()) {
            if (!this.level.isClientSide) releaseAllOrbitingCubes(false);
            this.setNoGravity(false);
            super.tick();
            return;
        }

        this.setNoGravity(true);
        super.tick();
        this.setNoGravity(true);
        this.fallDistance = 0.0F;

        if (this.level.isClientSide) {
            return;
        }

        boolean heldByPlayer = this.isPassenger() && this.getVehicle() instanceof PlayerEntity;
        boolean buoyancyActive = this instanceof CubeBuoyancyState
                && ((CubeBuoyancyState)this).glacier$isBuoyancyActiveThisTick();

        if (this.isFizzling() || (this.isPassenger() && !heldByPlayer)) {
            releaseAllOrbitingCubes(false);
            return;
        }

        if (!this.orbitOwnershipReconciled) {
            this.orbitOwnershipReconciled = true;
            reconcilePersistedOrbitOwnership();
        }

        // PortalMod carries picked-up cubes by making them passengers of the player.
        if (!heldByPlayer && !buoyancyActive) {
            maintainGroundRepulsion();
        }
        updateOrbitingCubes(heldByPlayer);

        if (this.tickCount % ACQUISITION_INTERVAL_TICKS == 0) {
            acquireNearbyCubes();
        }
    }

    /** Enforces a hard 0.75-block empty gap from the Orbit Cube's local floor, wall, or ceiling. */
    private void maintainGroundRepulsion() {
        Vector3d gravityDown = GravityModCompat.localToWorld(
                this, new Vector3d(0.0D, -1.0D, 0.0D));
        if (gravityDown.lengthSqr() < 0.000001D) {
            return;
        }
        gravityDown = gravityDown.normalize();

        AxisAlignedBB box = this.getBoundingBox();
        Vector3d center = box.getCenter();
        Vector3d rayEnd = center.add(gravityDown.scale(HOVER_SCAN_DISTANCE));
        RayTraceResult hit = this.level.clip(new RayTraceContext(
                center,
                rayEnd,
                RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE,
                this
        ));

        if (hit.getType() == RayTraceResult.Type.MISS) {
            return;
        }

        double halfExtent = Math.abs(gravityDown.x) * box.getXsize() * 0.5D
                + Math.abs(gravityDown.y) * box.getYsize() * 0.5D
                + Math.abs(gravityDown.z) * box.getZsize() * 0.5D;
        double currentCenterDistance = center.subtract(hit.getLocation())
                .dot(gravityDown.scale(-1.0D));
        double currentGap = currentCenterDistance - halfExtent;
        double requiredPush = HOVER_CLEARANCE - currentGap;

        // Repulsion only.
        if (requiredPush <= 0.0005D) {
            cancelMotionIntoSurface(gravityDown);
            return;
        }

        // The hover controller is a scripted correction, not ordinary cube physics. Gravity Mod
        // owns normal rigid-body movement, so Glacier deliberately does not pre-clip those moves;
        // however this explicit repulsion can be much larger than one normal physics step and
        // used to tunnel through a low ceiling once that bypass was introduced. Sweep ONLY this
        // scripted translation against Glacier's current oriented model body. This does not run
        // Glacier's general solver or alter Gravity Mod's velocity/impulses/rotation.
        double requestedPush = Math.min(requiredPush, MAX_ORBIT_MOVE_PER_TICK);
        Vector3d requestedMovement = gravityDown.scale(-requestedPush);
        Vector3d movement = ModelCubeCollisionResolver
                .clipScriptedModelMovementAgainstBlocks(this, requestedMovement);
        if (movement == null || movement.lengthSqr() <= 0.0005D * 0.0005D) {
            cancelMotionIntoSurface(gravityDown);
            return;
        }

        // This is a positional hover correction, not a launch impulse. Gravity Mod's
        // rigid-body move path writes the accepted translation back as linear velocity;
        // without restoring the incoming velocity, every hover correction injects upward
        // momentum into this zero-drag Cube and it climbs forever. Keep move() itself so
        // Orbit platform/rider carry hooks still observe the translation.
        Vector3d preservedVelocity = this.getDeltaMovement();
        this.move(MoverType.SELF, movement);
        this.setDeltaMovement(preservedVelocity);
        cancelMotionIntoSurface(gravityDown);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
    }

    private void cancelMotionIntoSurface(Vector3d gravityDown) {
        Vector3d velocity = this.getDeltaMovement();
        double towardSurface = velocity.dot(gravityDown);
        if (towardSurface > 0.0D) {
            velocity = velocity.subtract(gravityDown.scale(towardSurface));
            this.setDeltaMovement(velocity);
            ZeroGravityInertiaState.commit(this, velocity);
        }
    }

    private void updateRingVisibility() {
        this.ringVisibilityOld = this.ringVisibility;
        if (CubeDropperStateHelper.isInsideDropper(this)) {
            this.ringVisibility = 0.0F;
        } else {
            this.ringVisibility = Math.min(1.0F,
                    this.ringVisibility + RING_FADE_IN_PER_TICK);
        }
    }

    /** Client render alpha for the ring. */
    public float getRingVisibility(float partialTicks) {
        if (CubeDropperStateHelper.isInsideDropper(this)) {
            return 0.0F;
        }
        return MathHelper.lerp(partialTicks,
                this.ringVisibilityOld, this.ringVisibility);
    }

    /** Rebuilds the transient orbit slot map from persisted ownership markers after a world/chunk reload. */
    private void reconcilePersistedOrbitOwnership() {
        if (!(this.level instanceof ServerWorld)) return;

        ServerWorld serverWorld = (ServerWorld)this.level;
        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        if (physicalBounds != null
                && hasBlockingBlockCollision(this, physicalBounds.deflate(BLOCK_COLLISION_EPSILON))) {
            // If the controller was saved inside a wall, do not leave its old orbiters permanently owner-marked/no-gravity.
            releaseAllOrbitingCubes(true);
            return;
        }

        AxisAlignedBB search = this.getBoundingBox().inflate(ORBIT_OWNER_COLLISION_IGNORE_RANGE + 1.0D);
        List<Entity> persisted = serverWorld.getEntitiesOfClass(
                Entity.class,
                search,
                candidate -> candidate != this
                        && isSupportedOrbiter(candidate)
                        && isOwnedByThisCube(candidate));
        persisted.sort(Comparator.comparingDouble(entity ->
                entity.getBoundingBox().getCenter().distanceToSqr(this.getBoundingBox().getCenter())));

        Vector3d center = this.getBoundingBox().getCenter();
        for (Entity orbitable : persisted) {
            if (this.orbitPhaseOffsets.size() >= MAX_ORBITING_CUBES
                    || orbitable.isPassenger()
                    || isFizzlingOrbiter(orbitable)
                    || isDisabledOrbiter(orbitable)
                    || !canAcquire(orbitable, center)) {
                releaseOrbiter(orbitable, true);
                continue;
            }

            Double phaseOffset = findAvailableOrbitPhase(orbitable, center);
            if (phaseOffset == null) {
                releaseOrbiter(orbitable, true);
                continue;
            }
            beginOrbit(orbitable, phaseOffset);
        }
        syncOrbitingCubeIds();
    }

    private void acquireNearbyCubes() {
        AxisAlignedBB searchBox = this.getBoundingBox().inflate(ACQUISITION_RANGE);
        List<Entity> candidates = new ArrayList<>();
        candidates.addAll(this.level.getEntitiesOfClass(
                Cube.class,
                searchBox,
                cube -> cube != this && !isActiveOrbitControllerEntity(cube) && cube.isAlive()
        ));
        candidates.addAll(this.level.getEntitiesOfClass(
                TurretEntity.class,
                searchBox,
                turret -> turret.isAlive()
        ));

        Vector3d center = this.getBoundingBox().getCenter();
        candidates.sort(Comparator.comparingDouble(
                entity -> entity.getBoundingBox().getCenter().distanceToSqr(center)));

        for (Entity orbitable : candidates) {
            boolean ownedByThisCube = isOwnedByThisCube(orbitable);

            // The six slots are shared by cubes and turrets.
            if (this.orbitPhaseOffsets.size() >= MAX_ORBITING_CUBES) {
                if (ownedByThisCube && !this.orbitPhaseOffsets.containsKey(orbitable.getUUID())) {
                    releaseOrbiter(orbitable, false);
                }
                continue;
            }

            if (!canAcquire(orbitable, center)) {
                continue;
            }

            Double phaseOffset = findAvailableOrbitPhase(orbitable, center);
            if (phaseOffset == null) {
                continue;
            }

            beginOrbit(orbitable, phaseOffset);
        }
    }

    private boolean canAcquire(Entity orbitable, Vector3d orbitCenter) {
        if (!isSupportedOrbiter(orbitable)
                || orbitable.isPassenger()
                || isFizzlingOrbiter(orbitable)
                || isDisabledOrbiter(orbitable)
                || this.orbitPhaseOffsets.containsKey(orbitable.getUUID())) {
            return false;
        }

        CompoundNBT data = orbitable.getPersistentData();
        long now = this.level.getGameTime();
        if (data.getLong(NBT_ORBIT_COOLDOWN_UNTIL) > now) {
            return false;
        }

        if (data.hasUUID(NBT_ORBIT_OWNER)) {
            UUID ownerId = data.getUUID(NBT_ORBIT_OWNER);
            if (!this.getUUID().equals(ownerId)) {
                Entity owner = this.level instanceof ServerWorld
                        ? ((ServerWorld)this.level).getEntity(ownerId)
                        : null;
                if (isActiveOrbitControllerEntity(owner) && owner.isAlive()) {
                    return false;
                }

                clearStaleOrbitState(orbitable);
            }
        }

        Vector3d entityCenter = orbitable.getBoundingBox().getCenter();
        Vector3d difference = entityCenter.subtract(orbitCenter);
        if (Math.abs(difference.x) > ACQUISITION_RANGE
                || Math.abs(difference.y) > ACQUISITION_RANGE
                || Math.abs(difference.z) > ACQUISITION_RANGE) {
            return false;
        }

        if (!hasClearBlockPath(orbitCenter, entityCenter, this)) {
            return false;
        }

        // A center ray alone can slip through unusual partial-block geometry.
        Vector3d towardOrbitCube = orbitCenter.subtract(entityCenter);
        AxisAlignedBB acquisitionSweep = orbitable.getBoundingBox()
                .expandTowards(towardOrbitCube)
                .deflate(BLOCK_COLLISION_EPSILON);
        return !hasBlockingBlockCollision(orbitable, acquisitionSweep);
    }

    private boolean isSupportedOrbiter(Entity entity) {
        return (entity instanceof Cube && !isActiveOrbitControllerEntity(entity))
                || entity instanceof TurretEntity;
    }

    private boolean isFizzlingOrbiter(Entity entity) {
        return entity instanceof TestElementEntity
                && ((TestElementEntity)entity).isFizzling();
    }

    private boolean isDisabledOrbiter(Entity entity) {
        return CubeLockdown.isDisabledElement(entity);
    }

    private boolean isOwnedByThisCube(Entity entity) {
        CompoundNBT data = entity.getPersistentData();
        return data.hasUUID(NBT_ORBIT_OWNER)
                && this.getUUID().equals(data.getUUID(NBT_ORBIT_OWNER));
    }

    /** Cancel only the Orbit Cube / owned-orbiter push pair while the orbiter remains inside the seven-block-per-axis safety volume. */
    public static boolean shouldIgnoreOwnerOrbiterCollision(Entity first, Entity second) {
        OrbitCube owner;
        Entity possibleOrbiter;

        if (isActiveOrbitControllerEntity(first)) {
            owner = (OrbitCube)first;
            possibleOrbiter = second;
        } else if (isActiveOrbitControllerEntity(second)) {
            owner = (OrbitCube)second;
            possibleOrbiter = first;
        } else {
            return false;
        }

        return possibleOrbiter != owner
                && owner.isSupportedOrbiter(possibleOrbiter)
                && owner.isOrbitCollisionSuppressedFor(possibleOrbiter);
    }

    private boolean isOrbitCollisionSuppressedFor(Entity orbiter) {
        if (!orbiter.isAlive()) {
            return false;
        }

        Vector3d difference = orbiter.getBoundingBox().getCenter()
                .subtract(this.getBoundingBox().getCenter());
        if (Math.abs(difference.x) > ORBIT_OWNER_COLLISION_IGNORE_RANGE
                || Math.abs(difference.y) > ORBIT_OWNER_COLLISION_IGNORE_RANGE
                || Math.abs(difference.z) > ORBIT_OWNER_COLLISION_IGNORE_RANGE) {
            return false;
        }

        UUID orbiterId = orbiter.getUUID();
        if (this.orbitPhaseOffsets.containsKey(orbiterId) || isOwnedByThisCube(orbiter)) {
            return true;
        }

        // The synced UUID list gives the client the same no-push relationship as the main server without changing the network protocol.
        String syncedIds = this.entityData.get(DATA_ORBITING_CUBE_UUIDS);
        return !(syncedIds == null || syncedIds.isEmpty())
                && ("," + syncedIds + ",").contains("," + orbiterId + ",");
    }

    private void syncOrbitingCubeIds() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }

        StringBuilder builder = new StringBuilder();
        for (UUID id : this.orbitPhaseOffsets.keySet()) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(id);
        }
        String next = builder.toString();
        // EntityDataManager#set marks the parameter dirty even when unchanged in this
        // PortalMod/Forge version. Publishing it every Orbit tick sends redundant
        // tracking packets to all nearby multiplayer clients. Only sync membership edits.
        if (!next.equals(this.entityData.get(DATA_ORBITING_CUBE_UUIDS))) {
            this.entityData.set(DATA_ORBITING_CUBE_UUIDS, next);
        }
    }

    private void beginOrbit(Entity orbitable, double phaseOffset) {
        // Adhesion Gel anchors a released Cube by temporarily setting noGravity.
        if (orbitable instanceof Cube) {
            CubeAdhesionGelHandler.releaseForExternalControl((Cube)orbitable);
        }

        CompoundNBT data = orbitable.getPersistentData();
        if (!data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            data.putBoolean(NBT_ORIGINAL_NO_GRAVITY, orbitable.isNoGravity());
            data.putBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED, true);
        }
        data.putUUID(NBT_ORBIT_OWNER, this.getUUID());

        GravityModCompat.copyDirection(this, orbitable, true);
        orbitable.setNoGravity(true);
        orbitable.setDeltaMovement(Vector3d.ZERO);
        if (orbitable instanceof Cube) {
            ZeroGravityInertiaState.clear((Cube)orbitable);
        }
        orbitable.fallDistance = 0.0F;
        orbitable.hasImpulse = true;
        if (orbitable instanceof TurretEntity) {
            // An orbiting turret is airborne but remains operational.
            orbitable.setOnGround(false);
        }
        this.orbitPhaseOffsets.put(orbitable.getUUID(), phaseOffset);
        syncOrbitingCubeIds();
    }

    /** Selects one of six evenly spaced orbit slots. */
    private Double findAvailableOrbitPhase(Entity candidate, Vector3d orbitCenter) {
        if (this.orbitPhaseOffsets.size() >= MAX_ORBITING_CUBES) {
            return null;
        }

        double baseAngle = this.level.getGameTime() * ORBIT_ANGULAR_SPEED;
        double preferredPhase = normalizeAngle(calculatePhaseOffset(candidate));
        List<Double> slots = new ArrayList<>(MAX_ORBITING_CUBES);
        for (int slot = 0; slot < MAX_ORBITING_CUBES; slot++) {
            slots.add(slot * ORBIT_SLOT_ANGLE);
        }
        slots.sort(Comparator.comparingDouble(phase -> angularDistance(phase, preferredPhase)));

        for (double phaseOffset : slots) {
            if (isOrbitSlotSafe(candidate, phaseOffset, orbitCenter, baseAngle)) {
                return phaseOffset;
            }
        }
        return null;
    }

    private boolean isOrbitSlotSafe(Entity candidate, double phaseOffset,
                                    Vector3d orbitCenter, double baseAngle) {
        AxisAlignedBB candidateStart = candidate.getBoundingBox();
        Vector3d candidateTargetCenter = getOrbitTargetCenter(candidate, phaseOffset, orbitCenter, baseAngle);
        AxisAlignedBB candidateTarget = moveBoxCenter(candidateStart, candidateTargetCenter);
        Vector3d candidateMovement = candidateTargetCenter.subtract(candidateStart.getCenter());
        AxisAlignedBB candidateSweep = candidateStart
                .expandTowards(candidateMovement)
                .deflate(BLOCK_COLLISION_EPSILON);

        if (hasBlockingBlockCollision(candidate, candidateSweep)) {
            return false;
        }

        if (!(this.level instanceof ServerWorld)) {
            return true;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        for (Map.Entry<UUID, Double> entry : this.orbitPhaseOffsets.entrySet()) {
            Entity existing = serverWorld.getEntity(entry.getKey());
            if (!isSupportedOrbiter(existing) || existing == candidate) {
                continue;
            }

            AxisAlignedBB existingStart = existing.getBoundingBox();
            Vector3d existingTargetCenter = getOrbitTargetCenter(
                    existing, entry.getValue(), orbitCenter, baseAngle
            );
            AxisAlignedBB existingTarget = moveBoxCenter(existingStart, existingTargetCenter);

            if (boxesOverlap(candidateStart, existingStart)
                    || boxesOverlap(candidateTarget, existingTarget)
                    || orbitPathsOverlap(candidateStart, candidateTarget, existingStart, existingTarget)) {
                return false;
            }
        }

        return true;
    }

    private boolean orbitPathsOverlap(AxisAlignedBB candidateStart, AxisAlignedBB candidateTarget,
                                      AxisAlignedBB existingStart, AxisAlignedBB existingTarget) {
        Vector3d candidateMovement = candidateTarget.getCenter().subtract(candidateStart.getCenter());
        Vector3d existingMovement = existingTarget.getCenter().subtract(existingStart.getCenter());

        for (int sample = 0; sample <= ORBIT_PATH_SAMPLES; sample++) {
            double progress = sample / (double)ORBIT_PATH_SAMPLES;
            AxisAlignedBB candidateSample = candidateStart.move(candidateMovement.scale(progress));
            AxisAlignedBB existingSample = existingStart.move(existingMovement.scale(progress));
            if (boxesOverlap(candidateSample, existingSample)) {
                return true;
            }
        }
        return false;
    }

    private boolean boxesOverlap(AxisAlignedBB first, AxisAlignedBB second) {
        return first.inflate(ORBITER_CLEARANCE).intersects(second);
    }

    private AxisAlignedBB moveBoxCenter(AxisAlignedBB box, Vector3d targetCenter) {
        return box.move(targetCenter.subtract(box.getCenter()));
    }

    private Vector3d getOrbitTargetCenter(Entity orbitable, double phaseOffset,
                                          Vector3d orbitCenter, double baseAngle) {
        double angle = baseAngle + phaseOffset;
        // Orbiting is planar. Vertical sine bobbing was repeatedly changing the
        // supporting platform's height and destabilising crouched rider correction.
        Vector3d localOffset = new Vector3d(
                Math.cos(angle) * ORBIT_RADIUS,
                0.0D,
                Math.sin(angle) * ORBIT_RADIUS
        );
        return orbitCenter.add(GravityModCompat.localToWorld(this, localOffset));
    }

    private double normalizeAngle(double angle) {
        double normalized = angle % FULL_ROTATION;
        return normalized < 0.0D ? normalized + FULL_ROTATION : normalized;
    }

    private double angularDistance(double first, double second) {
        double difference = Math.abs(normalizeAngle(first) - normalizeAngle(second));
        return Math.min(difference, FULL_ROTATION - difference);
    }

    private void updateOrbitingCubes(boolean orbitOwnerHeld) {
        if (!(this.level instanceof ServerWorld) || this.orbitPhaseOffsets.isEmpty()) {
            return;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        List<Entity> orbiters = new ArrayList<>();
        Iterator<Map.Entry<UUID, Double>> iterator = this.orbitPhaseOffsets.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, Double> entry = iterator.next();
            Entity orbitable = serverWorld.getEntity(entry.getKey());
            if (!isSupportedOrbiter(orbitable)) {
                if (orbitable != null && isOwnedByThisCube(orbitable)) {
                    releaseOrbiter(orbitable, false);
                }
                iterator.remove();
                continue;
            }

            CompoundNBT data = orbitable.getPersistentData();
            if (!data.hasUUID(NBT_ORBIT_OWNER)
                    || !this.getUUID().equals(data.getUUID(NBT_ORBIT_OWNER))) {
                iterator.remove();
                continue;
            }

            if (!orbitable.isAlive() || orbitable.isPassenger()
                    || isFizzlingOrbiter(orbitable)
                    || isDisabledOrbiter(orbitable)) {
                // Disabled cubes are fixed chamber props.
                releaseOrbiter(orbitable, false);
                iterator.remove();
                continue;
            }

            if (orbiters.size() >= MAX_ORBITING_CUBES) {
                releaseOrbiter(orbitable, false);
                iterator.remove();
                continue;
            }

            orbiters.add(orbitable);
        }

        syncOrbitingCubeIds();
        if (orbiters.isEmpty()) {
            return;
        }

        Vector3d orbitCenter = this.getBoundingBox().getCenter();
        double baseAngle = this.level.getGameTime() * ORBIT_ANGULAR_SPEED;

        // Copy the owner's gravity frame before calculating target boxes.
        for (Entity orbitable : orbiters) {
            GravityModCompat.copyDirection(this, orbitable, true);
        }

        List<Cube> cubePlatforms = new ArrayList<>();
        for (Entity orbitable : orbiters) {
            if (orbitable instanceof Cube
                    && !CubeLockdown.hasNoEntityCollision(orbitable)) {
                cubePlatforms.add((Cube)orbitable);
            }
        }

        // Only cubes are rideable platforms.
        Map<UUID, List<PlayerEntity>> ridersByPlatform = assignStandingPlayers(this.level, cubePlatforms);

        for (Entity orbitable : orbiters) {
            Double phaseOffset = this.orbitPhaseOffsets.get(orbitable.getUUID());
            if (phaseOffset == null) {
                phaseOffset = calculatePhaseOffset(orbitable);
                this.orbitPhaseOffsets.put(orbitable.getUUID(), phaseOffset);
            }

            Vector3d targetCenter = getOrbitTargetCenter(
                    orbitable, phaseOffset, orbitCenter, baseAngle);

            List<PlayerEntity> assignedRiders = java.util.Collections.emptyList();
            if (orbitable instanceof Cube) {
                List<PlayerEntity> tracked = ridersByPlatform.get(orbitable.getUUID());
                if (tracked != null) {
                    assignedRiders = tracked;
                }
            }

            if (!moveOrbitingEntity(orbitable, targetCenter, orbitOwnerHeld, assignedRiders)) {
                releaseOrbiter(orbitable, true);
                this.orbitPhaseOffsets.remove(orbitable.getUUID());
            }
        }
        syncOrbitingCubeIds();
    }

    private double calculatePhaseOffset(Entity orbitable) {
        Vector3d orbitCenter = this.getBoundingBox().getCenter();
        Vector3d worldOffset = orbitable.getBoundingBox().getCenter().subtract(orbitCenter);
        Vector3d localOffset = GravityModCompat.worldToLocal(this, worldOffset);
        double angle = Math.atan2(localOffset.z, localOffset.x);
        return angle - this.level.getGameTime() * ORBIT_ANGULAR_SPEED;
    }

    private boolean moveOrbitingEntity(Entity orbitable, Vector3d targetCenter,
                                       boolean orbitOwnerHeld,
                                       List<PlayerEntity> assignedRiders) {
        // GravityAPI may pivot the entity and replace its gravity-adjusted AABB.
        GravityModCompat.copyDirection(this, orbitable, true);
        Vector3d currentCenter = orbitable.getBoundingBox().getCenter();
        Vector3d movement = targetCenter.subtract(currentCenter);

        if (movement.lengthSqr() > 16.0D) {
            return false;
        }

        double movementLengthSqr = movement.lengthSqr();
        if (!orbitOwnerHeld && movementLengthSqr > MAX_ORBIT_MOVE_PER_TICK * MAX_ORBIT_MOVE_PER_TICK) {
            movement = movement.normalize().scale(MAX_ORBIT_MOVE_PER_TICK);
        }

        AxisAlignedBB sweptBox = orbitable.getBoundingBox()
                .expandTowards(movement)
                .deflate(BLOCK_COLLISION_EPSILON);
        if (hasBlockingBlockCollision(orbitable, sweptBox)) {
            return false;
        }

        Cube cubePlatform = orbitable instanceof Cube ? (Cube)orbitable : null;
        if (cubePlatform != null) {
            // Native Orbit Cube and IcePick ORBITABLE controllers deliberately share this exact
            // rider-carry implementation. Do not create a second tagged-platform carry solver.
            return moveRideablePlatform(cubePlatform, movement, assignedRiders);
        }

        orbitable.setNoGravity(true);
        orbitable.setDeltaMovement(Vector3d.ZERO);
        orbitable.fallDistance = 0.0F;
        if (orbitable instanceof TurretEntity) {
            orbitable.setOnGround(false);
        }
        orbitable.setPos(
                orbitable.getX() + movement.x,
                orbitable.getY() + movement.y,
                orbitable.getZ() + movement.z
        );
        orbitable.setDeltaMovement(Vector3d.ZERO);
        orbitable.fallDistance = 0.0F;
        orbitable.hasImpulse = true;
        return true;
    }

    /**
     * Moves an externally controlled rideable cube with the exact same rider support/carry path
     * used by a real Orbit Cube. IcePick ORBITABLE controllers call this rather than maintaining
     * a parallel approximation that can bob/push riders off.
     */
    public static Map<UUID, List<PlayerEntity>> assignExternalOrbitRiders(World level, List<Cube> platforms) {
        if (level == null || platforms == null || platforms.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        return assignStandingPlayers(level, platforms);
    }

    public static boolean moveExternalOrbitPlatform(Cube platform, Vector3d movement) {
        if (platform == null || platform.level == null) return false;
        Map<UUID, List<PlayerEntity>> assigned = assignExternalOrbitRiders(
                platform.level, java.util.Collections.singletonList(platform));
        List<PlayerEntity> riders = assigned.get(platform.getUUID());
        return moveExternalOrbitPlatform(platform, movement,
                riders == null ? java.util.Collections.emptyList() : riders);
    }

    public static boolean moveExternalOrbitPlatform(Cube platform, Vector3d movement,
                                                    List<PlayerEntity> assignedRiders) {
        if (platform == null || movement == null || platform.level == null
                || !platform.isAlive() || platform.isPassenger()
                || CubeLockdown.hasNoEntityCollision(platform)) {
            return false;
        }
        return moveRideablePlatform(platform, movement,
                assignedRiders == null ? java.util.Collections.emptyList() : assignedRiders);
    }

    /** Shared native Orbit-Cube platform movement, including its rider support contract. */
    private static boolean moveRideablePlatform(Cube platform, Vector3d movement,
                                                 List<PlayerEntity> assignedRiders) {
        List<OrbitRiderCarry> riderCarries = calculateRiderCarries(
                assignedRiders == null ? java.util.Collections.emptyList() : assignedRiders,
                movement, platform);
        if (riderCarries == null) return false;

        platform.setNoGravity(true);
        platform.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(platform);
        platform.fallDistance = 0.0F;

        // Native ordering: riders occupy their collision-clipped future positions first, then the
        // platform enters the matching location, then support/velocity/network state is finalized.
        positionStandingPlayers(riderCarries);
        platform.setPos(
                platform.getX() + movement.x,
                platform.getY() + movement.y,
                platform.getZ() + movement.z);
        platform.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(platform);
        platform.fallDistance = 0.0F;
        platform.hasImpulse = true;
        finishStandingPlayerCarries(riderCarries, platform);
        return true;
    }

    /** Selects exactly one orbiting platform for every supported player before any cube is moved. */
    private static Map<UUID, List<PlayerEntity>> assignStandingPlayers(World level, List<Cube> cubes) {
        Map<UUID, RiderPlatformCandidate> bestByPlayer = new LinkedHashMap<>();

        for (Cube cube : cubes) {
            AxisAlignedBB cubeBox = cube.getBoundingBox();
            AxisAlignedBB riderSearch = cubeBox.inflate(RIDER_QUERY_INFLATION);

            List<PlayerEntity> nearbyPlayers = level.getEntitiesOfClass(
                    PlayerEntity.class,
                    riderSearch,
                    player -> player.isAlive() && !player.isSpectator() && !player.isPassenger()
            );

            for (PlayerEntity player : nearbyPlayers) {
                // Rider support must be measured in the rider's gravity frame.
                Vector3d upAxis = getLocalUpAxis(player);
                Vector3d rightAxis = normalizedAxis(
                        GravityModCompat.localToWorld(
                                player, new Vector3d(1.0D, 0.0D, 0.0D)),
                        new Vector3d(1.0D, 0.0D, 0.0D));
                Vector3d forwardAxis = normalizedAxis(
                        GravityModCompat.localToWorld(
                                player, new Vector3d(0.0D, 0.0D, 1.0D)),
                        new Vector3d(0.0D, 0.0D, 1.0D));

                double score = getRiderSupportScore(
                        player, cube, cubeBox,
                        upAxis, rightAxis, forwardAxis);
                if (!Double.isFinite(score)) {
                    continue;
                }

                RiderPlatformCandidate current = bestByPlayer.get(player.getUUID());
                if (current == null || score < current.score) {
                    bestByPlayer.put(player.getUUID(),
                            new RiderPlatformCandidate(player, cube, score));
                }
            }
        }

        Map<UUID, List<PlayerEntity>> ridersByPlatform = new LinkedHashMap<>();
        for (RiderPlatformCandidate candidate : bestByPlayer.values()) {
            ridersByPlatform
                    .computeIfAbsent(candidate.platform.getUUID(), ignored -> new ArrayList<>())
                    .add(candidate.player);
        }
        return ridersByPlatform;
    }

    private static double getRiderSupportScore(PlayerEntity player, Cube cube,
                                        AxisAlignedBB cubeBox, Vector3d upAxis,
                                        Vector3d rightAxis, Vector3d forwardAxis) {
        if (CubeLockdown.hasNoEntityCollision(cube)) {
            OrbitRiderSupportTracker.clear(player);
            return Double.POSITIVE_INFINITY;
        }

        AxisAlignedBB playerBox = player.getBoundingBox();
        double cubeTop = maximumProjection(cubeBox, upAxis);
        double playerBottom = minimumProjection(playerBox, upAxis);
        double standingGap = playerBottom - cubeTop;
        if (standingGap < -RIDER_BELOW_TOP_TOLERANCE
                || standingGap > RIDER_ABOVE_TOP_TOLERANCE) {
            return Double.POSITIVE_INFINITY;
        }

        double rightOverlap = projectionOverlap(cubeBox, playerBox, rightAxis);
        double forwardOverlap = projectionOverlap(cubeBox, playerBox, forwardAxis);

        // Vanilla checks sneak edges against static block collision before the orbiting entity performs its own movement.
        boolean alreadySupported = OrbitRiderSupportTracker.isSupportedBy(player, cube);
        boolean edgeProtected = OrbitRiderSupportTracker.shouldProtectEdgeBy(player, cube)
                && alreadySupported;
        double minimumOverlap = edgeProtected
                ? -RIDER_CROUCH_CAPTURE_MARGIN
                : (alreadySupported
                ? -RIDER_ACTIVE_CAPTURE_MARGIN
                : RIDER_MIN_HORIZONTAL_OVERLAP);
        if (rightOverlap < minimumOverlap || forwardOverlap < minimumOverlap) {
            return Double.POSITIVE_INFINITY;
        }

        Vector3d localVelocity = GravityModCompat.worldToLocal(
                player, player.getDeltaMovement());
        if (localVelocity.y > RIDER_JUMP_OFF_SPEED) {
            return Double.POSITIVE_INFINITY;
        }

        // Top-face distance is dominant.
        Vector3d centerOffset = playerBox.getCenter().subtract(cubeBox.getCenter());
        double rightDistance = centerOffset.dot(rightAxis);
        double forwardDistance = centerOffset.dot(forwardAxis);
        double score = Math.abs(standingGap) * 100.0D
                + rightDistance * rightDistance
                + forwardDistance * forwardDistance;

        // Keep the currently authorized platform through edge/corner direction changes.
        if (alreadySupported) {
            score -= RIDER_ACTIVE_PLATFORM_SCORE_BIAS;
        }
        return score;
    }

    private static final class RiderPlatformCandidate {
        private final PlayerEntity player;
        private final Cube platform;
        private final double score;

        private RiderPlatformCandidate(PlayerEntity player, Cube platform, double score) {
            this.player = player;
            this.platform = platform;
            this.score = score;
        }
    }

    /** Calculates one collision-clipped destination per rider. */
    private static List<OrbitRiderCarry> calculateRiderCarries(List<PlayerEntity> players,
                                                        Vector3d platformMovement,
                                                        Cube platform) {
        List<OrbitRiderCarry> carries = new ArrayList<>(players.size());
        if (players.isEmpty()) {
            return carries;
        }

        AxisAlignedBB futurePlatformBox = platform.getBoundingBox().move(platformMovement);

        for (PlayerEntity player : players) {
            Vector3d localUp = getLocalUpAxis(player);
            Vector3d localRight = normalizedAxis(
                    GravityModCompat.localToWorld(
                            player, new Vector3d(1.0D, 0.0D, 0.0D)),
                    new Vector3d(1.0D, 0.0D, 0.0D));
            Vector3d localForward = normalizedAxis(
                    GravityModCompat.localToWorld(
                            player, new Vector3d(0.0D, 0.0D, 1.0D)),
                    new Vector3d(0.0D, 0.0D, 1.0D));

            double futurePlatformTop = maximumProjection(futurePlatformBox, localUp);
            AxisAlignedBB translatedPlayerBox = player.getBoundingBox().move(platformMovement);
            double translatedPlayerBottom = minimumProjection(translatedPlayerBox, localUp);
            double supportCorrection = futurePlatformTop + RIDER_CONTACT_GAP - translatedPlayerBottom;
            Vector3d totalMovement = platformMovement.add(localUp.scale(supportCorrection));

            Vector3d localVelocity = GravityModCompat.worldToLocal(
                    player, player.getDeltaMovement());
            boolean crouching = OrbitRiderSupportTracker.isCrouchRequestedBy(
                    player, platform);
            boolean edgeProtected = OrbitRiderSupportTracker.shouldProtectEdgeBy(
                    player, platform);

            // Crouching keeps the normal 0.05-block safe strip.
            if (edgeProtected) {
                double requiredOverlap = crouching
                        ? RIDER_CROUCH_EDGE_OVERLAP
                        : RIDER_STANDING_EDGE_OVERLAP;
                totalMovement = clampRiderToPlatformEdge(
                        player, futurePlatformBox, totalMovement,
                        localRight, localForward, requiredOverlap,
                        localVelocity, false);
            } else if (OrbitRiderSupportTracker.isSupportedBy(player, platform)) {
                totalMovement = clampRiderToPlatformEdge(
                        player, futurePlatformBox, totalMovement,
                        localRight, localForward, RIDER_STANDING_EDGE_OVERLAP,
                        localVelocity, true);
            }

            // Clip the rider against real world collision instead of treating a player touching a wall as a reason to release the orbiting cube.
            OrbitRiderSupportTracker.markSupported(player, platform);
            Vector3d clippedMovement;
            OrbitRiderCarryCollisionContext.enter(player, platform);
            try {
                if (GravityModCompat.isNonDownGravity(player)) {
                    // Forced rider carry is calculated outside Entity#move.
                    GravityModCompat.setBackedOffMoveDelta(player, totalMovement);
                    try {
                        clippedMovement = ((EntityCollisionInvoker)player)
                                .glacier$clipMovementAgainstCollisions(totalMovement);
                    } finally {
                        GravityModCompat.clearBackedOffMoveDelta(player);
                    }
                } else {
                    clippedMovement = ((EntityCollisionInvoker)player)
                            .glacier$clipMovementAgainstCollisions(totalMovement);
                }
            } finally {
                OrbitRiderCarryCollisionContext.exit(player, platform);
            }
            if (!isFiniteMovement(clippedMovement)) {
                clippedMovement = Vector3d.ZERO;
            }

            // Rider collision must never eject or destroy the orbiting cube.

            carries.add(new OrbitRiderCarry(
                    player, player.position().add(clippedMovement)));
        }

        return carries;
    }


    private static boolean isFiniteMovement(Vector3d movement) {
        return movement != null
                && Double.isFinite(movement.x)
                && Double.isFinite(movement.y)
                && Double.isFinite(movement.z);
    }

    private static Vector3d clampRiderToPlatformEdge(PlayerEntity player,
                                               AxisAlignedBB futurePlatformBox,
                                               Vector3d totalMovement,
                                               Vector3d rightAxis,
                                               Vector3d forwardAxis,
                                               double requiredOverlap,
                                               Vector3d localVelocity,
                                               boolean allowIntentionalDeparture) {
        AxisAlignedBB targetPlayerBox = player.getBoundingBox().move(totalMovement);
        Vector3d correction = edgeCorrection(
                futurePlatformBox, targetPlayerBox, rightAxis,
                requiredOverlap, localVelocity.x, allowIntentionalDeparture);
        targetPlayerBox = targetPlayerBox.move(correction);
        correction = correction.add(edgeCorrection(
                futurePlatformBox, targetPlayerBox, forwardAxis,
                requiredOverlap, localVelocity.z, allowIntentionalDeparture));
        return totalMovement.add(correction);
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
                        && localVelocityComponent > RIDER_OUTWARD_MOVEMENT_EPSILON)
                || (centerOffset < -maximumCenterOffset
                        && localVelocityComponent < -RIDER_OUTWARD_MOVEMENT_EPSILON))) {
            return Vector3d.ZERO;
        }

        double clampedOffset = Math.max(-maximumCenterOffset,
                Math.min(maximumCenterOffset, centerOffset));
        return axis.scale(clampedOffset - centerOffset);
    }

    private static void positionStandingPlayers(List<OrbitRiderCarry> carries) {
        for (OrbitRiderCarry carry : carries) {
            PlayerEntity player = carry.player;
            if (!player.isAlive() || player.isPassenger()) {
                continue;
            }
            player.setPos(carry.targetPosition.x, carry.targetPosition.y, carry.targetPosition.z);
        }
    }

    private static void finishStandingPlayerCarries(List<OrbitRiderCarry> carries, Cube platform) {
        for (OrbitRiderCarry carry : carries) {
            PlayerEntity player = carry.player;
            if (!player.isAlive() || player.isPassenger()) {
                continue;
            }

            // The platform now occupies its matching future position.
            Vector3d localVelocity = GravityModCompat.worldToLocal(
                    player, player.getDeltaMovement());
            localVelocity = new Vector3d(localVelocity.x, 0.0D, localVelocity.z);
            if (OrbitRiderSupportTracker.shouldProtectEdgeBy(player, platform)) {
                double requiredOverlap = OrbitRiderSupportTracker
                        .isCrouchRequestedBy(player, platform)
                        ? RIDER_CROUCH_EDGE_OVERLAP
                        : RIDER_STANDING_EDGE_OVERLAP;
                localVelocity = stopOutwardEdgeVelocity(
                        player, platform, localVelocity, requiredOverlap);
            }
            player.setDeltaMovement(GravityModCompat.localToWorld(player, localVelocity));

            player.fallDistance = 0.0F;
            player.setOnGround(true);
            player.hasImpulse = true;
            OrbitRiderSupportTracker.markSupported(player, platform);

            if (player instanceof ServerPlayerEntity) {
                GlacierNetwork.sendOrbitRiderMove(
                        (ServerPlayerEntity)player,
                        platform,
                        player.position(),
                        player.getDeltaMovement());
            }
        }
    }



    /** Removes only the velocity component that points farther off an edge while the rider is physically crouching there. */
    private static Vector3d stopOutwardEdgeVelocity(PlayerEntity player,
                                             Cube platform,
                                             Vector3d localVelocity,
                                             double requiredOverlap) {
        Vector3d rightAxis = normalizedAxis(
                GravityModCompat.localToWorld(
                        player, new Vector3d(1.0D, 0.0D, 0.0D)),
                new Vector3d(1.0D, 0.0D, 0.0D));
        Vector3d forwardAxis = normalizedAxis(
                GravityModCompat.localToWorld(
                        player, new Vector3d(0.0D, 0.0D, 1.0D)),
                new Vector3d(0.0D, 0.0D, 1.0D));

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

    private static final class OrbitRiderCarry {
        private final PlayerEntity player;
        private final Vector3d targetPosition;

        private OrbitRiderCarry(PlayerEntity player, Vector3d targetPosition) {
            this.player = player;
            this.targetPosition = targetPosition;
        }
    }


    private static Vector3d normalizedAxis(Vector3d axis, Vector3d fallback) {
        return axis == null || axis.lengthSqr() < 0.000001D
                ? fallback
                : axis.normalize();
    }

    private static Vector3d getLocalUpAxis(Entity entity) {
        Vector3d localUp = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, 1.0D, 0.0D));
        return localUp.lengthSqr() < 0.000001D
                ? new Vector3d(0.0D, 1.0D, 0.0D)
                : localUp.normalize();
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

    private static double projectionOverlap(AxisAlignedBB first, AxisAlignedBB second, Vector3d axis) {
        return Math.min(maximumProjection(first, axis), maximumProjection(second, axis))
                - Math.max(minimumProjection(first, axis), minimumProjection(second, axis));
    }

    private boolean hasBlockingBlockCollision(Entity entity, AxisAlignedBB box) {
        return this.level.getBlockCollisions(entity, box, (state, pos) -> true)
                .findAny()
                .isPresent();
    }

    private boolean hasClearBlockPath(Vector3d from, Vector3d to, Entity context) {
        if (from.distanceToSqr(to) < 0.000001D) {
            return true;
        }
        RayTraceResult hit = this.level.clip(new RayTraceContext(
                from,
                to,
                RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE,
                context
        ));
        return hit.getType() == RayTraceResult.Type.MISS;
    }

    /** Releases every currently controlled cube/turret when a copied Orbit Cube resets or changes disguise. */
    protected final void deactivateOrbitController() {
        if (!this.level.isClientSide) {
            releaseAllOrbitingCubes(false);
        } else {
            this.orbitPhaseOffsets.clear();
        }
        syncOrbitingCubeIds();
    }

    protected final void releaseAllOrbitingCubes(boolean collisionCooldown) {
        if (!(this.level instanceof ServerWorld)) {
            this.orbitPhaseOffsets.clear();
            return;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        Map<UUID, Entity> controlledOrbiters = new LinkedHashMap<>();

        // Normal tracked entries.
        for (UUID id : new ArrayList<>(this.orbitPhaseOffsets.keySet())) {
            Entity entity = serverWorld.getEntity(id);
            if (isSupportedOrbiter(entity)) {
                controlledOrbiters.put(id, entity);
            }
        }

        // Defensive ownership sweep.
        AxisAlignedBB releaseSearch = this.getBoundingBox()
                .inflate(ORBIT_OWNER_COLLISION_IGNORE_RANGE + 1.0D);
        for (Entity entity : serverWorld.getEntitiesOfClass(
                Entity.class,
                releaseSearch,
                candidate -> isSupportedOrbiter(candidate)
                        && isOwnedByThisCube(candidate))) {
            controlledOrbiters.put(entity.getUUID(), entity);
        }

        for (Entity entity : controlledOrbiters.values()) {
            releaseOrbiter(entity, collisionCooldown);
        }
        this.orbitPhaseOffsets.clear();
        syncOrbitingCubeIds();
    }

    private void clearReleasedPlatformRiders(Entity orbitable) {
        Map<UUID, PlayerEntity> riders = new LinkedHashMap<>();

        // Capture geometrically supported riders before clearing the transient tracker.
        if (orbitable instanceof Cube && !CubeLockdown.hasNoEntityCollision(orbitable)) {
            Map<UUID, List<PlayerEntity>> assigned = assignStandingPlayers(
                    this.level, java.util.Collections.singletonList((Cube)orbitable));
            List<PlayerEntity> supported = assigned.get(orbitable.getUUID());
            if (supported != null) {
                for (PlayerEntity player : supported) {
                    riders.put(player.getUUID(), player);
                }
            }
        }

        for (PlayerEntity player : OrbitRiderSupportTracker.clearSupportedBy(orbitable)) {
            riders.put(player.getUUID(), player);
        }

        for (PlayerEntity player : riders.values()) {
            OrbitRiderSupportTracker.clear(player);
            if (player instanceof ServerPlayerEntity) {
                GlacierNetwork.sendOrbitRiderClear((ServerPlayerEntity)player);
            }
        }
    }

    private void releaseOrbiter(Entity orbitable, boolean collisionCooldown) {
        clearReleasedPlatformRiders(orbitable);
        CompoundNBT data = orbitable.getPersistentData();
        data.remove(NBT_ORBIT_OWNER);

        if (data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            orbitable.setNoGravity(data.getBoolean(NBT_ORIGINAL_NO_GRAVITY));
        } else {
            orbitable.setNoGravity(false);
        }
        data.remove(NBT_ORIGINAL_NO_GRAVITY);
        data.remove(NBT_ORIGINAL_NO_GRAVITY_STORED);

        applyOrbitReleaseGravityRule(orbitable);

        if (collisionCooldown) {
            data.putLong(NBT_ORBIT_COOLDOWN_UNTIL,
                    this.level.getGameTime() + COLLISION_REACQUIRE_COOLDOWN_TICKS);
        }

        // A wall impact should make a cube or turret drop cleanly instead of preserving orbital tangential speed and scraping along the wall.
        orbitable.setDeltaMovement(Vector3d.ZERO);
        if (orbitable instanceof Cube) {
            ZeroGravityInertiaState.clear((Cube)orbitable);
        }
        orbitable.fallDistance = 0.0F;
        orbitable.hasImpulse = true;
    }

    private void clearStaleOrbitState(Entity orbitable) {
        CompoundNBT data = orbitable.getPersistentData();
        data.remove(NBT_ORBIT_OWNER);
        if (data.getBoolean(NBT_ORIGINAL_NO_GRAVITY_STORED)) {
            orbitable.setNoGravity(data.getBoolean(NBT_ORIGINAL_NO_GRAVITY));
        }
        data.remove(NBT_ORIGINAL_NO_GRAVITY);
        data.remove(NBT_ORIGINAL_NO_GRAVITY_STORED);
        applyOrbitReleaseGravityRule(orbitable);
    }

    private void applyOrbitReleaseGravityRule(Entity orbitable) {
        if (!(orbitable instanceof Cube) || this.level == null) {
            return;
        }

        boolean keepOrbitGravity = this.level.getGameRules()
                .getBoolean(GameRuleInit.KEEP_ORBIT_GRAVITY);
        if (!keepOrbitGravity) {
            GravityModCompat.setDownDirection(orbitable, true);
        }
    }

    @Override
    public void remove() {
        if (!this.level.isClientSide) {
            releaseAllOrbitingCubes(false);
        }
        super.remove();
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.ORBIT_CUBE.get());
    }
}
