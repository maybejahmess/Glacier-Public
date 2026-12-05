package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.laser.LaserAntlineUtil;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ensures Antline faces mounted directly on a full-block laser element cannot survive its removal. */
@Mixin(AbstractBlock.class)
public abstract class LaserElementAntlineSupportCleanupMixin {
    @Inject(method = "onRemove", at = @At("HEAD"))
    private void glacier$removeMountedAntlineFace(BlockState state,
                                                   World world,
                                                   BlockPos pos,
                                                   BlockState newState,
                                                   boolean moving,
                                                   CallbackInfo ci) {
        if (world == null || world.isClientSide || state == null || newState == null
                || state.getBlock() == newState.getBlock()) {
            return;
        }

        Block block = state.getBlock();
        // Glacier's own full-block emitter/catcher already call this helper from their onRemove.
        // PortalMod's original laser blocks inherit this removal callback. In 1.16.5 the callback
        // is declared on AbstractBlock rather than Block, so the mixin must target AbstractBlock.
        if (block instanceof net.portalmod.common.sorted.laser.LaserEmitterBlock
                || block instanceof net.portalmod.common.sorted.laser.LaserCatcherBlock) {
            LaserAntlineUtil.removeAntlinesMountedOnLaserBlock(world, pos);
        }
    }
}
