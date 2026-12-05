package net.portalmod.mixin.glacier.client;

import net.glacier.client.SendificatorFadeClient;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.entity.LivingEntity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Switches normal cube bodies to a blending render type only while a Sendificator fade is active. */
@Mixin(LivingRenderer.class)
public abstract class LivingRendererSendificatorFadeMixin {
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void glacier$sendificatorTranslucentBody(LivingEntity entity, boolean bodyVisible,
                                                       boolean translucent, boolean glowing,
                                                       CallbackInfoReturnable<RenderType> cir) {
        if (entity instanceof Cube && SendificatorFadeClient.isFading((Cube) entity)) {
            Cube cube = (Cube) entity;
            cir.setReturnValue(RenderType.entityTranslucent(
                    net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher()
                            .getRenderer(cube).getTextureLocation(cube)));
        }
    }
}
