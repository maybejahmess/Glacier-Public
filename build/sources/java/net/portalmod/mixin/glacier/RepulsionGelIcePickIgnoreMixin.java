package net.portalmod.mixin.glacier;

import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.gel.RepulsionGelBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents blue gel from bouncing Cubes configured to ignore Gels. */
@Mixin(value = RepulsionGelBlock.class, remap = false)
public abstract class RepulsionGelIcePickIgnoreMixin {
    @Inject(
            method = "calculateBounce(Lnet/minecraft/world/World;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true, require = 1, remap = false
    )
    private static void glacier$ignoreRepulsionGel(World world, BlockState state, BlockPos pos,
                                                    Entity entity, CallbackInfo ci) {
        if (IcePickConfig.ignoresGels(entity)) ci.cancel();
    }
}
