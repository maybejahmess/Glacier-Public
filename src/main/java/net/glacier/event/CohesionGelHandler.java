package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.BlockInit;
import net.glacier.util.IcePickConfig;
import net.glacier.util.CohesionGelConfig;
import net.glacier.util.ZeroGravityInertiaState;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.BooleanProperty;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.faithplate.Flingable;
import net.portalmod.common.sorted.gel.AbstractGelBlock;
import net.portalmod.core.init.SoundInit;

/** Honey-style slow/slide behavior for Cohesion Gel, plus temporary cube ceiling attachment. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CohesionGelHandler {
    private static final double FACE_THICKNESS = 0.055D;
    private static final double CONTACT_TOLERANCE = 0.09D;
    /** Match vanilla Honey Block movement speed factor exactly. */
    private static final double HONEY_SPEED_FACTOR = 0.40D;
    /** Vanilla Honey Block jump factor: a normal 0.42 jump is reduced to roughly 0.21. */
    private static final double HONEY_JUMP_FACTOR = 0.50D;
    /** Vanilla honey-style wall slide target: slow enough to visibly cling instead of free-falling. */
    private static final double MAX_SLIDE_SPEED = 0.05D;

    // Compatibility note: these persistent-data key strings retain their names.
    private static final String ROOF_STUCK_NBT = "GlacierStickyGelRoofStuck";
    private static final String ROOF_UNTIL_NBT = "GlacierStickyGelRoofUntil";
    private static final String ROOF_ORIGINAL_NO_GRAVITY_NBT = "GlacierStickyGelOriginalNoGravity";
    private static final String ROOF_RELEASED_NBT = "GlacierStickyGelRoofReleased";
    private static final String ROOF_X_NBT = "GlacierStickyGelRoofX";
    private static final String ROOF_Y_NBT = "GlacierStickyGelRoofY";
    private static final String ROOF_Z_NBT = "GlacierStickyGelRoofZ";

    private CohesionGelHandler() {}

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntityLiving() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity)event.getEntityLiving();
        if (player.level == null || !player.isAlive()) return;

        // Honey Blocks reduce jump power only when they are the surface being jumped from,
        // expressed in the player's current Gravity Mod frame instead of hardcoded world-down.
        AxisAlignedBB bounds = player.getBoundingBox();
        Direction gravity = GravityModCompat.getDirection(player);
        if (!isTouchingFace(player, bounds, gravity)) return;

        Vector3d localMotion = GravityModCompat.worldToLocal(player, player.getDeltaMovement());
        if (localMotion.y > 0.0D) {
            Vector3d adjusted = new Vector3d(localMotion.x, localMotion.y * HONEY_JUMP_FACTOR, localMotion.z);
            player.setDeltaMovement(GravityModCompat.localToWorld(player, adjusted));
            player.hasImpulse = true;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        PlayerEntity player = event.player;
        if (player == null || player.level == null || !player.isAlive()) return;

        AxisAlignedBB bounds = player.getBoundingBox();
        Contact contact = findContact(player, bounds);
        if (contact != null && player instanceof Flingable && ((Flingable)player).isFlinging()) {
            ((Flingable)player).setFlinging(false);
        }

        if (event.phase != TickEvent.Phase.END || contact == null) return;

        Vector3d before = player.getDeltaMovement();
        boolean sliding = isWallSlide(player, contact, before);
        Vector3d after = stickyMotion(player, before, HONEY_SPEED_FACTOR, sliding);
        player.setDeltaMovement(after);
        player.hasImpulse = true;
        if (sliding) player.fallDistance = 0.0F;

        // Movement prediction needs the same motion rule on client and server.
        if (!player.level.isClientSide && sliding && (player.tickCount % 10) == 0) {
            playHoneySlide(player, 0.32F);
        }
    }

    public static void tickCube(Cube cube) {
        if (cube == null || cube.level == null || !cube.isAlive()) return;
        if (IcePickConfig.ignoresGels(cube) || cube.isFizzling() || cube.isPassenger()) {
            if (!cube.level.isClientSide) releaseRoof(cube, false);
            return;
        }

        AxisAlignedBB body = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        if (body == null) body = cube.getBoundingBox();
        Contact contact = findContact(cube, body);

        // Client runs the same wall/ground movement response for smooth visuals.
        if (cube.level.isClientSide) {
            if (contact != null) applyCubeSurfaceMotion(cube, contact, false);
            return;
        }

        CompoundNBT data = cube.getPersistentData();
        Direction gravity = GravityModCompat.getDirection(cube);
        boolean roof = contact != null && contact.face == gravity.getOpposite();

        if (!roof) {
            releaseRoof(cube, false);
            data.remove(ROOF_RELEASED_NBT);
        } else if (data.getBoolean(ROOF_STUCK_NBT)) {
            long now = cube.level.getGameTime();
            long until = data.getLong(ROOF_UNTIL_NBT);
            if (now < until) {
                cube.setNoGravity(true);
                cube.setPos(data.getDouble(ROOF_X_NBT), data.getDouble(ROOF_Y_NBT), data.getDouble(ROOF_Z_NBT));
                cube.setDeltaMovement(Vector3d.ZERO);
                ZeroGravityInertiaState.clear(cube);
                cube.fallDistance = 0.0F;
                cube.hasImpulse = true;
                return;
            }
            releaseRoof(cube, true);
        } else if (!data.getBoolean(ROOF_RELEASED_NBT)) {
            if (attachRoof(cube)) return;
            // A chosen/configured zero-second stick means this contact does not attach.
            data.putBoolean(ROOF_RELEASED_NBT, true);
        }

        if (contact != null) applyCubeSurfaceMotion(cube, contact, true);
    }

    private static void applyCubeSurfaceMotion(Cube cube, Contact contact, boolean playSound) {
        Vector3d before = cube.getDeltaMovement();
        boolean sliding = isWallSlide(cube, contact, before);
        cube.setDeltaMovement(stickyMotion(cube, before, HONEY_SPEED_FACTOR, sliding));
        if (IcePickConfig.isZeroGravity(cube)) {
            ZeroGravityInertiaState.commit(cube, cube.getDeltaMovement());
        }
        cube.hasImpulse = true;
        if (sliding) cube.fallDistance = 0.0F;

        if (playSound && sliding && (cube.tickCount % 10) == 0) {
            playHoneySlide(cube, 0.35F);
        }
    }

    private static Vector3d stickyMotion(Entity entity, Vector3d motion, double horizontalDamping, boolean sliding) {
        Vector3d local = GravityModCompat.worldToLocal(entity, motion);
        double x = local.x * horizontalDamping;
        double z = local.z * horizontalDamping;
        double y = local.y;
        if (sliding && y < -MAX_SLIDE_SPEED) y = -MAX_SLIDE_SPEED;
        return GravityModCompat.localToWorld(entity, new Vector3d(x, y, z));
    }

    private static boolean isWallSlide(Entity entity, Contact contact, Vector3d motion) {
        if (entity == null || contact == null || motion == null) return false;
        Direction gravity = GravityModCompat.getDirection(entity);
        if (contact.face.getAxis() == gravity.getAxis()) return false;

        // Vanilla collision flags describe world-Y, so only use them for normal DOWN gravity.
        if (!GravityModCompat.isNonDownGravity(entity) && (entity.isOnGround() || entity.verticalCollision)) {
            return false;
        }

        return GravityModCompat.worldToLocal(entity, motion).y < -0.01D;
    }

    /** Starts a roof attachment using this Cube's Ice Pick Cohesion Stick Time profile. */
    private static boolean attachRoof(Cube cube) {
        CompoundNBT data = cube.getPersistentData();
        int minSeconds = CohesionGelConfig.getMinSeconds(cube);
        int maxSeconds = CohesionGelConfig.getMaxSeconds(cube);
        if (minSeconds > maxSeconds) {
            int swap = minSeconds;
            minSeconds = maxSeconds;
            maxSeconds = swap;
        }

        boolean permanent = CohesionGelConfig.isPermanent(cube);
        int durationSeconds;
        if (permanent) {
            durationSeconds = -1;
        } else if (maxSeconds <= 0) {
            return false;
        } else {
            int span = maxSeconds - minSeconds + 1;
            durationSeconds = minSeconds + (span <= 1 ? 0 : cube.getRandom().nextInt(span));
            if (durationSeconds <= 0) return false;
        }

        long now = cube.level.getGameTime();
        long until = permanent ? Long.MAX_VALUE : now + (long)durationSeconds * 20L;
        data.putBoolean(ROOF_STUCK_NBT, true);
        data.putLong(ROOF_UNTIL_NBT, until);
        data.putBoolean(ROOF_ORIGINAL_NO_GRAVITY_NBT, cube.isNoGravity());
        data.putDouble(ROOF_X_NBT, cube.getX());
        data.putDouble(ROOF_Y_NBT, cube.getY());
        data.putDouble(ROOF_Z_NBT, cube.getZ());
        cube.setNoGravity(true);
        cube.setDeltaMovement(Vector3d.ZERO);
        ZeroGravityInertiaState.clear(cube);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
        playGelStep(cube, 0.45F);
        return true;
    }

    private static void releaseRoof(Cube cube, boolean markReleasedUntilContactEnds) {
        if (cube == null) return;
        CompoundNBT data = cube.getPersistentData();
        if (!data.getBoolean(ROOF_STUCK_NBT)) return;
        boolean originalNoGravity = data.getBoolean(ROOF_ORIGINAL_NO_GRAVITY_NBT);
        cube.setNoGravity(IcePickConfig.isZeroGravity(cube) || originalNoGravity);
        data.remove(ROOF_STUCK_NBT);
        data.remove(ROOF_UNTIL_NBT);
        data.remove(ROOF_ORIGINAL_NO_GRAVITY_NBT);
        data.remove(ROOF_X_NBT);
        data.remove(ROOF_Y_NBT);
        data.remove(ROOF_Z_NBT);
        if (markReleasedUntilContactEnds) data.putBoolean(ROOF_RELEASED_NBT, true);
        cube.fallDistance = 0.0F;
        cube.hasImpulse = true;
    }

    private static boolean isTouchingFace(Entity entity, AxisAlignedBB bounds, Direction wantedFace) {
        if (entity == null || entity.level == null || bounds == null || wantedFace == null) return false;
        AxisAlignedBB query = bounds.inflate(CONTACT_TOLERANCE + FACE_THICKNESS);
        int minX = MathHelper.floor(query.minX);
        int minY = MathHelper.floor(query.minY);
        int minZ = MathHelper.floor(query.minZ);
        int maxX = MathHelper.floor(query.maxX);
        int maxY = MathHelper.floor(query.maxY);
        int maxZ = MathHelper.floor(query.maxZ);

        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState state = entity.level.getBlockState(pos);
            if (state.getBlock() != BlockInit.COHESION_GEL.get()) continue;
            BooleanProperty property = AbstractGelBlock.STATES.get(wantedFace);
            if (property == null || !state.hasProperty(property) || !state.getValue(property)) continue;
            if (!overlapsFaceTangents(bounds, pos, wantedFace, CONTACT_TOLERANCE)) continue;
            if (distanceToFacePlane(bounds, pos, wantedFace) <= CONTACT_TOLERANCE + FACE_THICKNESS) {
                return true;
            }
        }
        return false;
    }

    /** Finds the coated face the entity is actually touching. */
    private static Contact findContact(Entity entity, AxisAlignedBB bounds) {
        if (entity == null || entity.level == null || bounds == null) return null;
        AxisAlignedBB query = bounds.inflate(CONTACT_TOLERANCE + FACE_THICKNESS);
        int minX = MathHelper.floor(query.minX);
        int minY = MathHelper.floor(query.minY);
        int minZ = MathHelper.floor(query.minZ);
        int maxX = MathHelper.floor(query.maxX);
        int maxY = MathHelper.floor(query.maxY);
        int maxZ = MathHelper.floor(query.maxZ);
        Contact best = null;
        double bestDistance = Double.POSITIVE_INFINITY;

        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState state = entity.level.getBlockState(pos);
            if (state.getBlock() != BlockInit.COHESION_GEL.get()) continue;
            for (Direction face : Direction.values()) {
                BooleanProperty property = AbstractGelBlock.STATES.get(face);
                if (property == null || !state.hasProperty(property) || !state.getValue(property)) continue;
                if (!overlapsFaceTangents(bounds, pos, face, CONTACT_TOLERANCE)) continue;
                double distance = distanceToFacePlane(bounds, pos, face);
                if (distance > CONTACT_TOLERANCE + FACE_THICKNESS) continue;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new Contact(face);
                }
            }
        }
        return best;
    }

    private static boolean overlapsFaceTangents(AxisAlignedBB b, BlockPos pos, Direction face, double tolerance) {
        double x0 = pos.getX() - tolerance, x1 = pos.getX() + 1.0D + tolerance;
        double y0 = pos.getY() - tolerance, y1 = pos.getY() + 1.0D + tolerance;
        double z0 = pos.getZ() - tolerance, z1 = pos.getZ() + 1.0D + tolerance;
        if (face.getAxis() == Direction.Axis.X) {
            return b.maxY >= y0 && b.minY <= y1 && b.maxZ >= z0 && b.minZ <= z1;
        }
        if (face.getAxis() == Direction.Axis.Y) {
            return b.maxX >= x0 && b.minX <= x1 && b.maxZ >= z0 && b.minZ <= z1;
        }
        return b.maxX >= x0 && b.minX <= x1 && b.maxY >= y0 && b.minY <= y1;
    }

    private static double distanceToFacePlane(AxisAlignedBB b, BlockPos pos, Direction face) {
        switch (face) {
            // AbstractGelBlock stores the coating on the inside edge of its no-collision air cell: DOWN=floor at y0, UP=ceiling at y1, NORTH=z0.
            case DOWN:  return Math.abs(b.minY - pos.getY());
            case UP:    return Math.abs(b.maxY - (pos.getY() + 1.0D));
            case NORTH: return Math.abs(b.minZ - pos.getZ());
            case SOUTH: return Math.abs(b.maxZ - (pos.getZ() + 1.0D));
            case WEST:  return Math.abs(b.minX - pos.getX());
            case EAST:  return Math.abs(b.maxX - (pos.getX() + 1.0D));
            default:    return Double.POSITIVE_INFINITY;
        }
    }

    private static void playHoneySlide(Entity entity, float volume) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(new net.minecraft.util.ResourceLocation(
                "minecraft", "block.honey_block.slide"));
        play(entity, sound, volume);
    }

    private static void playGelStep(Entity entity, float volume) {
        SoundEvent sound;
        try {
            sound = SoundInit.GEL_STEP.get();
        } catch (RuntimeException ignored) {
            sound = null;
        }
        play(entity, sound, volume);
    }

    private static void play(Entity entity, SoundEvent sound, float volume) {
        if (entity == null || entity.level == null || sound == null || entity.level.isClientSide) return;
        entity.level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound,
                SoundCategory.BLOCKS, volume, 1.0F);
    }

    private static final class Contact {
        final Direction face;
        Contact(Direction face) { this.face = face; }
    }
}
