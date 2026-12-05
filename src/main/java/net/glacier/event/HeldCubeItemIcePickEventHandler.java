package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.init.ItemInit;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.HeldCubeItemConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Makes portable Ice Pick Cube editing main before a Cube spawn egg can consume the right-click. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HeldCubeItemIcePickEventHandler {
    private HeldCubeItemIcePickEventHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        handle(event);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        handle(event);
    }

    private static void handle(PlayerInteractEvent event) {
        if (event == null || event.getHand() != Hand.MAIN_HAND) return;
        PlayerEntity player = event.getPlayer();
        if (player == null) return;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        Hand cubeHand = null;

        if (off.getItem() == ItemInit.ICE_PICK.get()
                && HeldCubeItemConfiguration.isIcePickConfigurableItem(main)) {
            cubeHand = Hand.MAIN_HAND;
        } else if (main.getItem() == ItemInit.ICE_PICK.get()
                && HeldCubeItemConfiguration.isIcePickConfigurableItem(off)) {
            cubeHand = Hand.OFF_HAND;
        }

        if (cubeHand == null) return;

        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openHeldCubeItemIcePick((ServerPlayerEntity)player, cubeHand);
        }

        // Prevent the spawn egg from placing/spawning the Cube while the editor is being opened.
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }
}
