package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class OldApertureActivatorCube extends ActivatorCube {
    public OldApertureActivatorCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.OLD_APERTURE_ACTIVATOR_CUBE.get());
    }
}
