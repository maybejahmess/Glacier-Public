package net.portalmod.mixin.glacier;

import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds Glacier's persistent disabled bit to supported PortalMod test elements. */
@Mixin(targets = {
        "net.portalmod.common.sorted.cubedropper.CubeDropperBlock",
        "net.portalmod.common.sorted.faithplate.FaithPlateBlock",
        "net.portalmod.common.sorted.door.ChamberDoorBlock"
}, remap = false)
public abstract class TestElementBlockStateMixin {
    @Inject(method = {"createBlockStateDefinition", "func_206840_a"}, at = @At("TAIL"), remap = false)
    private void glacier$addDisabled(StateContainer.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(TestElementDisableConfiguration.DISABLED, TestElementDisableConfiguration.VISUALLY_DISABLED);
    }
}
