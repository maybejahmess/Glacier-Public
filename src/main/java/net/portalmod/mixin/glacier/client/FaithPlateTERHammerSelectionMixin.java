package net.portalmod.mixin.glacier.client;

import net.glacier.init.ItemInit;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.portalmod.common.sorted.faithplate.FaithPlateTER;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * PortalMod's target preview checks specifically for its Wrench in both hands. While a Faith Plate
 * target is armed through Glacier, treat the Hammer as the Wrench for that render-only check so the
 * native parabola and target marker remain visible.
 */
@Mixin(value = FaithPlateTER.class, remap = false)
public abstract class FaithPlateTERHammerSelectionMixin {
    @Redirect(
            method = "renderPointedPath",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/item/ItemStack;getItem()Lnet/minecraft/item/Item;",
                    remap = true
            ),
            require = 0,
            remap = false
    )
    private Item glacier$treatHammerAsWrenchForTargetPreview(ItemStack stack) {
        Item item = stack.getItem();
        return item == ItemInit.HAMMER.get() ? net.portalmod.core.init.ItemInit.WRENCH.get() : item;
    }
}
