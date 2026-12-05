
package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class BatteryCube30 extends BatteryCubeBase {
    public BatteryCube30(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 600, ItemInit.BATTERY_CUBE_30S);
    }
}
