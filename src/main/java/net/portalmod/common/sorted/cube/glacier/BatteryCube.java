package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

/** Menu-facing Battery Cube. */
public class BatteryCube extends BatteryCubeBase {
    public BatteryCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 0, ItemInit.BATTERY_CUBE);
    }
}
