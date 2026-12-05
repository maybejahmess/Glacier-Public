package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.CubeRotationInterpolation;
import net.glacier.client.GravityRenderCompat;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.glacier.compat.GravityModCompat;
import net.portalmod.common.sorted.portal.PortalRenderer;

/** Client renderer for the custom planet-like Orbit Cube model. */
public class OrbitCubeRenderer extends EntityRenderer<OrbitCube> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/orbit_cube.png");

    private final OrbitCubeModel model = new OrbitCubeModel();

    public OrbitCubeRenderer(EntityRendererManager manager) {
        super(manager);
        this.shadowRadius = 0.45F;
    }

    @Override
    public void render(OrbitCube entity, float entityYaw, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int packedLight) {
        if (CustomCubeRenderState.isInvisibleToLocalPlayer(entity)) {
            super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        int fizzleLight = CustomCubeRenderState.getFizzleLight(entity, packedLight);
        float wrappedYaw = CubeRotationInterpolation.lerpDegrees(partialTicks, entity.yRotO, entity.yRot);
        matrixStack.pushPose();

        // OrbitCubeRenderer extends EntityRenderer directly, so explicitly consume Gravity Mod's
        // rigid-body render quaternion when available. It already contains gravity + yaw + tumble.
        boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(entity, partialTicks, matrixStack);
        if (!rigidRotation) {
            applyGravityOrientation(entity, matrixStack);
            // The Orbit Cube's corrected Saturn presentation is its permanent model orientation.
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(360.0F - wrappedYaw));
        }
        matrixStack.translate(0.0D, 1.5D, 0.0D);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);

        float brightness = CustomCubeRenderState.getFizzleBrightness(entity, partialTicks);
        float alpha = CustomCubeRenderState.getSendificatorAlpha(entity, partialTicks);
        float ringAlpha = alpha * entity.getRingVisibility(partialTicks);

        // Render the solid planet with normal depth writes.
        this.model.renderPlanet(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)),
                fizzleLight,
                OverlayTexture.NO_OVERLAY,
                brightness,
                brightness,
                brightness,
                alpha
        );

        // Main-world rings are deferred to RenderWorldLastEvent so every opaque block and entity behind the ring already exists in the color.
        if (PortalRenderer.getInstance().currentlyRenderingPortals
                && ringAlpha > 0.001F) {
            this.model.renderRing(
                    matrixStack,
                    buffer.getBuffer(GlacierCubeRenderTypes.itemEntityTranslucentNoCullNoDepth(TEXTURE)),
                    fizzleLight,
                    OverlayTexture.NO_OVERLAY,
                    brightness,
                    brightness,
                    brightness,
                    ringAlpha
            );
        }

        matrixStack.popPose();
        super.render(entity, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }


    private void applyGravityOrientation(OrbitCube entity, MatrixStack matrixStack) {
        Vector3d gravityDown = GravityModCompat.localToWorld(entity, new Vector3d(0.0D, -1.0D, 0.0D));
        if (gravityDown.lengthSqr() < 0.5D) {
            return;
        }
        gravityDown = gravityDown.normalize();

        if (gravityDown.y > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(180.0F));
        } else if (gravityDown.z < -0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
        } else if (gravityDown.z > 0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
        } else if (gravityDown.x > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(90.0F));
        } else if (gravityDown.x < -0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(-90.0F));
        }
    }
    @Override
    public ResourceLocation getTextureLocation(OrbitCube entity) {
        return TEXTURE;
    }
}
