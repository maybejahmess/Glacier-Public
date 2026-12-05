
package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class BatteryCube15 extends BatteryCubeBase {
    public BatteryCube15(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 300, ItemInit.BATTERY_CUBE_15S);
    }
}
