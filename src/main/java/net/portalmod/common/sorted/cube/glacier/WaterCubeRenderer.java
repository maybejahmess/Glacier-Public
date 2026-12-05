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

public class WaterCubeRenderer extends EntityRenderer<WaterCube> {
    private static final int FRAME_COUNT = 31;
    private static final int TICKS_PER_FRAME = 2;
    private static final ResourceLocation SOLID_TEXTURE = new ResourceLocation(
            "glacier", "textures/entity/cube/water_cube_solid.png");
    private static final ResourceLocation GLOW_TEXTURE = new ResourceLocation(
            "glacier", "textures/entity/cube/glass_cube_glow.png");
    private static final ResourceLocation ACTIVE_GLOW_TEXTURE = new ResourceLocation(
            "glacier", "textures/entity/cube/glass_cube_active_glow.png");

    private final WaterCubeModel model = new WaterCubeModel();

    public WaterCubeRenderer(EntityRendererManager manager) {
        super(manager);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(WaterCube cube, float entityYaw, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int packedLight) {
        if (CustomCubeRenderState.isInvisibleToLocalPlayer(cube)) {
            this.shadowRadius = 0.0F;
            super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        float dissolveAlpha = cube.getWaterDissolveAlpha(partialTicks) * CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks);
        if (dissolveAlpha <= 0.003F) {
            this.shadowRadius = 0.0F;
            super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        this.shadowRadius = 0.5F * dissolveAlpha;
        int fizzleLight = CustomCubeRenderState.getFizzleLight(cube, packedLight);
        float fizzleBrightness = CustomCubeRenderState.getFizzleBrightness(cube, partialTicks);
        float wrappedYaw = CubeRotationInterpolation.lerpDegrees(partialTicks, cube.yRotO, cube.yRot);

        matrixStack.pushPose();
        boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(cube, partialTicks, matrixStack);
        if (rigidRotation) {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        } else {
            GravityRenderCompat.apply(cube, partialTicks, matrixStack);
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F - wrappedYaw));
        }
        matrixStack.translate(0.0D, 1.5D, 0.0D);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.model.setupAnim(cube, 0.0F, 0.0F, cube.tickCount + partialTicks, 0.0F, 0.0F);

        RenderType solidType = dissolveAlpha >= 0.999F
                ? RenderType.entityCutoutNoCull(SOLID_TEXTURE)
                : RenderType.entityTranslucent(SOLID_TEXTURE);
        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(solidType),
                fizzleLight,
                OverlayTexture.NO_OVERLAY,
                fizzleBrightness,
                fizzleBrightness,
                fizzleBrightness,
                dissolveAlpha
        );

        ResourceLocation glassTexture = getGlassTexture(cube);
        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(GlacierCubeRenderTypes.itemEntityTranslucentCullNoDepth(glassTexture)),
                fizzleLight,
                OverlayTexture.NO_OVERLAY,
                fizzleBrightness,
                fizzleBrightness,
                fizzleBrightness,
                dissolveAlpha
        );
        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(GlacierCubeRenderTypes.itemEntityTranslucentNoCullNoDepth(glassTexture)),
                fizzleLight,
                OverlayTexture.NO_OVERLAY,
                fizzleBrightness,
                fizzleBrightness,
                fizzleBrightness,
                dissolveAlpha * 0.28F
        );

        ResourceLocation glowTexture = cube.isActive() ? ACTIVE_GLOW_TEXTURE : GLOW_TEXTURE;
        int glowLight = LightTexture.pack(15, 15);
        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(glowTexture)),
                glowLight,
                OverlayTexture.NO_OVERLAY,
                fizzleBrightness,
                fizzleBrightness,
                fizzleBrightness,
                dissolveAlpha
        );

        matrixStack.popPose();
        super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(WaterCube cube) {
        return SOLID_TEXTURE;
    }

    private static ResourceLocation getGlassTexture(WaterCube cube) {
        int age = cube == null ? 0 : Math.max(0, cube.tickCount);
        int frame = (age / TICKS_PER_FRAME) % FRAME_COUNT + 1;
        return new ResourceLocation(
                "glacier",
                "textures/entity/cube/water_cube_" + frame + "_glass.png");
    }
}
