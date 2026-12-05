
package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class BatteryCube60 extends BatteryCubeBase {
    public BatteryCube60(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 1200, ItemInit.BATTERY_CUBE_60S);
    }
}
