package net.glacier.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Battery Cube item. */
public class BatteryCubeItem extends GlacierCubeItem {
    public BatteryCubeItem(Supplier<? extends EntityType<?>> entityTypeSupplier,
                           String descriptionId,
                           String displayName,
                           Item.Properties properties) {
        super(entityTypeSupplier, descriptionId, displayName, properties);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable World world, List<ITextComponent> list, ITooltipFlag flag) {
        BasicCubeTooltip.addBatteryCubeTooltip(list);
    }
}
