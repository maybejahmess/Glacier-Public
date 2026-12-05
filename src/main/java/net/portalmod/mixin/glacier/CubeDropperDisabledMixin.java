package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CubeDropperTileEntity.class, remap = false)
public abstract class CubeDropperDisabledMixin {
    @Shadow public int openTicks;
    @Shadow public boolean wasActive;

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, remap = true)
    private void glacier$disabledDropperTick(CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        BlockState state = self.getBlockState();
        if (!TestElementDisableConfiguration.isDisabled(state)) return;
        if (self.getLevel() != null && state.getBlock() instanceof CubeDropperBlock
                && state.hasProperty(CubeDropperBlock.OPEN) && state.getValue(CubeDropperBlock.OPEN)) {
            ((CubeDropperBlock)state.getBlock()).setOpen(false, state, self.getLevel(), self.getBlockPos());
        }
        this.openTicks = 0;
        this.wasActive = false;
        ci.cancel();
    }
}
