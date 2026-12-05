package net.glacier.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.DyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;

/**
 * One authoritative contact path for Glacier's dyed fizzlers.
 *
 * Dyed cubes cannot use PortalMod's normal Fizzler check directly because a
 * dyed fizzler may deliberately let their color pass.  Keep the color filter
 * here, but still use the exact Fizzler field plane on BOTH generated field
 * blocks and the emitter blocks themselves.  This also preserves swept-AABB
 * checks for fast cubes instead of relying only on Block#entityInside.
 */
public final class DyedFizzlerContactUtil {
    private DyedFizzlerContactUtil() {}

    public static boolean isDyedFizzler(Block block) {
        return block instanceof DyeableFizzlerEmitterBlock || block instanceof DyeableFizzlerFieldBlock;
    }

    /**
     * Returns true when this color-bearing cube should fizzle at the exact dyed
     * fizzler plane represented by {@code state}.
     */
    public static boolean shouldFizzleColoredCube(Entity entity, BlockPos pos, BlockState state, AxisAlignedBB box) {
        if (entity == null || entity.level == null || pos == null || state == null || box == null) return false;
        // Dyed-fizzler mode is controller-owned server state; let the server decide and sync fizzle state.
        if (entity.level.isClientSide) return false;

        if (IcePickConfig.ignoresFizzlers(entity)) return false;

        DyeColor cubeColor = DyedFizzlerUtil.getCubeColor(entity);
        if (cubeColor == null) return false;

        Block block = state.getBlock();
        DyeableFizzlerEmitterTileEntity controller;

        if (block instanceof DyeableFizzlerEmitterBlock) {
            DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) block;
            if (!emitter.isInsideField(box, pos, state)) return false;
            controller = emitter.getSharedController(entity.level, pos, state);
        } else if (block instanceof DyeableFizzlerFieldBlock) {
            DyeableFizzlerFieldBlock field = (DyeableFizzlerFieldBlock) block;
            if (!field.hasActiveConnection(entity.level, pos, state)) return false;
            if (!field.isInsideField(box, pos, state)) return false;
            controller = field.findController(entity.level, pos, state);
        } else {
            return false;
        }

        if (controller == null) return false;

        DyeColor fizzlerColor = DyedFizzlerUtil.getColorForBlock(block);
        return DyedFizzlerUtil.shouldFizzleCube(fizzlerColor, controller.fizzlesMatchingColor(), cubeColor);
    }

    /**
     * Block callback used as a second, server-authoritative contact path.  This
     * is especially important at the emitter blocks: their visible fizzler
     * plane occupies part of the emitter block and must behave exactly like a
     * generated field segment.
     */
    public static void handleTestElementInside(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world == null || world.isClientSide || entity == null || !(entity instanceof TestElementEntity)) return;
        if (IcePickConfig.ignoresFizzlers(entity)) return;

        Block block = state.getBlock();
        if (!isDyedFizzler(block)) return;

        AxisAlignedBB entityBox = entity.getBoundingBox();
        DyeableFizzlerEmitterTileEntity controller;

        if (block instanceof DyeableFizzlerEmitterBlock) {
            DyeableFizzlerEmitterBlock emitter = (DyeableFizzlerEmitterBlock) block;
            if (!emitter.isInsideField(entityBox, pos, state)) return;
            controller = emitter.getSharedController(world, pos, state);
        } else {
            DyeableFizzlerFieldBlock field = (DyeableFizzlerFieldBlock) block;
            if (!field.hasActiveConnection(world, pos, state)) return;
            if (!field.isInsideField(entityBox, pos, state)) return;
            controller = field.findController(world, pos, state);
        }

        if (controller == null) return;

        DyeColor cubeColor = DyedFizzlerUtil.getCubeColor(entity);
        if (cubeColor != null) {
            DyeColor fizzlerColor = DyedFizzlerUtil.getColorForBlock(block);
            if (DyedFizzlerUtil.shouldFizzleCube(fizzlerColor, controller.fizzlesMatchingColor(), cubeColor)) {
                ((TestElementEntity) entity).onTouchingFizzler();
            }
            return;
        }

        if (!isFizzleProofCube(entity)) {
            ((TestElementEntity) entity).onTouchingFizzler();
        }
    }

    private static boolean isFizzleProofCube(Entity entity) {
        if (entity instanceof CopyCubeBase && ((CopyCubeBase) entity).isCopiedFizzleProofProfile()) {
            return true;
        }

        ResourceLocation id = entity.getType().getRegistryName();
        return id != null && id.getPath().contains("fizzle_proof_cube");
    }
}
