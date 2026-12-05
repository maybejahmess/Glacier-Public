package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.CubeRotationInterpolation;
import net.glacier.client.GravityRenderCompat;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

public class BunnyCubeRenderer extends EntityRenderer<BunnyCube> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("glacier", "textures/entity/cube/bunny_cube.png");
    private static final ResourceLocation GLOW = new ResourceLocation("glacier", "textures/entity/cube/bunny_cube_glow.png");
    private static final ResourceLocation ACTIVE_GLOW = new ResourceLocation("glacier", "textures/entity/cube/bunny_cube_active_glow.png");

    private final BunnyCubeModel model = new BunnyCubeModel();

    public BunnyCubeRenderer(EntityRendererManager manager) {
        super(manager);
        this.shadowRadius = 0.45F;
    }

    @Override
    public void render(BunnyCube entity, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        if (CustomCubeRenderState.isInvisibleToLocalPlayer(entity)) {
            super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        buffer = buffer;
        int fizzleLight = CustomCubeRenderState.getFizzleLight(entity, packedLight);
        float wrappedYaw = CubeRotationInterpolation.lerpDegrees(partialTicks, entity.yRotO, entity.yRot);
        matrixStack.pushPose();
        boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(entity, partialTicks, matrixStack);
        if (!rigidRotation) {
            GravityRenderCompat.apply(entity, partialTicks, matrixStack);
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F - wrappedYaw));
            // Blockbench model faces opposite of the normal cube orientation.
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        }

        matrixStack.translate(0.0D, 1.5D, 0.0D);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);

        float fizzleBrightness = CustomCubeRenderState.getFizzleBrightness(entity, partialTicks);
        float fizzleAlpha = CustomCubeRenderState.getSendificatorAlpha(entity, partialTicks);
        float renderRed = fizzleBrightness;
        float renderGreen = fizzleBrightness;
        float renderBlue = fizzleBrightness;

        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)),
                fizzleLight,
                OverlayTexture.NO_OVERLAY,
                renderRed,
                renderGreen,
                renderBlue,
                fizzleAlpha
        );

        ResourceLocation glowTexture = entity.isActive() ? ACTIVE_GLOW : GLOW;
        int glowLight = LightTexture.pack(
                Math.max(LightTexture.block(fizzleLight), 9),
                Math.max(LightTexture.sky(fizzleLight), 9)
        );
        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(glowTexture)),
                glowLight,
                OverlayTexture.NO_OVERLAY,
                renderRed,
                renderGreen,
                renderBlue,
                fizzleAlpha
        );

        matrixStack.popPose();
        super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BunnyCube entity) {
        return TEXTURE;
    }
}
