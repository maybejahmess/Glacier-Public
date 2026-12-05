package net.portalmod.mixin.glacier.client;

import net.glacier.client.compat.CustomizablePortalGunSkinsCompat;
import net.glacier.client.compat.TriShotCpgsSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps all three Tri-Shot CPGS colors synchronized when CPGS settings change. */
@Pseudo
@Mixin(targets = "com.openai.portalmodskinsearch.config.PortalColorOverrideSettings", remap = false)
public abstract class TriShotCpgsPortalColorSettingsMixin {
    @Inject(method = "set", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$colorsChanged(int primaryRgb, int secondaryRgb, CallbackInfo ci) {
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }

    @Inject(method = "setEnabled", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$enabledChanged(boolean enabled, CallbackInfoReturnable<Boolean> cir) {
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }

    @Inject(method = "reset", at = @At("TAIL"), require = 0, remap = false)
    private static void glacier$resetTertiary(CallbackInfo ci) {
        TriShotCpgsSettings.resetTertiaryColor();
        CustomizablePortalGunSkinsCompat.onPortalSettingsChanged();
    }
}
