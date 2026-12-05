package net.glacier.item;

import net.glacier.util.DyeableStarterNames;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

/** BlockItem using the current full-block Laser Emitter Java models in inventory and hand views instead of the obsolete baked block-model item geometry. */
public class LaserEmitterBlockItem extends BlockItem {
    public LaserEmitterBlockItem(Block block, Item.Properties properties) {
        super(block, ServerSafeItemRendererProperties.withClientItemRenderer(
                properties,
                "net.glacier.client.render.laser.LaserEmitterItemRenderer"));
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        ITextComponent override = DyeableStarterNames.getOverrideName(this);
        return override != null ? override : super.getName(stack);
    }
}
