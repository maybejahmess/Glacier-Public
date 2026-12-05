package net.glacier.item;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

/** @deprecated Source-compatibility wrapper for pre-source trees. */
@Deprecated
public class StickyGelContainerItem extends CohesionGelContainerItem {
    public StickyGelContainerItem(Block block, Item.Properties properties, int color) {
        super(block, properties, color);
    }
}
