package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.init.ItemInit;
import net.glacier.item.HammerItem;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.HeldCubeItemConfiguration;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Main Hammer routing for functional Cubes. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HammerCubeInteractionEventHandler {
    private HammerCubeInteractionEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event == null) return;
        PlayerEntity player = event.getPlayer();
        Entity rawTarget = event.getTarget();
        Hand hand = event.getHand();
        if (player == null || hand == null || !(rawTarget instanceof LivingEntity)) return;
        // Portal Gun + offhand Hammer is reserved for the Portal Gun lock GUI.
        if (PortalGunHammerConfiguration.isConfigurationCombo(player)) return;

        ItemStack stack = player.getItemInHand(hand);
        Hand hammerHand = hand;

        // A Cube/native main-hand interaction can prevent Minecraft from ever reaching the offhand item callback.
        if (!(stack.getItem() instanceof HammerItem) && hand == Hand.MAIN_HAND) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof HammerItem) {
                stack = offhand;
                hammerHand = Hand.OFF_HAND;
            }
        }
        if (!(stack.getItem() instanceof HammerItem)) return;

        ActionResultType result = ((HammerItem)stack.getItem()).handleLivingEntityInteraction(
                stack, player, (LivingEntity)rawTarget, hammerHand);
        if (result == ActionResultType.PASS) return;

        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        handlePortableCube(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        handlePortableCube(event);
    }

    private static void handlePortableCube(PlayerInteractEvent event) {
        if (event == null || event.getHand() != Hand.MAIN_HAND) return;
        PlayerEntity player = event.getPlayer();
        if (player == null) return;
        if (PortalGunHammerConfiguration.isConfigurationCombo(player)) return;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        Hand cubeHand = null;
        if (off.getItem() == ItemInit.HAMMER.get() && HeldCubeItemConfiguration.isConfigurableItem(main)) {
            cubeHand = Hand.MAIN_HAND;
        } else if (main.getItem() == ItemInit.HAMMER.get() && HeldCubeItemConfiguration.isConfigurableItem(off)) {
            cubeHand = Hand.OFF_HAND;
        }
        if (cubeHand == null) return;

        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openHeldCubeItemHammer((ServerPlayerEntity)player, cubeHand);
        }
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }
}
