package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restores/schedules contained water for the supported surface-device family. */
@Mixin(World.class)
public abstract class ManagedWaterloggedWorldSetBlockMixin {
    @Inject(
            method = "setBlock(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void glacier$restoreManagedDeviceWater(BlockPos pos, BlockState incoming, int flags,
                                                    CallbackInfoReturnable<Boolean> cir) {
        World world = (World)(Object)this;
        BlockState current = world.getBlockState(pos);

        if (incoming.isAir()
                && ManagedWaterlogging.isManaged(current.getBlock())
                && ManagedWaterlogging.isWaterlogged(current)) {
            cir.setReturnValue(world.setBlock(pos, Blocks.WATER.defaultBlockState(), flags));
        }
    }

    @Inject(
            method = "setBlock(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z",
            at = @At("RETURN")
    )
    private void glacier$scheduleManagedWater(BlockPos pos, BlockState incoming, int flags,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        World world = (World)(Object)this;
        BlockState current = world.getBlockState(pos);
        if (ManagedWaterlogging.isManaged(current.getBlock()) && ManagedWaterlogging.isWaterlogged(current)) {
            ManagedWaterlogging.scheduleWater(world, pos);
        }
    }
}
