package net.glacier.util;

import net.glacier.GlacierConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.glacier.WaterCube;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;
import net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldFieldBlock;
import net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;

public final class WaterCubePassThrough {
    public static final ResourceLocation PASS_THROUGH_TAG =
            new ResourceLocation("glacier", "water_cube_pass_through");
    public static final ResourceLocation WHITELIST_TAG =
            new ResourceLocation("glacier", "water_cube_pass_through_whitelist");
    public static final ResourceLocation NESTED_WHITELIST_TAG =
            new ResourceLocation("glacier", "water_cube_pass_through/whitelist");
    public static final ResourceLocation BLACKLIST_TAG =
            new ResourceLocation("glacier", "water_cube_pass_through_blacklist");
    public static final ResourceLocation NESTED_BLACKLIST_TAG =
            new ResourceLocation("glacier", "water_cube_pass_through/blacklist");

    private WaterCubePassThrough() {
    }

    public static boolean shouldPassThrough(Entity entity, BlockState state) {
        return entity instanceof WaterCube && shouldPassThrough(state);
    }

    public static boolean shouldPassThrough(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (GlacierConfig.isWaterCubePassThroughBlacklisted(id)
                || hasTag(state, BLACKLIST_TAG)
                || hasTag(state, NESTED_BLACKLIST_TAG)) {
            return false;
        }

        // Portal 2's orange Force Deflection Field behaves like a wire mesh for Water Cubes.
        // Both the field and its orange emitter hardware are pass-through by default.
        if (state.getBlock() instanceof ForceDeflectionFieldFieldBlock
                || state.getBlock() instanceof ForceDeflectionFieldEmitterBlock) {
            return true;
        }
        if (state.getBlock() instanceof CombinationFizzlerFieldBlock
                && state.hasProperty(CombinationFizzlerFieldBlock.MODE)
                && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.FORCE_DEFLECTION) {
            return true;
        }
        if (state.getBlock() instanceof CombinationFizzlerEmitterBlock
                && state.hasProperty(CombinationFizzlerEmitterBlock.MODE)
                && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.FORCE_DEFLECTION) {
            return true;
        }

        return GlacierConfig.isWaterCubePassThroughWhitelisted(id)
                || hasTag(state, PASS_THROUGH_TAG)
                || hasTag(state, WHITELIST_TAG)
                || hasTag(state, NESTED_WHITELIST_TAG);
    }

    private static boolean hasTag(BlockState state, ResourceLocation tagId) {
        try {
            ITag<Block> tag = BlockTags.getAllTags().getTag(tagId);
            return tag != null && tag.contains(state.getBlock());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
