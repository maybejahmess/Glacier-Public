package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** Redirection cube variant for Thermal Hyperfluid lasers. */
public class ThermalHyperfluidRedirectionCube extends RedirectionCube {
    public ThermalHyperfluidRedirectionCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.HYPERFLUID_REDIRECTION_CUBE.get());
    }
}
