package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.item.TriShotPortalGun;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.portalgun.PortalGun;

/** Adds the physical Portal Gun channel to stock Portal Gun tooltips without mixin-name risk. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PortalGunChannelTooltipHandler {
    private PortalGunChannelTooltipHandler() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof PortalGun) || stack.getItem() instanceof TriShotPortalGun) return;
        String channel = PortalGunHammerConfiguration.channelForDisplay(stack);
        event.getToolTip().add(new StringTextComponent("Channel: " + (channel.isEmpty() ? "Unassigned" : channel))
                .withStyle(channel.isEmpty() ? TextFormatting.DARK_GRAY : TextFormatting.AQUA));
    }
}
