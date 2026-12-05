package net.portalmod.mixin.glacier;

import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portalgun.PortalGun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glacier's authoritative per-shot fire mask for PortalMod Portal Guns. */
@Mixin(value = PortalGun.class, remap = false)
public abstract class PortalGunChannelLockMixin {
    @Inject(method = "placePortal", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void glacier$blockLockedShot(PlayerEntity player, World level, PortalEnd end,
                                                ItemStack gun, BlockRayTraceResult ray, CallbackInfo ci) {
        int bit = end == PortalEnd.PRIMARY
                ? PortalGunHammerConfiguration.PRIMARY : PortalGunHammerConfiguration.SECONDARY;
        if (PortalGunHammerConfiguration.hasExplicitFireMask(gun)
                && !PortalGunHammerConfiguration.isShotAllowed(gun, bit)) {
            ci.cancel();
        }
    }
}
