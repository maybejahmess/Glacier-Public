
package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class BatteryCube5 extends BatteryCubeBase {
    public BatteryCube5(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 100, ItemInit.BATTERY_CUBE_5S);
    }
}
