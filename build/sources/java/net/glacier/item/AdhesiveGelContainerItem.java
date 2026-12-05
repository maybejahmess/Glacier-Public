package net.glacier.item;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

/** @deprecated Source-compatibility wrapper for source trees. */
@Deprecated
public class AdhesiveGelContainerItem extends CohesionGelContainerItem {
    public AdhesiveGelContainerItem(Block block, Item.Properties properties, int color) {
        super(block, properties, color);
    }
}
