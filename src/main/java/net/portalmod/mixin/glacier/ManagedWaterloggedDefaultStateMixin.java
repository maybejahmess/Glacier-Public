package net.portalmod.mixin.glacier;

import net.glacier.util.ManagedWaterlogging;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Normalizes the default state of every managed waterloggable PortalMod device. */
@Mixin(Block.class)
public abstract class ManagedWaterloggedDefaultStateMixin {
    @ModifyVariable(
            method = "registerDefaultState",
            at = @At("HEAD"),
            argsOnly = true
    )
    private BlockState glacier$defaultManagedBlocksToDry(BlockState state) {
        Block self = (Block)(Object)this;
        if (state == null) return null;
        if (ManagedWaterlogging.isManaged(self) && state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        if (TestElementDisableConfiguration.supportsBlock(self)) {
            if (state.hasProperty(TestElementDisableConfiguration.DISABLED)) {
                state = state.setValue(TestElementDisableConfiguration.DISABLED, false);
            }
            if (state.hasProperty(TestElementDisableConfiguration.VISUALLY_DISABLED)) {
                state = state.setValue(TestElementDisableConfiguration.VISUALLY_DISABLED, false);
            }
        }
        return state;
    }
}
