package net.portalmod.mixin.glacier.client;

import net.glacier.client.LaserSearchAliasClientEvents;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Directly extends the tooltip text that Minecraft feeds into the creative inventory search tree. */
@Mixin(ItemStack.class)
public abstract class ItemStackLaserSearchAliasMixin {

    @Inject(
            method = "getTooltipLines(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/client/util/ITooltipFlag;)Ljava/util/List;",
            at = @At("RETURN")
    )
    private void glacier$addLaserCreativeSearchAlias(PlayerEntity player, ITooltipFlag flags,
                                                      CallbackInfoReturnable<List<ITextComponent>> cir) {
        if (player == null) {
            LaserSearchAliasClientEvents.addAliasIfNeeded((ItemStack) (Object) this, cir.getReturnValue());
        }
    }
}
