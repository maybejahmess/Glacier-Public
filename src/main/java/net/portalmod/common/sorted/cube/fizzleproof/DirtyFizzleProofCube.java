package net.portalmod.common.sorted.cube.fizzleproof;

import net.glacier.init.ItemInit;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** Dirty visual variant of the Fizzle-Proof Cube. */
public class DirtyFizzleProofCube extends FizzleProofCube {
    public DirtyFizzleProofCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.DIRTY_FIZZLE_PROOF_CUBE.get());
    }
}
