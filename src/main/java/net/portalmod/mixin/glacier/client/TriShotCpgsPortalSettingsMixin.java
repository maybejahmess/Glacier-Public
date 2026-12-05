package net.portalmod.mixin.glacier.client;

import net.glacier.client.compat.CustomizablePortalGunSkinsCompat;
import net.glacier.client.compat.TriShotCpgsSettings;
import net.portalmod.common.sorted.portal.PortalEnd;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Glacier's Tri-Shot appearance snapshot current when CPGS skin settings change. */
@Pseudo
@Mixin(targets = "com.openai.portalmodskinsearch.portal.PortalSkinSettings", remap = false)
public abstract class TriShotCpgsPortalSettingsMixin {
    @Inject(method = "setSkinId", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$skinChanged(PortalEnd end, String skinId, CallbackInfo ci) {
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }

    @Inject(method = "setBoth", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$bothSkinsChanged(String skinId, CallbackInfo ci) {
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }

    @Inject(method = "clear", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$clearTertiary(CallbackInfo ci) {
        TriShotCpgsSettings.clearTertiarySkin();
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }
}
