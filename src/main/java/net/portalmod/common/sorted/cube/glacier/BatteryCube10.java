
package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class BatteryCube10 extends BatteryCubeBase {
    public BatteryCube10(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 200, ItemInit.BATTERY_CUBE_10S);
    }
}
