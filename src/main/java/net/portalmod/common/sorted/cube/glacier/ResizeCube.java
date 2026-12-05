package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class ResizeCube extends AbstractResizeCube {
    public ResizeCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected float getMinimumScale() {
        return 0.25F;
    }

    @Override
    protected float getDefaultScale() {
        return 1.0F;
    }

    @Override
    protected float getMaximumScale() {
        return 1.7F;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.RESIZE_CUBE.get());
    }
}
