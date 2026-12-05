package net.portalmod.mixin.glacier.client;

import net.glacier.init.ItemInit;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.portalmod.common.sorted.faithplate.FaithPlateTER;
import net.portalmod.common.sorted.trigger.TriggerSelectionClient;
import net.portalmod.core.event.CommonEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keeps PortalMod's native Trigger/Faith Plate selectors alive while they are being driven by Glacier's Hammer. */
@Mixin(CommonEvents.class)
public abstract class CommonEventsHammerTriggerSelectionMixin {
    @Redirect(
            method = "onPlayerTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerInventory;getSelected()Lnet/minecraft/item/ItemStack;"
            )
    )
    private static ItemStack glacier$keepNativeSelectionWithHammer(PlayerInventory inventory) {
        ItemStack selected = inventory.getSelected();
        if (TriggerSelectionClient.isSelecting() || FaithPlateTER.selected != null) {
            boolean hammerSelected = selected.getItem() == ItemInit.HAMMER.get();
            boolean hammerOffhand = Minecraft.getInstance().player != null
                    && Minecraft.getInstance().player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
            if (hammerSelected || hammerOffhand) {
                return new ItemStack(net.portalmod.core.init.ItemInit.WRENCH.get());
            }
        }
        return selected;
    }
}
