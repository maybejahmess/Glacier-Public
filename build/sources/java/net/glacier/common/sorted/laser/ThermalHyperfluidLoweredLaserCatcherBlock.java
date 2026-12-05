package net.glacier.common.sorted.laser;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;

import javax.annotation.Nullable;
import java.util.List;

/** Lowered full-block marker block for Thermal Hyperfluid laser catchers. */
public class ThermalHyperfluidLoweredLaserCatcherBlock extends LoweredLaserCatcherBlock {
    public ThermalHyperfluidLoweredLaserCatcherBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader,
                                List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_laser_catcher_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_laser_catcher_3"));
        list.add(new TranslationTextComponent("tooltip.glacier.lowered_laser_wrench_rotation"));
    }
}
