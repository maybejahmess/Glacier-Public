package net.glacier.common;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraft.fluid.FluidState;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.portalmod.common.sorted.cube.Cube;

/** Shared physical-fluid contact checks that use the Cube's model body. */
public final class CubeFluidContact {
    private CubeFluidContact() {
    }

    /** Vanilla isInLava() can miss a model-collision Cube resting exactly at the custom half-submerged buoyancy height. */
    public static boolean isTouchingLava(Cube cube) {
        if (cube == null || cube.level == null) return false;

        AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        AxisAlignedBB box = (physical == null ? cube.getBoundingBox() : physical).deflate(0.001D);
        if (box == null) return false;

        int minX = MathHelper.floor(box.minX);
        int maxX = MathHelper.floor(box.maxX);
        int minY = MathHelper.floor(box.minY) - 1;
        int maxY = MathHelper.floor(box.maxY);
        int minZ = MathHelper.floor(box.minZ);
        int maxZ = MathHelper.floor(box.maxZ);
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    FluidState state = cube.level.getFluidState(pos);
                    if (state == null || state.isEmpty() || !state.is(FluidTags.LAVA)) continue;

                    double surface = y + state.getHeight(cube.level, pos);
                    if (surface > box.minY + 0.001D && y < box.maxY - 0.001D) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
