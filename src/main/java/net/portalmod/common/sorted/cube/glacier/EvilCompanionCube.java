package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

import java.util.Comparator;
import java.util.List;

public class EvilCompanionCube extends Cube {
    private static final double TARGET_RANGE = 12.0D;
    private static final double HOP_HORIZONTAL_SPEED = 0.24D;
    private static final double HOP_VERTICAL_SPEED = 0.28D;
    private static final int MIN_HOP_COOLDOWN = 24;
    private static final int RANDOM_HOP_COOLDOWN = 28;
    private static final float ATTACK_DAMAGE = 1.0F;

    private int hopCooldown = 20;
    private int attackCooldown = 0;

    public EvilCompanionCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide || this.isFizzling() || this.isPassenger()
                || IcePickConfig.isFunctionalityDisabled(this)) {
            return;
        }

        if (attackCooldown > 0) {
            attackCooldown--;
        }

        PlayerEntity target = getNearestTargetPlayer();
        if (target == null) {
            this.hopCooldown = Math.min(this.hopCooldown, 12);
            return;
        }

        if (isTopBlocked()) {
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.hopCooldown = 8;
            return;
        }

        tryAttack(target);

        if (this.hopCooldown > 0) {
            this.hopCooldown--;
            return;
        }

        Vector3d toPlayerWorld = target.getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());
        Vector3d toPlayer = GravityModCompat.worldToLocal(this, toPlayerWorld);
        double distance = Math.max(0.001D, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));
        double x = (toPlayer.x / distance) * HOP_HORIZONTAL_SPEED;
        double z = (toPlayer.z / distance) * HOP_HORIZONTAL_SPEED;
        double y = HOP_VERTICAL_SPEED + this.random.nextDouble() * 0.10D;

        faceHopDirection(x, z);
        this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                this, new Vector3d(x, y, z)));
        this.hasImpulse = true;
        this.hopCooldown = MIN_HOP_COOLDOWN + this.random.nextInt(RANDOM_HOP_COOLDOWN);
    }

    private PlayerEntity getNearestTargetPlayer() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(TARGET_RANGE),
                player -> player != null && !player.isSpectator() && player.isAlive());
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private void tryAttack(PlayerEntity target) {
        if (attackCooldown > 0 || target == null || target.isSpectator() || !target.isAlive()) {
            return;
        }

        AxisAlignedBB attackBox = this.getBoundingBox().inflate(0.35D, 0.25D, 0.35D);
        if (attackBox.intersects(target.getBoundingBox())) {
            target.hurt(DamageSource.GENERIC, ATTACK_DAMAGE);
            attackCooldown = 30;
        }
    }

    private boolean isTopBlocked() {
        return GravityAwareCubeMotion.isTopBlocked(this);
    }

    private void faceHopDirection(double x, double z) {
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            return;
        }

        float targetYaw = (float)(MathHelper.atan2(z, x) * (180.0D / Math.PI)) - 90.0F;
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.EVIL_COMPANION_CUBE.get());
    }
}
