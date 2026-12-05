package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.EntityInit;
import net.glacier.init.ItemInit;
import net.glacier.util.DyedFizzlerContactUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import net.portalmod.core.util.ModUtil;

public class DyeableCube extends Cube {
    public DyeableCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public boolean shouldCheckForFizzlers() {
        return !this.isFizzling();
    }

    @Override
    public void checkForFizzlers(Entity entity) {
        if (!this.shouldCheckForFizzlers()) return;

        AxisAlignedBB oldBox = this.boundingBoxAtPos(entity, ModUtil.getOldPos(entity));
        AxisAlignedBB movementBox = entity.getBoundingBox().minmax(oldBox);

        boolean shouldFizzle = BlockPos.betweenClosedStream(movementBox).anyMatch(pos -> {
            BlockState state = entity.level.getBlockState(pos);
            return this.isInsideFizzler(pos, state, movementBox);
        });

        if (shouldFizzle) {
            this.onTouchingFizzler();
        }
    }

    @Override
    public boolean isInsideFizzler(BlockPos pos, BlockState state, AxisAlignedBB box) {
        Block block = state.getBlock();

        // Apply the color rule to BOTH the generated field and the emitter's own field plane.
        // This path receives the swept movement AABB, so fast cubes cannot tunnel through an endpoint.
        if (block instanceof DyeableFizzlerFieldBlock || block instanceof DyeableFizzlerEmitterBlock) {
            return DyedFizzlerContactUtil.shouldFizzleColoredCube(this, pos, state, box);
        }

        return super.isInsideFizzler(pos, state, box);
    }

    public DyeColor getDyedCubeColor() {
        EntityType<?> type = this.getType();

        if (type == EntityInit.WHITE_CUBE.get()) return DyeColor.WHITE;
        if (type == EntityInit.ORANGE_CUBE.get()) return DyeColor.ORANGE;
        if (type == EntityInit.MAGENTA_CUBE.get()) return DyeColor.MAGENTA;
        if (type == EntityInit.LIGHT_BLUE_CUBE.get()) return DyeColor.LIGHT_BLUE;
        if (type == EntityInit.YELLOW_CUBE.get()) return DyeColor.YELLOW;
        if (type == EntityInit.LIME_CUBE.get()) return DyeColor.LIME;
        if (type == EntityInit.PINK_CUBE.get()) return DyeColor.PINK;
        if (type == EntityInit.GRAY_CUBE.get()) return DyeColor.GRAY;
        if (type == EntityInit.LIGHT_GRAY_CUBE.get()) return DyeColor.LIGHT_GRAY;
        if (type == EntityInit.CYAN_CUBE.get()) return DyeColor.CYAN;
        if (type == EntityInit.PURPLE_CUBE.get()) return DyeColor.PURPLE;
        if (type == EntityInit.BLUE_CUBE.get()) return DyeColor.BLUE;
        if (type == EntityInit.BROWN_CUBE.get()) return DyeColor.BROWN;
        if (type == EntityInit.GREEN_CUBE.get()) return DyeColor.GREEN;
        if (type == EntityInit.RED_CUBE.get()) return DyeColor.RED;
        if (type == EntityInit.BLACK_CUBE.get()) return DyeColor.BLACK;

        return null;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        DyeColor color = getDyedCubeColor();

        if (color == DyeColor.WHITE) return new ItemStack(ItemInit.WHITE_CUBE.get());
        if (color == DyeColor.ORANGE) return new ItemStack(ItemInit.ORANGE_CUBE.get());
        if (color == DyeColor.MAGENTA) return new ItemStack(ItemInit.MAGENTA_CUBE.get());
        if (color == DyeColor.LIGHT_BLUE) return new ItemStack(ItemInit.LIGHT_BLUE_CUBE.get());
        if (color == DyeColor.YELLOW) return new ItemStack(ItemInit.YELLOW_CUBE.get());
        if (color == DyeColor.LIME) return new ItemStack(ItemInit.LIME_CUBE.get());
        if (color == DyeColor.PINK) return new ItemStack(ItemInit.PINK_CUBE.get());
        if (color == DyeColor.GRAY) return new ItemStack(ItemInit.GRAY_CUBE.get());
        if (color == DyeColor.LIGHT_GRAY) return new ItemStack(ItemInit.LIGHT_GRAY_CUBE.get());
        if (color == DyeColor.CYAN) return new ItemStack(ItemInit.CYAN_CUBE.get());
        if (color == DyeColor.PURPLE) return new ItemStack(ItemInit.PURPLE_CUBE.get());
        if (color == DyeColor.BLUE) return new ItemStack(ItemInit.BLUE_CUBE.get());
        if (color == DyeColor.BROWN) return new ItemStack(ItemInit.BROWN_CUBE.get());
        if (color == DyeColor.GREEN) return new ItemStack(ItemInit.GREEN_CUBE.get());
        if (color == DyeColor.RED) return new ItemStack(ItemInit.RED_CUBE.get());
        if (color == DyeColor.BLACK) return new ItemStack(ItemInit.BLACK_CUBE.get());

        return new ItemStack(ItemInit.FIZZLE_PROOF_CUBE.get());
    }
}
