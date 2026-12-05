package net.portalmod.common.sorted.cube.glacier;

import net.glacier.util.DyedFizzlerContactUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import java.util.function.Supplier;

/** Glass Cube variant tinted by a vanilla dye color. */
public class StainedGlassCube extends GlassCube {
    private final DyeColor laserDyeColor;
    private final Supplier<? extends Item> pickedItem;

    public StainedGlassCube(EntityType<? extends LivingEntity> entityType, World level,
                            DyeColor laserDyeColor, Supplier<? extends Item> pickedItem) {
        super(entityType, level);
        this.laserDyeColor = laserDyeColor;
        this.pickedItem = pickedItem;
    }

    public DyeColor getLaserDyeColor() {
        return this.laserDyeColor;
    }

    @Override
    public boolean isInsideFizzler(BlockPos pos, BlockState state, AxisAlignedBB box) {
        Block block = state.getBlock();

        // Preserve dyed-fizzler color matching in the swept movement scan, including emitter endpoints.
        if (block instanceof DyeableFizzlerFieldBlock
                || block instanceof DyeableFizzlerEmitterBlock) {
            return DyedFizzlerContactUtil.shouldFizzleColoredCube(this, pos, state, box);
        }

        return super.isInsideFizzler(pos, state, box);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(this.pickedItem.get());
    }
}
