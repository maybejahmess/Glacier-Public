package net.portalmod.common.sorted.cube.glacier;

import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public class AscensionCube extends Cube {
    private static final double GRAVITY_STRENGTH = 1.0D;

    public AscensionCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        this.lockGravity();
        super.tick();
        this.lockGravity();
    }

    @Override
    public void onSpawnedByPlayer() {
        this.lockGravity();
        super.onSpawnedByPlayer();
        this.lockGravity();
    }

    private void lockGravity() {
        this.setNoGravity(false);
        GravityModCompat.setDirection(this, Direction.UP, true);
        GravityModCompat.setStrength(this, GRAVITY_STRENGTH);
        this.fallDistance = 0.0F;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.ASCENSION_CUBE.get());
    }
}
