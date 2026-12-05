package net.portalmod.common.sorted.turret.glacier;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.glacier.init.ItemInit;
import net.portalmod.common.sorted.turret.TurretEntity;

public class GrindTurretEntity extends TurretEntity {
    public GrindTurretEntity(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.GRIND_TURRET.get());
    }
}
