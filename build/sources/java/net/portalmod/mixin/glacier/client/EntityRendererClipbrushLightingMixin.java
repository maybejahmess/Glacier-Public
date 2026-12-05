package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies Clipbrush virtual light to the packed light value that normal entity renderers
 * actually consume.  EntityRendererManager has a similarly named helper, but ordinary
 * world entities are rendered with EntityRenderer#getPackedLightCoords directly.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererClipbrushLightingMixin {
    @Inject(
            method = "getPackedLightCoords(Lnet/minecraft/entity/Entity;F)I",
            at = @At("RETURN"),
            cancellable = true,
            require = 1
    )
    private void glacier$clipbrushEntityLight(Entity entity, float partialTicks,
                                               CallbackInfoReturnable<Integer> cir) {
        if (entity == null || entity.level == null) return;

        Vector3d renderDelta = entity.getPosition(partialTicks).subtract(entity.position());
        Vector3d point = entity.getBoundingBox().getCenter().add(renderDelta);
        int override = ClipbrushZoneManager.visualLightOverride(entity.level, point);
        if (override == ClipbrushZoneManager.NO_VISUAL_LIGHT_OVERRIDE) return;
        if (override == ClipbrushZoneManager.DARK_VISUAL_LIGHT) {
            cir.setReturnValue(LightTexture.pack(0, 0));
            return;
        }

        int packed = cir.getReturnValue();
        int block = (packed >> 4) & 15;
        int sky = (packed >> 20) & 15;
        cir.setReturnValue(LightTexture.pack(Math.max(block, override), sky));
    }
}
