package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.item.IcePickItem;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;

/** Opens placed-element Ice Pick configuration before PortalMod's own block interaction can consume the right-click (buttons are the case). */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class IcePickTestElementInteractionEventHandler {
    private IcePickTestElementInteractionEventHandler() { }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event == null || event.getHand() == null) return;
        PlayerEntity player = event.getPlayer();
        if (player == null) return;

        ItemStack held = player.getItemInHand(event.getHand());
        if (!(held.getItem() instanceof IcePickItem)) return;

        BlockPos clicked = event.getPos();
        CubeDropperTileEntity dropper = CubeDropperStateHelper.findDropper(player.level, clicked);
        if (dropper != null) {
            if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openIcePick((ServerPlayerEntity)player, dropper);
            }
            event.setCancellationResult(ActionResultType.SUCCESS);
            event.setCanceled(true);
            return;
        }

        if (!TestElementDisableConfiguration.supports(player.level.getBlockState(clicked))) return;
        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openTestElementIcePick((ServerPlayerEntity)player, player.level, clicked);
        }
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }
}
