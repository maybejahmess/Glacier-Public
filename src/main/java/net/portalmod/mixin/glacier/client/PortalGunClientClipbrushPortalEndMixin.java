package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portalgun.PortalGunClient;
import net.portalmod.core.config.PortalModConfigManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Supplies the effective portal color while PortalGunClient resolves a real portal click. */
@Mixin(value = PortalGunClient.class, remap = false)
public abstract class PortalGunClientClipbrushPortalEndMixin {
    @Inject(method = "shootPortal", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void glacier$beginClipbrushPortalEnd(PortalEnd requestedEnd, CallbackInfo ci) {
        PortalEnd effectiveEnd = requestedEnd;
        PlayerEntity player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack gun = player.getMainHandItem();
            int bit = requestedEnd == PortalEnd.PRIMARY
                    ? PortalGunHammerConfiguration.PRIMARY : PortalGunHammerConfiguration.SECONDARY;
            if (PortalGunHammerConfiguration.hasExplicitFireMask(gun)
                    && !PortalGunHammerConfiguration.isShotAllowed(gun, bit)) {
                ci.cancel();
                return;
            }
            CompoundNBT nbt = gun.getTag();
            if (nbt != null && nbt.contains("Locked")
                    && nbt.getString("Locked").equals(requestedEnd == PortalEnd.PRIMARY ? "Left" : "Right")
                    && !PortalModConfigManager.SEPARATE_GUN.get()) {
                effectiveEnd = requestedEnd.other();
            }
        }
        ClipbrushZoneManager.beginPortalShot(effectiveEnd);
    }

    @Inject(method = "shootPortal", at = @At("RETURN"), require = 1, remap = false)
    private void glacier$endClipbrushPortalEnd(PortalEnd requestedEnd, CallbackInfo ci) {
        ClipbrushZoneManager.endPortalShot();
    }
}
