package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.portalmod.common.sorted.door.ChamberDoorBlock;
import net.portalmod.common.sorted.door.ChamberDoorTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChamberDoorTileEntity.class, remap = false)
public abstract class ChamberDoorDisabledMixin {
    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, remap = true)
    private void glacier$disabledDoor(CallbackInfo ci) {
        ChamberDoorTileEntity self = (ChamberDoorTileEntity)(Object)this;
        BlockState state = self.getBlockState();
        if (!TestElementDisableConfiguration.isDisabled(state)) return;
        if (self.getLevel() != null && state.getBlock() instanceof ChamberDoorBlock
                && state.hasProperty(ChamberDoorBlock.OPEN) && state.getValue(ChamberDoorBlock.OPEN)) {
            ((ChamberDoorBlock)state.getBlock()).setOpen(false, state, self.getLevel(), self.getBlockPos());
        }
        ci.cancel();
    }
}
