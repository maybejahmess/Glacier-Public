package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.item.HammerItem;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.items.WrenchItem;

/** Opens Antline Indicator Allowed Outputs before PortalMod blocks consume Hammer right-click. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HammerTestElementInteractionEventHandler {
    private HammerTestElementInteractionEventHandler() { }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event == null || event.getHand() == null) return;
        PlayerEntity player = event.getPlayer();
        if (player == null || PortalGunHammerConfiguration.isConfigurationCombo(player)) return;

        ItemStack hammer = player.getItemInHand(event.getHand());
        if (!(hammer.getItem() instanceof HammerItem)) return;

        BlockPos clicked = event.getPos();
        if (!AntlineIndicatorOutputConfiguration.isIndicator(player.level.getBlockState(clicked))) return;

        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openIndicatorHammer((ServerPlayerEntity)player, player.level, clicked);
            WrenchItem.playUseSound(player.level, Vector3d.atCenterOf(clicked));
        }

        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }
}
