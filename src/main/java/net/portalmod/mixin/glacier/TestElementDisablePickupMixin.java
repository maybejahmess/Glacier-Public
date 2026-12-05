package net.portalmod.mixin.glacier;

import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.portalmod.common.entities.TestElementEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Server-side pickup gate for Disable and Ungrabbable. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementDisablePickupMixin {
    @Inject(method = "pickUp(Lnet/minecraft/entity/player/PlayerEntity;)Z", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void glacier$applyIcePickPickupRestriction(PlayerEntity player,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (CubeLockdown.blocksOrdinaryPickup((Entity)(Object)this)) cir.setReturnValue(false);
    }
}
