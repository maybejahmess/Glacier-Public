package net.glacier.client.effect;

import net.glacier.Glacier;
import net.glacier.GlacierConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GlacierCommandEffectsClient {
    private static ScreenShakeType shakeType = ScreenShakeType.ROUGH;
    private static float shakeStrength;
    private static float shakeSpeed;
    private static int shakeTicksRemaining;
    private static int shakeTotalTicks;
    private static long shakeSeed;
    private static float smoothPitchOffset;
    private static float smoothYawOffset;
    private static float smoothRollOffset;
    private static long smoothLastFrameNanos;

    private static FadeDirection fadeDirection = FadeDirection.IN;
    private static FadeType fadeType = FadeType.FADE;
    private static int fadeRgb;
    private static int fadeTicksRemaining;
    private static int fadeTotalTicks;
    private static float fadeHeldAlpha;

    private GlacierCommandEffectsClient() {
    }

    public static void startScreenShake(int type, float strength, int ticks, float speed, long seed) {
        if (GlacierConfig.DISABLE_SCREEN_SHAKE.get()) {
            clearScreenShake();
            return;
        }
        shakeType = ScreenShakeType.fromNetworkId(type);
        shakeStrength = MathHelper.clamp(strength, 0.0F, 30.0F);
        shakeSpeed = MathHelper.clamp(speed, 0.05F, 10.0F);
        shakeTotalTicks = Math.max(1, ticks);
        shakeTicksRemaining = shakeTotalTicks;
        shakeSeed = seed;
        if (shakeType == ScreenShakeType.SMOOTH && smoothLastFrameNanos == 0L) {
            smoothPitchOffset = 0.0F;
            smoothYawOffset = 0.0F;
            smoothRollOffset = 0.0F;
        }
    }

    public static void startFade(int direction, int type, int ticks, int rgb) {
        FadeType requestedType = FadeType.fromNetworkId(type);
        if (requestedType == FadeType.FLASH && GlacierConfig.DISABLE_SCREEN_FLASH.get()) {
            return;
        }
        fadeType = requestedType;
        fadeDirection = fadeType == FadeType.FLASH ? FadeDirection.IN : FadeDirection.fromNetworkId(direction);
        fadeRgb = rgb & 0xFFFFFF;
        fadeTotalTicks = Math.max(1, ticks);
        fadeTicksRemaining = fadeTotalTicks;
        fadeHeldAlpha = fadeType == FadeType.FLASH || fadeDirection == FadeDirection.IN ? 1.0F : 0.0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        if (Minecraft.getInstance().level == null) {
            clear();
            return;
        }

        if (GlacierConfig.DISABLE_SCREEN_SHAKE.get()) {
            clearScreenShake();
        } else if (shakeTicksRemaining > 0) {
            shakeTicksRemaining--;
            if (shakeTicksRemaining <= 0 && shakeType == ScreenShakeType.ROUGH) {
                clearScreenShake();
            }
        }

        if (fadeType == FadeType.FLASH && GlacierConfig.DISABLE_SCREEN_FLASH.get()) {
            clearFade();
        } else if (fadeTicksRemaining > 0) {
            fadeTicksRemaining--;
            if (fadeTicksRemaining <= 0) {
                fadeHeldAlpha = fadeType == FadeType.FLASH ? 0.0F
                        : (fadeDirection == FadeDirection.OUT ? 1.0F : 0.0F);
                fadeTotalTicks = 0;
            }
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        if (GlacierConfig.DISABLE_SCREEN_SHAKE.get()) {
            clearScreenShake();
            return;
        }
        if (shakeTotalTicks <= 0 || shakeStrength <= 0.0F) {
            return;
        }

        float partial = Minecraft.getInstance().getFrameTime();
        float elapsed = (shakeTotalTicks - shakeTicksRemaining) + partial;
        float remaining = Math.max(0.0F, shakeTicksRemaining - partial);
        float envelope = remaining / (float)shakeTotalTicks;
        envelope *= envelope;

        double phase = shakeSeed * 0.017453292519943295D;
        double time = elapsed * shakeSpeed;
        float amount = shakeStrength * envelope;

        float targetPitch = (float)Math.sin(time * 2.65D + phase) * amount * 0.55F;
        float targetYaw = (float)Math.cos(time * 2.10D + phase * 0.7D) * amount * 0.35F;
        float targetRoll = (float)Math.sin(time * 3.15D + phase * 1.3D) * amount * 0.80F;

        if (shakeType == ScreenShakeType.SMOOTH) {
            long now = System.nanoTime();
            double deltaSeconds = smoothLastFrameNanos == 0L
                    ? 1.0D / 60.0D
                    : (now - smoothLastFrameNanos) / 1_000_000_000.0D;
            smoothLastFrameNanos = now;
            deltaSeconds = MathHelper.clamp(deltaSeconds, 1.0D / 240.0D, 0.05D);

            float smoothing = (float)(1.0D - Math.exp(-5.0D * deltaSeconds));
            smoothPitchOffset += (targetPitch - smoothPitchOffset) * smoothing;
            smoothYawOffset += (targetYaw - smoothYawOffset) * smoothing;
            smoothRollOffset += (targetRoll - smoothRollOffset) * smoothing;

            event.setPitch(event.getPitch() + smoothPitchOffset);
            event.setYaw(event.getYaw() + smoothYawOffset);
            event.setRoll(event.getRoll() + smoothRollOffset);

            if (shakeTicksRemaining <= 0
                    && Math.abs(smoothPitchOffset) < 0.002F
                    && Math.abs(smoothYawOffset) < 0.002F
                    && Math.abs(smoothRollOffset) < 0.002F) {
                clearScreenShake();
            }
        } else {
            event.setPitch(event.getPitch() + targetPitch);
            event.setYaw(event.getYaw() + targetYaw);
            event.setRoll(event.getRoll() + targetRoll);
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }

        if (fadeType == FadeType.FLASH && GlacierConfig.DISABLE_SCREEN_FLASH.get()) {
            clearFade();
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        float alpha = fadeHeldAlpha;
        if (fadeTicksRemaining > 0 && fadeTotalTicks > 0) {
            float partial = minecraft.getFrameTime();
            float elapsed = (fadeTotalTicks - fadeTicksRemaining) + partial;
            float progress = MathHelper.clamp(elapsed / (float)fadeTotalTicks, 0.0F, 1.0F);
            float shapedProgress = fadeType.shape(progress);
            alpha = fadeDirection.alpha(shapedProgress);
        }
        if (alpha <= 0.001F) {
            return;
        }

        int a = MathHelper.clamp(Math.round(alpha * 255.0F), 0, 255);
        int argb = (a << 24) | fadeRgb;
        AbstractGui.fill(event.getMatrixStack(), 0, 0,
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight(),
                argb);
    }

    private static void clear() {
        clearScreenShake();
        clearFade();
    }

    private static void clearScreenShake() {
        shakeType = ScreenShakeType.ROUGH;
        shakeStrength = 0.0F;
        shakeSpeed = 1.0F;
        shakeTicksRemaining = 0;
        shakeTotalTicks = 0;
        shakeSeed = 0L;
        smoothPitchOffset = 0.0F;
        smoothYawOffset = 0.0F;
        smoothRollOffset = 0.0F;
        smoothLastFrameNanos = 0L;
    }

    private static void clearFade() {
        fadeTicksRemaining = 0;
        fadeTotalTicks = 0;
        fadeRgb = 0;
        fadeHeldAlpha = 0.0F;
        fadeDirection = FadeDirection.IN;
        fadeType = FadeType.FADE;
    }

    private enum ScreenShakeType {
        ROUGH,
        SMOOTH;

        static ScreenShakeType fromNetworkId(int id) {
            return id == 1 ? SMOOTH : ROUGH;
        }
    }

    private enum FadeDirection {
        IN {
            @Override
            float alpha(float shapedProgress) {
                return 1.0F - shapedProgress;
            }
        },
        OUT {
            @Override
            float alpha(float shapedProgress) {
                return shapedProgress;
            }
        };

        abstract float alpha(float shapedProgress);

        static FadeDirection fromNetworkId(int id) {
            return id == 1 ? OUT : IN;
        }
    }

    private enum FadeType {
        FLASH {
            @Override
            float shape(float progress) {
                float inverse = 1.0F - progress;
                return 1.0F - inverse * inverse * inverse * inverse;
            }
        },
        FADE {
            @Override
            float shape(float progress) {
                return progress;
            }
        },
        SMOOTH {
            @Override
            float shape(float progress) {
                return progress * progress * (3.0F - 2.0F * progress);
            }
        };

        abstract float shape(float progress);

        static FadeType fromNetworkId(int id) {
            switch (id) {
                case 0:
                    return FLASH;
                case 2:
                    return SMOOTH;
                default:
                    return FADE;
            }
        }
    }
}
