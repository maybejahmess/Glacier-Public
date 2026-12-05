package net.portalmod.common.sorted.secondaryinputindicator;

import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.glacier.util.LinkageIndicatorHelper;
import net.portalmod.common.sorted.antline.indicator.AntlineIndicatorBlock;

import javax.annotation.Nullable;
import java.util.List;

/** PortalMod indicator behavior with linked-emitter reach. */
public class LinkageIndicatorBlock extends AntlineIndicatorBlock {
    public LinkageIndicatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isActive(BlockState state) {
        return super.isActive(state);
    }

    @Override
    public void onAntlineActivation(boolean active, BlockState state, World world, BlockPos pos) {
        super.onAntlineActivation(active, state, world, pos);
        // Cache the physically linked custom-emitter group.
        LinkageIndicatorHelper.rebuildFromIndicator(world, pos);
    }


    @Override
    public void onRemove(BlockState state, World world, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            LinkageIndicatorHelper.removeIndicator(world, pos);
        }
        super.onRemove(state, world, pos, newState, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable IBlockReader reader,
                                List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linkage_indicator_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linkage_indicator_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linkage_indicator_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linkage_indicator_4"));
    }
}
