package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets PortalMod's Wrench confirm Glacier Clipbrush boundary corners exactly like a normal Trigger. */
@Mixin(value = WrenchItem.class, remap = false)
public abstract class WrenchClipbrushSelectionMixin {
    @Inject(method = {"use", "func_77659_a"}, at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void glacier$confirmClipbrushSelection(World world, PlayerEntity player, Hand hand,
                                                    CallbackInfoReturnable<ActionResult<ItemStack>> cir) {
        if (!world.isClientSide || !ClipbrushZoneSelectionClient.isSelecting()) return;

        WrenchItem.playUseSound(player, world, player.position());
        ClipbrushZoneSelectionClient.confirmSelection();
        cir.setReturnValue(ActionResult.success(player.getItemInHand(hand)));
    }
}
