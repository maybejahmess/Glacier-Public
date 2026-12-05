package net.portalmod.mixin.glacier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.IWaterLoggable;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.glacier.util.TestElementDisableConfiguration;
import net.portalmod.common.sorted.antline.AntlineBlock;
import org.spongepowered.asm.mixin.Mixin;

/** Adds a real WATERLOGGED state to PortalMod's plain antline block. */
@Mixin(value = AntlineBlock.class, remap = false)
public abstract class AntlineBlockWaterloggingMixin extends Block implements IWaterLoggable {
    protected AntlineBlockWaterloggingMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.WATERLOGGED, TestElementDisableConfiguration.DISABLED, TestElementDisableConfiguration.VISUALLY_DISABLED);
    }
}
