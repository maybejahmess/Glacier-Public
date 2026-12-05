package net.portalmod.common.sorted.cube.glacier;

import net.glacier.common.CubePhysicalProperties;
import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public class BigCube extends Cube {
    private static final double HEAVY_DAMPING_PER_EXTRA_WEIGHT = 0.35D;
    private static final double MINIMUM_HORIZONTAL_DAMPING = 0.30D;

    public BigCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level.isClientSide && !this.isPassenger() && !this.isFizzling()) {
            double weight = CubePhysicalProperties.getWeight(this);
            double damping = weight <= CubePhysicalProperties.NORMAL_CUBE_WEIGHT
                    ? 1.0D
                    : Math.max(MINIMUM_HORIZONTAL_DAMPING,
                    1.0D - (weight - CubePhysicalProperties.NORMAL_CUBE_WEIGHT)
                            * HEAVY_DAMPING_PER_EXTRA_WEIGHT);
            Vector3d movement = this.getDeltaMovement();
            this.setDeltaMovement(movement.x * damping, movement.y, movement.z * damping);
        }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.BIG_CUBE.get());
    }
}
