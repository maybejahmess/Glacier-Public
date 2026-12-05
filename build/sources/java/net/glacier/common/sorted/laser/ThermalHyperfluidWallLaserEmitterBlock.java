package net.glacier.common.sorted.laser;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;

import javax.annotation.Nullable;
import java.util.List;

/** Wall/protruding marker block for Thermal Hyperfluid laser emitters. */
public class ThermalHyperfluidWallLaserEmitterBlock extends WallLaserEmitterBlock {
    public ThermalHyperfluidWallLaserEmitterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable IBlockReader blockReader,
                                List<ITextComponent> list, ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            list.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }

        list.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_laser_emitter_1"));
        list.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_laser_emitter_2"));
        list.add(new TranslationTextComponent("tooltip.glacier.hyperfluid_laser_emitter_3"));
        list.add(new TranslationTextComponent("tooltip.glacier.laser_emitter_6"));
        if (isLoweredEmitterBlock()) {
            list.add(new TranslationTextComponent("tooltip.glacier.lowered_laser_wrench_rotation"));
        }
    }
}
