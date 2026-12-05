package net.portalmod.mixin.glacier.client;

import net.glacier.util.CubeLockdown;
import net.minecraft.entity.Entity;
import net.portalmod.common.entities.TestElementEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client ray-target gate matching the server pickup restriction. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementDisablePickupClientMixin {
    @Inject(method = "isHoldable(Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"),
            cancellable = true, remap = false)
    private static void glacier$applyLocalIcePickPickupRestriction(Entity entity,
                                                                   CallbackInfoReturnable<Boolean> cir) {
        if (!CubeLockdown.isCommandElement(entity)) return;

        // An entity already being carried must remain visible to PortalMod's observer path.
        if (entity.isPassenger()) return;
        if (CubeLockdown.blocksOrdinaryPickup(entity)) cir.setReturnValue(false);
    }
}
