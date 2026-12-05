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

/** Glacier tooltip wrapper around PortalMod's standard GelContainer mechanics. */
public class AdhesionGelContainerItem extends GelContainer {
    public AdhesionGelContainerItem(Block block, Item.Properties properties, int color) {
        super(block, properties, color);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world,
                                List<ITextComponent> tooltip, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        tooltip.add(new TranslationTextComponent("tooltip.glacier.adhesion_gel_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.adhesion_gel_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.adhesion_gel_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.adhesion_gel_4"));
    }
}
