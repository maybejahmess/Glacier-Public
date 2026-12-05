package net.glacier.client.compat;

import net.glacier.Glacier;
import net.glacier.item.TriShotPortalGun;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Publishes CPGS appearance for ordinary Portal Guns over Glacier's owner-keyed
 * Minecraft-server channel. Tri-Shot has its own three-end publisher.
 */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PortalGunCpgsSyncClient {
    private PortalGunCpgsSyncClient() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !CustomizablePortalGunSkinsCompat.isAvailable()) return;
        PlayerEntity player = Minecraft.getInstance().player;
        if (player == null) return;

        for (ItemStack stack : player.inventory.items) {
            remember(stack);
        }
        remember(player.getOffhandItem());
    }

    private static void remember(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        if (!(stack.getItem() instanceof PortalGun) || stack.getItem() instanceof TriShotPortalGun) return;
        PortalGun.getUUID(stack).ifPresent(CustomizablePortalGunSkinsCompat::rememberLocalPortalGunRoot);
    }
}
