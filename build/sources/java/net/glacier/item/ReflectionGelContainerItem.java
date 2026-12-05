package net.glacier.item;

import net.minecraft.block.Block;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.portalmod.common.sorted.gel.container.GelContainer;

import javax.annotation.Nullable;
import java.util.List;

/** Glacier wrapper for PortalMod's gel container. */
public class ReflectionGelContainerItem extends GelContainer {
    public ReflectionGelContainerItem(Block block, Item.Properties properties, int color) {
        super(block, properties, color);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.reflection_gel_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.reflection_gel_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.reflection_gel_3"));
    }
}
