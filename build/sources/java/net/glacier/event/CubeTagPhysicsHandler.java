package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.GameRuleInit;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Universal Ice Pick physical tags that can be applied to any Cube. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CubeTagPhysicsHandler {
    private static final double REPULSION_RANGE = 3.0D;
    private static final double REPULSION_BASE_STRENGTH = 0.085D;

    private static final double ORBIT_ACQUISITION_RANGE = 5.0D;
    private static final double ORBIT_RELEASE_RANGE = 8.0D;
    private static final double ORBIT_RADIUS = 2.90D;
    private static final double ORBIT_ANGULAR_SPEED = Math.PI / 160.0D;
    private static final double FULL_ROTATION = Math.PI * 2.0D;
    private static final int ORBIT_SLOTS = 6;
    private static final double ORBIT_SLOT_ANGLE = FULL_ROTATION / ORBIT_SLOTS;
    private static final int ORBIT_ACQUISITION_INTERVAL = 5;
    private static final int ORBIT_REACQUIRE_COOLDOWN = 20 * 3;
    private static final double MAX_ORBIT_MOVE_PER_TICK = 0.24D;
    private static final double BLOCK_COLLISION_EPSILON = 1.0E-4D;

    private static final String TAG_ORBIT_OWNER = "GlacierTaggedOrbitOwner";
    private static final String TAG_ORBIT_SLOT = "GlacierTaggedOrbitSlot";
    private static final String TAG_ORBIT_ORIGINAL_NO_GRAVITY = "GlacierTaggedOrbitOriginalNoGravity";
    private static final String TAG_ORBIT_ORIGINAL_NO_GRAVITY_STORED = "GlacierTaggedOrbitOriginalNoGravityStored";
    private static final String TAG_ORBIT_COOLDOWN_UNTIL = "GlacierTaggedOrbitCooldownUntil";

    private CubeTagPhysicsHandler() {
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof Cube)) return;
        Cube cube = (Cube)event.getEntityLiving();
        if (cube.level.isClientSide || !(cube.level instanceof ServerWorld) || !cube.isAlive()) return;

        reconcileTaggedOrbiter(cube);

        if (IcePickConfig.isRepulsion(cube)) {
            applyRepulsion(cube);
        }
        if (IcePickConfig.isOrbitable(cube)) {
            updateTaggedOrbitController(cube);
        }
    }

    private static void applyRepulsion(Cube source) {
        if ((source.isPassenger() && !isHeldByPlayer(source)) || source.isFizzling() || isTaggedOrbiter(source)) return;

        Vector3d sourceCenter = source.getBoundingBox().getCenter();
        AxisAlignedBB range = source.getBoundingBox().inflate(REPULSION_RANGE);
        List<Cube> cubes = source.level.getEntitiesOfClass(Cube.class, range,
                cube -> cube != source && cube.isAlive());

        for (Cube target : cubes) {
            if (target.isPassenger() || target.isFizzling()
                    || CubeLockdown.isPositionLocked(target)
                    || OrbitCube.isAuthoritativelyOwnedOrbitingEntity(target)
                    || isTaggedOrbiter(target)) {
                continue;
            }

            Vector3d offset = target.getBoundingBox().getCenter().subtract(sourceCenter);
            double distance = offset.length();
            if (distance >= REPULSION_RANGE) continue;
            if (distance < 1.0E-4D) {
                long seed = target.getUUID().getLeastSignificantBits() ^ source.getUUID().getMostSignificantBits();
                double angle = ((seed & 0xffffL) / 65535.0D) * FULL_ROTATION;
                offset = new Vector3d(Math.cos(angle), 0.0D, Math.sin(angle));
                distance = 0.0D;
            } else {
                offset = offset.scale(1.0D / distance);
            }

            double falloff = 1.0D - Math.min(1.0D, distance / REPULSION_RANGE);
            double strength = REPULSION_BASE_STRENGTH * (0.35D + 0.65D * falloff);
            target.setDeltaMovement(target.getDeltaMovement().add(offset.scale(strength)));
            if (IcePickConfig.isZeroGravity(target)) {
                ZeroGravityInertiaState.commit(target, target.getDeltaMovement());
            }
            target.hasImpulse = true;
            target.hurtMarked = true;
        }
    }

    private static void updateTaggedOrbitController(Cube owner) {
        boolean ownerHeld = isHeldByPlayer(owner);
        if ((owner.isPassenger() && !ownerHeld) || owner.isFizzling()
                || OrbitCube.isActiveOrbitControllerEntity(owner)
                || OrbitCube.isAuthoritativelyOwnedOrbitingEntity(owner)
                || isTaggedOrbiter(owner)) {
            return;
        }

        ServerWorld world = (ServerWorld)owner.level;
        Vector3d ownerCenter = owner.getBoundingBox().getCenter();
        AxisAlignedBB search = owner.getBoundingBox().inflate(ORBIT_RELEASE_RANGE);
        List<Cube> nearby = world.getEntitiesOfClass(Cube.class, search,
                cube -> cube != owner && cube.isAlive());

        List<Cube> owned = new ArrayList<>();
        Set<Integer> occupiedSlots = new HashSet<>();
        for (Cube cube : nearby) {
            if (isOwnedBy(cube, owner.getUUID())) {
                int slot = sanitizeSlot(cube.getPersistentData().getInt(TAG_ORBIT_SLOT));
                cube.getPersistentData().putInt(TAG_ORBIT_SLOT, slot);
                if (!occupiedSlots.add(slot)) {
                    int replacement = firstOpenSlot(occupiedSlots);
                    if (replacement < 0) {
                        releaseTaggedOrbiter(cube, true);
                        continue;
                    }
                    cube.getPersistentData().putInt(TAG_ORBIT_SLOT, replacement);
                    occupiedSlots.add(replacement);
                }
                owned.add(cube);
            }
        }

        double baseAngle = world.getGameTime() * ORBIT_ANGULAR_SPEED;
        // Exactly like OrbitCube: choose one supported orbiting platform for each rider before
        // any platform moves this tick. This prevents two adjacent tagged orbiters from both
        // trying to carry the same player and producing the old bob/push-off loop.
        Map<UUID, List<PlayerEntity>> ridersByPlatform =
                OrbitCube.assignExternalOrbitRiders(world, owned);
        for (Cube orbiter : new ArrayList<>(owned)) {
            int slot = sanitizeSlot(orbiter.getPersistentData().getInt(TAG_ORBIT_SLOT));
            Vector3d targetCenter = orbitTarget(owner, orbiter, slot, ownerCenter, baseAngle);
            List<PlayerEntity> assignedRiders =
                    ridersByPlatform.get(orbiter.getUUID());
            if (assignedRiders == null) assignedRiders = java.util.Collections.emptyList();
            if (!moveOrbiter(owner, orbiter, targetCenter, ownerHeld, assignedRiders)) {
                releaseTaggedOrbiter(orbiter, true);
                owned.remove(orbiter);
                occupiedSlots.remove(slot);
            }
        }

        if (owned.size() >= ORBIT_SLOTS || owner.tickCount % ORBIT_ACQUISITION_INTERVAL != 0) return;

        List<Cube> candidates = new ArrayList<>();
        AxisAlignedBB acquisition = owner.getBoundingBox().inflate(ORBIT_ACQUISITION_RANGE);
        for (Cube cube : world.getEntitiesOfClass(Cube.class, acquisition,
                candidate -> candidate != owner && candidate.isAlive())) {
            if (canAcquire(owner, cube, ownerCenter)) candidates.add(cube);
        }
        candidates.sort(Comparator.comparingDouble(cube ->
                cube.getBoundingBox().getCenter().distanceToSqr(ownerCenter)));

        for (Cube candidate : candidates) {
            if (owned.size() >= ORBIT_SLOTS) break;
            int slot = chooseOpenSlot(candidate, owner, ownerCenter, occupiedSlots, owned, baseAngle);
            if (slot < 0) continue;
            beginTaggedOrbit(owner, candidate, slot);
            occupiedSlots.add(slot);
            owned.add(candidate);
        }
    }

    private static boolean canAcquire(Cube owner, Cube candidate, Vector3d ownerCenter) {
        if (candidate.isPassenger() || candidate.isFizzling()
                || CubeLockdown.isDisabledElement(candidate)
                || CubeLockdown.isPositionLocked(candidate)
                || IcePickConfig.isOrbitable(candidate)
                || OrbitCube.isActiveOrbitControllerEntity(candidate)
                || OrbitCube.isAuthoritativelyOwnedOrbitingEntity(candidate)
                || isTaggedOrbiter(candidate)) {
            return false;
        }
        if (candidate.getPersistentData().getLong(TAG_ORBIT_COOLDOWN_UNTIL) > owner.level.getGameTime()) {
            return false;
        }
        Vector3d candidateCenter = candidate.getBoundingBox().getCenter();
        Vector3d difference = candidateCenter.subtract(ownerCenter);
        if (Math.abs(difference.x) > ORBIT_ACQUISITION_RANGE
                || Math.abs(difference.y) > ORBIT_ACQUISITION_RANGE
                || Math.abs(difference.z) > ORBIT_ACQUISITION_RANGE) {
            return false;
        }
        return hasClearBlockPath(owner, ownerCenter, candidateCenter);
    }

    private static int chooseOpenSlot(Cube candidate, Cube owner, Vector3d ownerCenter,
                                      Set<Integer> occupied, List<Cube> owned, double baseAngle) {
        Vector3d local = GravityModCompat.worldToLocal(owner,
                candidate.getBoundingBox().getCenter().subtract(ownerCenter));
        double angle = normalizeAngle(Math.atan2(local.z, local.x) - baseAngle);
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < ORBIT_SLOTS; slot++) {
            if (!occupied.contains(slot)) slots.add(slot);
        }
        slots.sort(Comparator.comparingDouble(slot -> angularDistance(angle, slot * ORBIT_SLOT_ANGLE)));

        for (int slot : slots) {
            Vector3d target = orbitTarget(owner, candidate, slot, ownerCenter, baseAngle);
            Vector3d movement = target.subtract(candidate.getBoundingBox().getCenter());
            AxisAlignedBB swept = candidate.getBoundingBox().expandTowards(movement).deflate(BLOCK_COLLISION_EPSILON);
            if (hasBlockingBlockCollision(candidate, swept)) continue;

            AxisAlignedBB candidateTarget = candidate.getBoundingBox().move(movement).inflate(0.04D);
            boolean overlapsOrbiter = false;
            for (Cube existing : owned) {
                if (existing == null || !existing.isAlive()) continue;
                int existingSlot = sanitizeSlot(existing.getPersistentData().getInt(TAG_ORBIT_SLOT));
                Vector3d existingTargetCenter = orbitTarget(owner, existing, existingSlot, ownerCenter, baseAngle);
                AxisAlignedBB existingTarget = existing.getBoundingBox()
                        .move(existingTargetCenter.subtract(existing.getBoundingBox().getCenter()));
                if (candidateTarget.intersects(existingTarget)) {
                    overlapsOrbiter = true;
                    break;
                }
            }
            if (!overlapsOrbiter) return slot;
        }
        return -1;
    }

    private static void beginTaggedOrbit(Cube owner, Cube target, int slot) {
        CubeAdhesionGelHandler.releaseForExternalControl(target);
        CompoundNBT data = target.getPersistentData();
        if (!data.getBoolean(TAG_ORBIT_ORIGINAL_NO_GRAVITY_STORED)) {
            data.putBoolean(TAG_ORBIT_ORIGINAL_NO_GRAVITY, target.isNoGravity());
            data.putBoolean(TAG_ORBIT_ORIGINAL_NO_GRAVITY_STORED, true);
        }
        data.putUUID(TAG_ORBIT_OWNER, owner.getUUID());
        data.putInt(TAG_ORBIT_SLOT, sanitizeSlot(slot));
        GravityModCompat.copyDirection(owner, target, true);
        target.setNoGravity(true);
        target.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(target);
        target.fallDistance = 0.0F;
        target.hasImpulse = true;
    }

    private static boolean moveOrbiter(Cube owner, Cube target, Vector3d targetCenter, boolean ownerHeld,
                                       List<PlayerEntity> assignedRiders) {
        if (!target.isAlive() || target.isPassenger() || target.isFizzling()
                || CubeLockdown.isDisabledElement(target) || CubeLockdown.isPositionLocked(target)
                || OrbitCube.isActiveOrbitControllerEntity(target)
                || OrbitCube.isAuthoritativelyOwnedOrbitingEntity(target)) {
            return false;
        }

        Vector3d ownerCenter = owner.getBoundingBox().getCenter();
        if (target.getBoundingBox().getCenter().distanceToSqr(ownerCenter)
                > ORBIT_RELEASE_RANGE * ORBIT_RELEASE_RANGE) {
            return false;
        }

        GravityModCompat.copyDirection(owner, target, true);
        Vector3d movement = targetCenter.subtract(target.getBoundingBox().getCenter());
        if (movement.lengthSqr() > 16.0D) return false;
        if (!ownerHeld && movement.lengthSqr() > MAX_ORBIT_MOVE_PER_TICK * MAX_ORBIT_MOVE_PER_TICK) {
            movement = movement.normalize().scale(MAX_ORBIT_MOVE_PER_TICK);
        }

        AxisAlignedBB swept = target.getBoundingBox().expandTowards(movement).deflate(BLOCK_COLLISION_EPSILON);
        if (hasBlockingBlockCollision(target, swept)) return false;

        // Use OrbitCube's actual rider-support/carry implementation. This deliberately avoids a
        // second tagged-orbit approximation: the same edge capture, collision clipping, support
        // tracker, velocity cleanup and network sync now run for both systems.
        if (!OrbitCube.moveExternalOrbitPlatform(target, movement, assignedRiders)) {
            return false;
        }
        return true;
    }

    private static Vector3d orbitTarget(Cube owner, Cube target, int slot,
                                        Vector3d ownerCenter, double baseAngle) {
        double angle = baseAngle + sanitizeSlot(slot) * ORBIT_SLOT_ANGLE;
        // Match native Orbit Cubes: no relative vertical bobbing, even when the
        // platform is assigned through an IcePick orbit tag.
        Vector3d localOffset = new Vector3d(
                Math.cos(angle) * ORBIT_RADIUS,
                0.0D,
                Math.sin(angle) * ORBIT_RADIUS);
        return ownerCenter.add(GravityModCompat.localToWorld(owner, localOffset));
    }

    private static void reconcileTaggedOrbiter(Cube cube) {
        CompoundNBT data = cube.getPersistentData();
        if (!data.hasUUID(TAG_ORBIT_OWNER)) return;
        if (!(cube.level instanceof ServerWorld)) return;

        UUID ownerId = data.getUUID(TAG_ORBIT_OWNER);
        Entity ownerEntity = ((ServerWorld)cube.level).getEntity(ownerId);
        if (!(ownerEntity instanceof Cube)
                || !ownerEntity.isAlive()
                || !IcePickConfig.isOrbitable(ownerEntity)
                || OrbitCube.isActiveOrbitControllerEntity(ownerEntity)
                || (ownerEntity.isPassenger() && !isHeldByPlayer(ownerEntity))
                || ((Cube)ownerEntity).isFizzling()
                || cube.getBoundingBox().getCenter().distanceToSqr(ownerEntity.getBoundingBox().getCenter())
                        > ORBIT_RELEASE_RANGE * ORBIT_RELEASE_RANGE) {
            releaseTaggedOrbiter(cube, false);
        }
    }

    private static void releaseTaggedOrbiter(Cube cube, boolean cooldown) {
        CompoundNBT data = cube.getPersistentData();
        data.remove(TAG_ORBIT_OWNER);
        data.remove(TAG_ORBIT_SLOT);
        if (data.getBoolean(TAG_ORBIT_ORIGINAL_NO_GRAVITY_STORED)) {
            cube.setNoGravity(data.getBoolean(TAG_ORBIT_ORIGINAL_NO_GRAVITY));
        }
        data.remove(TAG_ORBIT_ORIGINAL_NO_GRAVITY);
        data.remove(TAG_ORBIT_ORIGINAL_NO_GRAVITY_STORED);
        if (cooldown) data.putLong(TAG_ORBIT_COOLDOWN_UNTIL, cube.level.getGameTime() + ORBIT_REACQUIRE_COOLDOWN);
        if (!cube.level.getGameRules().getBoolean(GameRuleInit.KEEP_ORBIT_GRAVITY)) {
            GravityModCompat.setDownDirection(cube, true);
        }
        cube.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(cube);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
    }

    public static boolean shouldIgnoreTaggedOrbitPush(Entity first, Entity second) {
        if (first == null || second == null || first.level != second.level) return false;
        if (first instanceof Cube && IcePickConfig.isOrbitable(first) && isOwnedBy(second, first.getUUID())) {
            return true;
        }
        return second instanceof Cube && IcePickConfig.isOrbitable(second) && isOwnedBy(first, second.getUUID());
    }

    private static boolean isHeldByPlayer(Entity entity) {
        return entity != null && entity.isPassenger() && entity.getVehicle() instanceof PlayerEntity;
    }

    private static boolean isTaggedOrbiter(Entity entity) {
        return entity != null && entity.getPersistentData().hasUUID(TAG_ORBIT_OWNER);
    }

    private static boolean isOwnedBy(Entity entity, UUID owner) {
        return entity != null && owner != null && entity.getPersistentData().hasUUID(TAG_ORBIT_OWNER)
                && owner.equals(entity.getPersistentData().getUUID(TAG_ORBIT_OWNER));
    }

    private static int firstOpenSlot(Set<Integer> occupied) {
        for (int slot = 0; slot < ORBIT_SLOTS; slot++) if (!occupied.contains(slot)) return slot;
        return -1;
    }

    private static int sanitizeSlot(int slot) {
        return Math.max(0, Math.min(ORBIT_SLOTS - 1, slot));
    }

    private static double normalizeAngle(double angle) {
        double normalized = angle % FULL_ROTATION;
        return normalized < 0.0D ? normalized + FULL_ROTATION : normalized;
    }

    private static double angularDistance(double first, double second) {
        double difference = Math.abs(normalizeAngle(first) - normalizeAngle(second));
        return Math.min(difference, FULL_ROTATION - difference);
    }

    private static boolean hasBlockingBlockCollision(Cube cube, AxisAlignedBB box) {
        return cube.level.getBlockCollisions(cube, box, (state, pos) -> true).findAny().isPresent();
    }

    private static boolean hasClearBlockPath(Cube context, Vector3d from, Vector3d to) {
        if (from.distanceToSqr(to) < 1.0E-6D) return true;
        RayTraceResult hit = context.level.clip(new RayTraceContext(
                from, to, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, context));
        return hit.getType() == RayTraceResult.Type.MISS;
    }
}
