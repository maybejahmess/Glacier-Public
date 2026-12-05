package net.portalmod.mixin.glacier.client;

import net.glacier.init.ItemInit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.trigger.TriggerTER;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets PortalMod's Trigger boundary render while the Hammer GUI's native selector is active. */
@Mixin(value = TriggerTER.class, remap = false)
public abstract class TriggerTERHammerVisibilityMixin {
    @Redirect(
            method = {
                    "render(Lnet/portalmod/common/sorted/trigger/TriggerTileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;II)V",
                    "func_225616_a_(Lnet/portalmod/common/sorted/trigger/TriggerTileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;II)V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/common/items/WrenchItem;holdingWrench(Lnet/minecraft/entity/Entity;)Z",
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private boolean glacier$showTriggerFieldForHammer(Entity entity) {
        if (WrenchItem.holdingWrench(entity)) return true;
        if (!(entity instanceof PlayerEntity)) return false;
        PlayerEntity player = (PlayerEntity)entity;
        return player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
    }
}
