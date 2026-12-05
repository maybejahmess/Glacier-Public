package net.glacier.item;

import net.minecraft.block.Block;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** Block item wrapper so Clipbrush Zone uses Glacier's standard CTRL tooltip. */
public class ClipbrushZoneItem extends BlockItem {
    public ClipbrushZoneItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        tooltip.add(new TranslationTextComponent("tooltip.glacier.clipbrush_zone_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.clipbrush_zone_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.clipbrush_zone_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.clipbrush_zone_4"));
    }
}
