package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.portalmod.common.entities.TestElementEntity;

/** Shared render-state parity for Glacier cube renderers that extend EntityRenderer directly instead of PortalMod's TestElementEntityRenderer. */
public final class CustomCubeRenderState {
    private CustomCubeRenderState() {
    }

    public static boolean isInvisibleToLocalPlayer(TestElementEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        PlayerEntity player = minecraft.player;
        return player == null ? entity.isInvisible() : entity.isInvisibleTo(player);
    }

    public static int getFizzleLight(TestElementEntity entity, int packedLight) {
        return entity.getFizzleLight(packedLight);
    }

    public static float getFizzleProgress(TestElementEntity entity, float partialTicks) {
        if (!entity.isFizzling()) {
            return 0.0F;
        }

        float elapsed = Math.max(0.0F, entity.getFizzleTicks() - 1.0F + partialTicks);
        float duration = Math.max(1.0F, entity.maxFizzleTime);
        return MathHelper.clamp(elapsed / duration, 0.0F, 1.0F);
    }

    public static float getSendificatorAlpha(net.portalmod.common.sorted.cube.Cube entity, float partialTicks) {
        return net.glacier.client.SendificatorFadeClient.getAlpha(entity, partialTicks);
    }

    /** Darkens custom-model vertex color in step with PortalMod's fizzle light. */
    public static float getFizzleBrightness(TestElementEntity entity, float partialTicks) {
        return 1.0F - getFizzleProgress(entity, partialTicks) * 0.92F;
    }
}
