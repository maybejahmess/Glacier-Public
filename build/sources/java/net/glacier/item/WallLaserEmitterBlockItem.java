package net.glacier.item;

import net.glacier.util.DyeableStarterNames;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

public class WallLaserEmitterBlockItem extends BlockItem {
    public WallLaserEmitterBlockItem(Block block, Item.Properties properties) {
        super(block, ServerSafeItemRendererProperties.withClientItemRenderer(properties, "net.glacier.client.render.laser.WallLaserEmitterItemRenderer"));
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        ITextComponent override = DyeableStarterNames.getOverrideName(this);
        return override != null ? override : super.getName(stack);
    }

}
