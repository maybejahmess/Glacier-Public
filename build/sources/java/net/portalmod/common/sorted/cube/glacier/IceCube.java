package net.portalmod.common.sorted.cube.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;

public class IceCube extends Cube {
    public IceCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level.isClientSide && !this.isFizzling()
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.isTouchingFireCube()) {
            this.onTouchingFizzler();
        }
    }

    private boolean isTouchingFireCube() {
        final double contactTolerance = 0.04D;
        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB checkBox = (physicalBounds == null ? this.getBoundingBox() : physicalBounds)
                .inflate(0.75D + contactTolerance);
        List<FireCube> fireCubes = this.level.getEntitiesOfClass(
                FireCube.class,
                checkBox,
                fireCube -> fireCube.isAlive()
                        && !fireCube.isFizzling()
                        && !IcePickConfig.isFunctionalityDisabled(fireCube)
                        && ModelCubeCollisionResolver.arePhysicalBodiesTouching(
                        this, fireCube, contactTolerance));

        return !fireCubes.isEmpty();
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.ICE_CUBE.get());
    }
}
