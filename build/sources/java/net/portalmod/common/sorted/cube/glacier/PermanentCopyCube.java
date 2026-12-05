package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

public class PermanentCopyCube extends CopyCubeBase {
    public PermanentCopyCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, -1);
    }
}
