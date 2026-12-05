package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.laser.LaserRelayBlock;
import net.glacier.common.sorted.laser.WallLaserCatcherBlock;
import net.glacier.common.sorted.laser.WallLaserEmitterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Direct client-side chunk face culling for Laser Relay support faces. */
@Mixin(Block.class)
public abstract class LaserRelaySupportFaceCullMixin {

    /* This is the shouldRenderFace descriptor that exists in this Forge/Loom 1.16.5 mapping. */
    @Inject(
            method = "shouldRenderFace(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void glacier$hideRelaySupportFace(BlockState state, IBlockReader world, BlockPos pos,
                                                     Direction face, CallbackInfoReturnable<Boolean> cir) {
        BlockPos adjacentPos = pos.relative(face);
        if (shouldHideSupportFace(world, pos, face, adjacentPos)) {
            cir.setReturnValue(false);
        }
    }

    private static boolean shouldHideSupportFace(IBlockReader world, BlockPos supportPos, Direction renderedFace, BlockPos adjacentPos) {
        if (world == null || supportPos == null || renderedFace == null || adjacentPos == null) {
            return false;
        }

        BlockState relayState = world.getBlockState(adjacentPos);
        if (!(relayState.getBlock() instanceof LaserRelayBlock)
                && !(relayState.getBlock() instanceof WallLaserEmitterBlock)
                && !(relayState.getBlock() instanceof WallLaserCatcherBlock)) {
            return false;
        }

        Direction relayFacing = relayState.getValue(LaserRelayBlock.FACING);

        /* Be strict: only hide the one true support block face directly behind the relay's mounted side. */
        BlockPos expectedSupportPos = adjacentPos.relative(relayFacing.getOpposite());
        return supportPos.equals(expectedSupportPos) && renderedFace == relayFacing;
    }
}
