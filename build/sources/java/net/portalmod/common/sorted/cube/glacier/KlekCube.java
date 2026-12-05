package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** Copy-Cube functionality without copying the sampled cube's model or texture. */
public class KlekCube extends CopyCubeBase {
    public KlekCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level, 0);
    }

    @Override
    public boolean usesCopiedVisualAppearance() {
        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        ItemStack stack = new ItemStack(ItemInit.KLEK_CUBE.get());
        net.glacier.util.CubeTimerConfig.writeTimerToItem(stack, this);
        return stack;
    }
}
