package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AntlineBlock.class, remap = false)
public abstract class AntlineDisabledMixin {
    /** Disabled Antlines are electrically dead but still physically connect. */
    @Inject(method = "recursiveSignalChain", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledRecursive(World world, AntlineTileEntity.Side side, BlockPos pos,
                                           Direction originDirection, boolean active, int depth, CallbackInfo ci) {
        if (TestElementDisableConfiguration.isDisabled(world.getBlockState(pos))) {
            if (side != null) side.setActive(false);
            ci.cancel();
        }
    }
}
