package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.client.ModelCubeCollisionDebugRenderer;
import net.glacier.collision.ModelCubeCollisionProfiles;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds Glacier's authoritative model-collision body on top of Minecraft's normal F3+B hitbox. */
@Mixin(EntityRendererManager.class)
public abstract class ModelCubeVanillaHitboxRenderMixin {
    @Inject(
            method = "renderHitbox(Lcom/mojang/blaze3d/matrix/MatrixStack;Lcom/mojang/blaze3d/vertex/IVertexBuilder;Lnet/minecraft/entity/Entity;F)V",
            at = @At("TAIL"),
            require = 0
    )
    private void glacier$renderModelCubeHitbox(MatrixStack matrices,
                                                IVertexBuilder vertices,
                                                Entity entity,
                                                float partialTicks,
                                                CallbackInfo ci) {
        if (!(entity instanceof Cube) || !ModelCubeCollisionProfiles.usesModelCollision(entity)) {
            return;
        }

        Cube cube = (Cube)entity;
        ModelCubeCollisionDebugRenderer.render(cube, matrices, vertices, partialTicks);
    }
}
