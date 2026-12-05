package net.portalmod.mixin.glacier;

import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonBlock;
import net.glacier.common.sorted.button.CubeSuperButtonBlock;
import net.glacier.common.sorted.sendificator.SendificatorBlock;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps Button-ignore main and makes Cube#isActive use the real model body when model collision is enabled. */
@Mixin(value = Cube.class, remap = false)
public abstract class CubeButtonIgnoreStateMixin {
    @Inject(method = "isActive()Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$ignoreButtonActivation(CallbackInfoReturnable<Boolean> cir) {
        if (IcePickConfig.ignoresButtons((Cube)(Object)this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isActive()Z", at = @At("RETURN"), cancellable = true, require = 1)
    private void glacier$modelButtonActivation(CallbackInfoReturnable<Boolean> cir) {
        Cube cube = (Cube)(Object)this;
        if (cir.getReturnValueZ() || IcePickConfig.ignoresButtons(cube) || cube.level == null) {
            return;
        }

        // The vanilla PortalMod Storage/Companion glow layers call Cube#isActive() directly.
        // Extend that exact runtime method with Sendificator contact instead of relying on a
        // duplicate source-side Cube class being the one the classloader happens to choose.
        // This makes a cube sitting on a Sendificator use the same orange ACTIVE glow path as
        // a cube sitting on an active Super Button.
        AxisAlignedBB cubeBounds = cube.getBoundingBox();
        // Candidate lookup gets only a microscopic numerical allowance. The actual Sendificator
        // trigger is NOT inflated: side-by-side cubes must stay inactive.
        final double sendificatorLookupEpsilon = 0.001D;
        int sendMinX = MathHelper.floor(cubeBounds.minX - sendificatorLookupEpsilon);
        int sendMinY = MathHelper.floor(cubeBounds.minY - sendificatorLookupEpsilon);
        int sendMinZ = MathHelper.floor(cubeBounds.minZ - sendificatorLookupEpsilon);
        int sendMaxX = MathHelper.floor(cubeBounds.maxX + sendificatorLookupEpsilon);
        int sendMaxY = MathHelper.floor(cubeBounds.maxY + sendificatorLookupEpsilon);
        int sendMaxZ = MathHelper.floor(cubeBounds.maxZ + sendificatorLookupEpsilon);

        for (int x = sendMinX; x <= sendMaxX; x++) {
            for (int y = sendMinY; y <= sendMaxY; y++) {
                for (int z = sendMinZ; z <= sendMaxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = cube.level.getBlockState(pos);
                    if (state.getBlock() instanceof CubeSuperButtonBlock
                            && state.getValue(SuperButtonBlock.ACTIVE)) {
                        AxisAlignedBB trigger = ((CubeSuperButtonBlock)state.getBlock()).getTrigger(state, pos);
                        if (trigger.intersects(cubeBounds)) {
                            cir.setReturnValue(true);
                            return;
                        }
                    }
                    if (state.getBlock() instanceof CubeSpecificSuperButtonBlock
                            && state.getValue(SuperButtonBlock.ACTIVE)) {
                        AxisAlignedBB trigger = ((CubeSpecificSuperButtonBlock)state.getBlock()).getTrigger(state, pos);
                        if (trigger.intersects(cubeBounds)) {
                            cir.setReturnValue(true);
                            return;
                        }
                    }
                    if (state.getBlock() instanceof SendificatorBlock) {
                        AxisAlignedBB trigger = ((SendificatorBlock)state.getBlock()).getCubeTrigger(state, pos);
                        if (trigger != null && trigger.intersects(cubeBounds)) {
                            cir.setReturnValue(true);
                            return;
                        }
                    }
                }
            }
        }

        if (!ModelCubeCollisionProfiles.usesModelCollision(cube)) {
            return;
        }

        AxisAlignedBB bounds = ModelCubeCollisionResolver.getPhysicalBounds(cube);
        if (bounds == null) return;
        final double tolerance = 0.025D;

        int minX = MathHelper.floor(bounds.minX - tolerance);
        int minY = MathHelper.floor(bounds.minY - tolerance);
        int minZ = MathHelper.floor(bounds.minZ - tolerance);
        int maxX = MathHelper.floor(bounds.maxX + tolerance);
        int maxY = MathHelper.floor(bounds.maxY + tolerance);
        int maxZ = MathHelper.floor(bounds.maxZ + tolerance);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = cube.level.getBlockState(pos);
                    if (!(state.getBlock() instanceof SuperButtonBlock)
                            || !state.getValue(SuperButtonBlock.ACTIVE)) {
                        continue;
                    }
                    AxisAlignedBB trigger = ((SuperButtonBlock)state.getBlock()).getTrigger(state, pos);
                    if (ModelCubeCollisionResolver.isPhysicalBodyTouching(cube, trigger, tolerance)) {
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }
    }
}
