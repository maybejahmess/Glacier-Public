package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;

public class OldApertureDirtyCompanionCube extends Cube {
    private static final float STAB_CHANCE_PER_TICK = 0.0003F; // 0.03%.
    private int stabCooldown = 0;

    public OldApertureDirtyCompanionCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide || this.isFizzling() || this.isPassenger()) {
            return;
        }

        if (stabCooldown > 0) {
            stabCooldown--;
            return;
        }

        if (this.random.nextFloat() >= STAB_CHANCE_PER_TICK) {
            return;
        }

        AxisAlignedBB stabBox = this.getBoundingBox().inflate(0.35D, 0.25D, 0.35D);
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, stabBox,
                player -> player != null && !player.isSpectator() && player.isAlive());

        if (players.isEmpty()) {
            return;
        }

        PlayerEntity target = players.get(this.random.nextInt(players.size()));
        target.hurt(DamageSource.GENERIC, 1.0F); // Half a heart.
        stabCooldown = 200;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.OLD_APERTURE_DIRTY_COMPANION_CUBE.get());
    }
}
