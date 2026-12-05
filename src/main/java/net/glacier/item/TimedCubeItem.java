package net.glacier.item;

import net.glacier.util.CubeTimerConfig;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Generic Copy/Battery Cube item whose name reflects pick-block timer NBT. */
public class TimedCubeItem extends GlacierCubeItem {
    private final boolean battery;
    private final String baseName;

    public TimedCubeItem(Supplier<? extends EntityType<?>> entityTypeSupplier, String descriptionId,
                         String baseName, boolean battery, Item.Properties properties) {
        super(entityTypeSupplier, descriptionId, baseName, properties);
        this.battery = battery;
        this.baseName = baseName;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (this.battery) BasicCubeTooltip.addBatteryCubeTooltip(tooltip);
        else super.appendHoverText(stack, world, tooltip, flag);
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        CubeTimerConfig.TimerItemInfo info = CubeTimerConfig.readItemInfo(stack, this.battery);
        if (info == null) return new StringTextComponent(this.baseName);
        return new StringTextComponent(info.permanent
                ? "Permanent " + this.baseName
                : info.seconds + "s " + this.baseName);
    }
}
