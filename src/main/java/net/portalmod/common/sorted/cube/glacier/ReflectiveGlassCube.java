package net.portalmod.common.sorted.cube.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.sorted.cube.Cube;

import java.util.Optional;

/** Fragile glass cube variant that reflects lasers from its rotated visual cube model. */
public class ReflectiveGlassCube extends Cube {
    private static final double SHATTER_FALL_SPEED = 0.68D;
    private static final double VISUAL_MODEL_HALF_WIDTH = 0.405D;
    private static final double VISUAL_MODEL_HALF_HEIGHT = 0.405D;
    private static final double VISUAL_MODEL_EDGE_INSET = 0.002D;

    private boolean shattered = false;

    public ReflectiveGlassCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        boolean wasGrounded = this.wasOnGround;
        Vector3d previousWorldMotion = this.getDeltaMovement();
        double previousFallSpeed = GlassCube.getGravityRelativeFallSpeed(this, this.oldDeltaY);

        super.tick();

        if (!this.level.isClientSide
                && !this.shattered
                && !IcePickConfig.isShatterProof(this)
                && previousFallSpeed < -SHATTER_FALL_SPEED) {
            PlayerEntity headVictim = GlassCube.findPlayerHeadShatterVictim(this, previousFallSpeed, previousWorldMotion);
            if (headVictim != null) {
                GlassCube.hurtPlayerForHeadShatter(this, headVictim);
                shatter();
                return;
            }
        }

        if (!this.level.isClientSide
                && !this.shattered
                && !IcePickConfig.isShatterProof(this)
                && this.isOnGround()
                && !wasGrounded) {
            if (previousFallSpeed < -0.15D && bounceFromSlimeSurface(previousFallSpeed)) {
                return;
            }
            if (previousFallSpeed < -SHATTER_FALL_SPEED && !GlassCube.isGlassCubeSoftLanding(this)) {
                shatter();
            }
        }
    }

    private boolean bounceFromSlimeSurface(double previousFallSpeed) {
        if (!GlassCube.isGlassCubeLandingOnSlime(this)) {
            return false;
        }

        double rawBounce = -previousFallSpeed * 0.62D;
        Vector3d localMotion = GravityModCompat.worldToLocal(this, this.getDeltaMovement());
        if (rawBounce < 0.12D) {
            Vector3d localStop = new Vector3d(localMotion.x * 0.45D, 0.0D, localMotion.z * 0.45D);
            this.setDeltaMovement(GravityModCompat.localToWorld(this, localStop));
            this.fallDistance = 0.0F;
            this.hasImpulse = true;
            return true;
        }

        double bounceY = Math.min(1.05D, rawBounce);
        Vector3d localBounce = new Vector3d(localMotion.x * 0.72D, bounceY, localMotion.z * 0.72D);
        this.setDeltaMovement(GravityModCompat.localToWorld(this, localBounce));
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        return true;
    }

    private void shatter() {
        this.shattered = true;
        this.level.playSound(null,
                this.getX(), this.getY(), this.getZ(),
                SoundEvents.GLASS_BREAK,
                SoundCategory.NEUTRAL,
                0.95F,
                0.92F + this.random.nextFloat() * 0.16F);
        spawnGlassShatterParticles();
        this.remove();
    }

    private void spawnGlassShatterParticles() {
        if (!(this.level instanceof ServerWorld)) {
            return;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        serverWorld.sendParticles(
                new BlockParticleData(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                this.getX(), this.getY(0.5D), this.getZ(),
                64,
                0.42D, 0.42D, 0.42D,
                0.085D);
    }

    public Optional<Vector3d> clipLaserModel(Vector3d worldStart, Vector3d worldEnd) {
        Vector3d center = getLaserVisualCenterPosition();
        Vector3d localStart = worldToLaserModelLocal(worldStart.subtract(center));
        Vector3d localEnd = worldToLaserModelLocal(worldEnd.subtract(center));

        Optional<Vector3d> localHit = clipLocalBox(
                localStart,
                localEnd,
                VISUAL_MODEL_HALF_WIDTH,
                VISUAL_MODEL_HALF_HEIGHT,
                VISUAL_MODEL_HALF_WIDTH);

        return localHit.map(local -> laserModelLocalToWorld(local).add(center));
    }

    public Vector3d reflectLaserDirection(Vector3d incomingDirection, Vector3d worldHitPoint) {
        Vector3d incomingLocal = worldToLaserModelLocal(incomingDirection).normalize();
        Vector3d hitLocal = worldToLaserModelLocal(worldHitPoint.subtract(getLaserVisualCenterPosition()));
        Vector3d normalLocal = getNearestLocalFaceNormal(hitLocal);

        double dot = incomingLocal.dot(normalLocal);
        Vector3d reflectedLocal = incomingLocal.subtract(normalLocal.scale(2.0D * dot));
        Vector3d reflectedWorld = laserModelLocalToWorld(reflectedLocal);
        if (reflectedWorld.lengthSqr() <= 0.000001D) {
            return incomingDirection.reverse().normalize();
        }
        return reflectedWorld.normalize();
    }

    public Vector3d getLaserVisualCenterPosition() {
        Vector3d localCenterOffset = new Vector3d(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        return this.position().add(GravityModCompat.localToWorld(this, localCenterOffset));
    }

    public Vector3d getLaserSurfaceStart(Vector3d reflectedDirection, Vector3d hitPoint) {
        Vector3d dir = reflectedDirection.lengthSqr() <= 0.000001D ? Vector3d.ZERO : reflectedDirection.normalize();
        return hitPoint.add(dir.scale(VISUAL_MODEL_EDGE_INSET));
    }

    private Vector3d getNearestLocalFaceNormal(Vector3d localHit) {
        double dx = Math.abs(Math.abs(localHit.x) - VISUAL_MODEL_HALF_WIDTH);
        double dy = Math.abs(Math.abs(localHit.y) - VISUAL_MODEL_HALF_HEIGHT);
        double dz = Math.abs(Math.abs(localHit.z) - VISUAL_MODEL_HALF_WIDTH);

        if (dy <= dx && dy <= dz) {
            return new Vector3d(0.0D, localHit.y >= 0.0D ? 1.0D : -1.0D, 0.0D);
        }
        if (dx <= dz) {
            return new Vector3d(localHit.x >= 0.0D ? 1.0D : -1.0D, 0.0D, 0.0D);
        }
        return new Vector3d(0.0D, 0.0D, localHit.z >= 0.0D ? 1.0D : -1.0D);
    }

    private Vector3d worldToLaserModelLocal(Vector3d vector) {
        Vector3d gravityLocal = GravityModCompat.worldToLocal(this, vector);
        return rotateY(gravityLocal, -Math.toRadians(getLaserVisualYawDegrees()));
    }

    private Vector3d laserModelLocalToWorld(Vector3d vector) {
        Vector3d gravityLocal = rotateY(vector, Math.toRadians(getLaserVisualYawDegrees()));
        return GravityModCompat.localToWorld(this, gravityLocal);
    }

    public float getLaserVisualYawDegrees() {
        return Float.isFinite(this.yBodyRot) ? this.yBodyRot : this.yRot;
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

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.REFLECTIVE_GLASS_CUBE.get());
    }
}
