package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;

public class FireCube extends Cube {
    public FireCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level.isClientSide && !this.isFizzling()
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.isTouchingWater()) {
            this.onTouchingFizzler();
        }
    }

    private boolean isTouchingWater() {
        AxisAlignedBB box = this.getBoundingBox().inflate(0.03D);
        int minX = net.minecraft.util.math.MathHelper.floor(box.minX);
        int minY = net.minecraft.util.math.MathHelper.floor(box.minY);
        int minZ = net.minecraft.util.math.MathHelper.floor(box.minZ);
        int maxX = net.minecraft.util.math.MathHelper.floor(box.maxX);
        int maxY = net.minecraft.util.math.MathHelper.floor(box.maxY);
        int maxZ = net.minecraft.util.math.MathHelper.floor(box.maxZ);

        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);

                    FluidState fluidState = this.level.getFluidState(mutable);
                    if (fluidState.is(FluidTags.WATER)) {
                        return true;
                    }

                    BlockState blockState = this.level.getBlockState(mutable);
                    if (blockState.getBlock() == Blocks.WATER) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.FIRE_CUBE.get());
    }
}
