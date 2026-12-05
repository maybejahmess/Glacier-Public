package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

/** Menu-facing Copy Cube. */
public class CopyCube extends CopyCubeBase {
    public CopyCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 0);
    }
}
