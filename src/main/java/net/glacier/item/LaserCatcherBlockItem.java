package net.glacier.item;

import net.glacier.util.DyeableStarterNames;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

/** BlockItem with a 1.16.5-compatible Java item renderer for the Laser Catcher. */
public class LaserCatcherBlockItem extends BlockItem {
    public LaserCatcherBlockItem(Block block, Item.Properties properties) {
        super(block, ServerSafeItemRendererProperties.withClientItemRenderer(properties, "net.glacier.client.render.laser.LaserCatcherItemRenderer"));
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        ITextComponent override = DyeableStarterNames.getOverrideName(this);
        return override != null ? override : super.getName(stack);
    }

}
