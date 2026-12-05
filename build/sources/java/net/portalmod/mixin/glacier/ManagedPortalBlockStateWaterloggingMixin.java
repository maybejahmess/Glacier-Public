package net.portalmod.mixin.glacier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.IWaterLoggable;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.glacier.util.TestElementDisableConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds WATERLOGGED to the supported PortalMod surface devices. */
@Mixin(targets = {
        "net.portalmod.common.sorted.antline.indicator.AntlineDevice",
        "net.portalmod.common.sorted.button.SuperButtonBlock",
        "net.portalmod.common.sorted.button.StandingButtonBlock",

        // Glacier laser devices.
        "net.glacier.common.sorted.laser.LaserEmitterBlock",
        "net.glacier.common.sorted.laser.LaserCatcherBlock",
        "net.glacier.common.sorted.laser.LaserRelayBlock"
}, remap = false)
public abstract class ManagedPortalBlockStateWaterloggingMixin implements IWaterLoggable {
    @Inject(
            method = {"createBlockStateDefinition", "func_206840_a"},
            at = @At("TAIL"),
            require = 1,
            remap = false
    )
    private void glacier$addWaterloggedProperty(StateContainer.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(BlockStateProperties.WATERLOGGED);
        Block self = (Block)(Object)this;
        if (TestElementDisableConfiguration.shouldHaveDisabledProperty(self)) {
            builder.add(TestElementDisableConfiguration.DISABLED, TestElementDisableConfiguration.VISUALLY_DISABLED);
        }
    }
}
