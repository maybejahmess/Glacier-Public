package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies Clipbrush virtual Darkness/Lighting to entity models as well as blocks. */
@Mixin(EntityRendererManager.class)
public abstract class EntityRendererManagerClipbrushLightingMixin {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true, require = 0)
    private void glacier$clipbrushEntityLight(Entity entity, float partialTicks,
                                               CallbackInfoReturnable<Integer> cir) {
        if (entity == null || entity.level == null) return;
        World world = entity.level;
        Vector3d renderDelta = entity.getPosition(partialTicks).subtract(entity.position());
        Vector3d point = entity.getBoundingBox().getCenter().add(renderDelta);
        int override = ClipbrushZoneManager.visualLightOverride(world, point);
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
