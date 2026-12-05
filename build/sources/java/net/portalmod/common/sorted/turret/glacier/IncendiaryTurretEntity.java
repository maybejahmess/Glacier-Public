package net.portalmod.common.sorted.turret.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityPredicate;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.Difficulty;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import net.portalmod.core.init.CriteriaTriggerInit;
import net.portalmod.core.init.ParticleInit;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;

import java.util.Random;

public class IncendiaryTurretEntity extends TurretEntity {
    private static final int FIRE_SECONDS_ON_HIT = 5;
    private static final int FIRE_SECONDS_ON_SUSTAINED_CONTACT = 2;

    /** Fire Turret is chunkier and lower than PortalMod's stock turret. */
    private static final EntitySize FIRE_TURRET_DIMENSIONS = EntitySize.scalable(0.9F, 1.05F);
    private static final EntitySize FIRE_TURRET_DEAD_DIMENSIONS = EntitySize.scalable(0.9F, 0.55F);

    private int incendiarySustainedTargetTicks = 0;

    public IncendiaryTurretEntity(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
        // Match the supplied Fire Turret Blockbench death/collapse animation length (0.75 seconds at 20 TPS) instead of the default PortalMod side-tip timing.
        this.fallDuration = 15;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntitySize size) {
        return 0.68F;
    }

    @Override
    public float getEyeHeight(Pose pose) {
        return this.getState().isStanding() ? 0.68F : 0.28F;
    }

    @Override
    public EntitySize getDimensions(Pose pose) {
        return this.getState().isStanding() ? FIRE_TURRET_DIMENSIONS : FIRE_TURRET_DEAD_DIMENSIONS;
    }

    @Override
    public void shoot() {
        if (!this.shouldShoot()) {
            return;
        }

        if (this.targetEntity == this.previousTargetEntity && this.canShoot()) {
            this.incendiarySustainedTargetTicks++;
            if (this.incendiarySustainedTargetTicks > 200 && this.targetEntity instanceof ServerPlayerEntity) {
                CriteriaTriggerInit.SURVIVE_TURRET.get().trigger((ServerPlayerEntity) this.targetEntity);
            }
        } else {
            this.incendiarySustainedTargetTicks = 0;
        }

        long tickTime = this.tickCount + this.getId();

        if (this.canShoot() && tickTime % 2 == 0 && this.level.isClientSide && this.getState().isStanding()) {
            this.createGunMuzzleFlashParticles(tickTime);
        }

        if (tickTime % 8 == 0) {
            this.playSound(this.canShoot() ? SoundInit.TURRET_FIRE.get() : SoundInit.TURRET_FIRE_FAIL.get(), 4.5f, ModUtil.randomSlightSoundPitch());
        }

        if (tickTime % 2 != 0 || !this.canShoot()) {
            return;
        }

        if (!this.getInfiniteAmmo()) {
            this.setAmmo(this.getAmmo() - 1);
        }

        Vector3d turretEye = this.getEyePosition(1.0F);
        Vector3d targetEye = this.targetEntity.getEyePosition(1.0F).add(
                GravityModCompat.localToWorld(this.targetEntity, new Vector3d(0.0D, -0.5D, 0.0D)));
        AxisAlignedBB eyeToEye = new AxisAlignedBB(turretEye, targetEye);

        for (Cube cube : this.level.getNearbyEntities(Cube.class, EntityPredicate.DEFAULT, this, eyeToEye)) {
            AxisAlignedBB cubeAABB = cube.getBoundingBox();
            if (cubeAABB.clip(turretEye, targetEye).isPresent()) {
                cube.playSound(SoundInit.CUBE_HIT.get(), 0.75f, ModUtil.randomSoundPitch());
                return;
            }
        }

        if (!this.targetEntity.isBlocking() && this.canIgniteTarget(this.targetEntity)) {
            this.targetEntity.setSecondsOnFire(Math.max(this.targetEntity.getRemainingFireTicks() / 20, FIRE_SECONDS_ON_SUSTAINED_CONTACT));
        }

        if (new Random().nextFloat() < 0.6f && !this.targetEntity.isBlocking() && this.canDamageTarget(this.targetEntity)) {
            this.targetEntity.invulnerableTime = 0;
            boolean hurt = this.targetEntity.hurt(damageSource(this), BULLET_DAMAGE);
            if (hurt) {
                if (this.canIgniteTarget(this.targetEntity)) {
                    this.targetEntity.setSecondsOnFire(FIRE_SECONDS_ON_HIT);
                }
                Vector3d knockbackDirection = this.position().subtract(this.targetEntity.position()).scale(0.5);
                this.targetEntity.knockback(BULLET_KNOCKBACK, knockbackDirection.x, knockbackDirection.z);
            }
        }

        if (this.targetEntity instanceof MonsterEntity) {
            PlayerEntity nearestPlayer = this.level.getNearestPlayer(this, 10);
            if (nearestPlayer instanceof ServerPlayerEntity) {
                CriteriaTriggerInit.TURRET_DEFENSE.get().trigger((ServerPlayerEntity) nearestPlayer);
            }
        }
    }


    private boolean canIgniteTarget(LivingEntity target) {
        return !(target instanceof PlayerEntity && this.level.getDifficulty() == Difficulty.PEACEFUL);
    }

    private boolean canDamageTarget(LivingEntity target) {
        return !(target instanceof PlayerEntity && this.level.getDifficulty() == Difficulty.PEACEFUL);
    }


    /** The stock PortalMod turret sparkle helper spawns from the turret's center/eye. */
    private void createGunMuzzleFlashParticles(long tickTime) {
        Vector3d aimDirection = this.turretToTarget;
        if (aimDirection == null || aimDirection.lengthSqr() < 1.0E-6D) {
            aimDirection = this.getLookAngle();
        }
        if (aimDirection.lengthSqr() < 1.0E-6D) {
            return;
        }
        aimDirection = aimDirection.normalize();

        float bodyYawRadians = -this.yBodyRot * ((float) Math.PI / 180.0F);
        Vector3d localBodyForward = new Vector3d(
                Math.sin(bodyYawRadians),
                0.0D,
                Math.cos(bodyYawRadians));
        if (localBodyForward.lengthSqr() < 1.0E-6D) {
            localBodyForward = new Vector3d(0.0D, 0.0D, 1.0D);
        }
        localBodyForward = localBodyForward.normalize();

        Vector3d localBodyRight = new Vector3d(
                localBodyForward.z,
                0.0D,
                -localBodyForward.x).normalize();
        boolean leftGun = tickTime % 4 < 2;

        double muzzleHeight = this.getBbHeight() * 0.54D;
        Vector3d localMuzzleOffset = new Vector3d(0.0D, muzzleHeight, 0.0D)
                .add(localBodyForward.scale(0.20D))
                .add(localBodyRight.scale(leftGun ? -0.68D : 0.68D));
        Vector3d muzzleBase = this.position().add(
                GravityModCompat.localToWorld(this, localMuzzleOffset));

        Vector3d muzzle = muzzleBase.add(aimDirection.scale(0.36D));
        this.level.addParticle(ParticleInit.TURRET_SPARK.get(), muzzle.x, muzzle.y, muzzle.z, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.INCENDIARY_TURRET.get());
    }
}
