package net.portalmod.common.sorted.secondaryinputindicator;

import net.glacier.util.LinkageIndicatorHelper;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** Dual Input Indicator behavior plus Linkage Indicator reach. */
public class LinkedDualInputIndicatorBlock extends DualInputIndicatorBlock {
    public LinkedDualInputIndicatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onAntlineActivation(boolean active, BlockState state, World world, BlockPos pos) {
        super.onAntlineActivation(active, state, world, pos);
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
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_5"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_6"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.linked_dual_input_indicator_7"));
    }
}
