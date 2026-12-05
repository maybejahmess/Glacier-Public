package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.client.GravityRenderCompat;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.portalmod.common.sorted.cube.Cube;

/** Floating Battery Cube charge indicator pass. */
public final class BatteryCubeIndicatorLayer {
    private static final ResourceLocation[] CHARGE_BILLBOARD_TEXTURES = new ResourceLocation[] {
            new ResourceLocation("glacier", "textures/entity/cube/battery_icon.png"),
            new ResourceLocation("glacier", "textures/entity/cube/battery_icon_1.png"),
            new ResourceLocation("glacier", "textures/entity/cube/battery_icon_2.png"),
            new ResourceLocation("glacier", "textures/entity/cube/battery_icon_3.png")
    };

    private BatteryCubeIndicatorLayer() {
    }

    public static void renderBillboard(BatteryCubeBase cube, float partialTicks,
                                       MatrixStack matrixStack, IRenderTypeBuffer buffer,
                                       EntityRendererManager entityRenderDispatcher) {
        renderBillboard((Cube) cube, cube.getBillboardChargeStage(), partialTicks,
                matrixStack, buffer, entityRenderDispatcher);
    }

    public static void renderBillboard(Cube cube, int chargeStage, float partialTicks,
                                       MatrixStack matrixStack, IRenderTypeBuffer buffer,
                                       EntityRendererManager entityRenderDispatcher) {
        int stage = Math.max(0, Math.min(CHARGE_BILLBOARD_TEXTURES.length - 1, chargeStage));
        ResourceLocation texture = CHARGE_BILLBOARD_TEXTURES[stage];

        matrixStack.pushPose();
        float bob = (float)Math.sin((cube.tickCount + partialTicks) * 0.12F) * 0.04F;

        /* EntityRenderer supplies this pass at the Cube origin in world axes. */
        Vector3d localUp = GravityRenderCompat.localToWorld(
                cube, partialTicks, new Vector3d(0.0D, 1.0D, 0.0D));
        if (localUp.lengthSqr() < 1.0E-8D) localUp = new Vector3d(0.0D, 1.0D, 0.0D);
        else localUp = localUp.normalize();
        net.minecraft.util.math.AxisAlignedBB physicalBounds =
                ModelCubeCollisionResolver.getPhysicalBounds(cube);
        Vector3d physicalCenter = physicalBounds == null
                ? cube.getBoundingBox().getCenter()
                : physicalBounds.getCenter();
        // EntityRenderer's origin is the entity position, not necessarily its gravity-relative feet after Gravity Mod reshapes the AABB.
        Vector3d indicatorOffset = physicalCenter.subtract(cube.position())
                .add(localUp.scale(cube.getBbHeight() * 0.72D + 0.38D + bob));
        matrixStack.translate(indicatorOffset.x, indicatorOffset.y, indicatorOffset.z);
        matrixStack.mulPose(entityRenderDispatcher.cameraOrientation());
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        matrixStack.scale(0.65F, 0.65F, 0.65F);

        MatrixStack.Entry entry = matrixStack.last();
        Matrix4f pose = entry.pose();
        Matrix3f normal = entry.normal();
        IVertexBuilder builder = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));

        /* StorageCubeGlowLayer-style emissive look: full packed light on a normal cutout texture. */
        int indicatorLight = LightTexture.pack(15, 15);

        vertex(builder, pose, normal, -0.5F, -0.5F, 0.0F, 0.0F, 1.0F, indicatorLight);
        vertex(builder, pose, normal,  0.5F, -0.5F, 0.0F, 1.0F, 1.0F, indicatorLight);
        vertex(builder, pose, normal,  0.5F,  0.5F, 0.0F, 1.0F, 0.0F, indicatorLight);
        vertex(builder, pose, normal, -0.5F,  0.5F, 0.0F, 0.0F, 0.0F, indicatorLight);

        vertex(builder, pose, normal, -0.5F,  0.5F, 0.0F, 0.0F, 0.0F, indicatorLight);
        vertex(builder, pose, normal,  0.5F,  0.5F, 0.0F, 1.0F, 0.0F, indicatorLight);
        vertex(builder, pose, normal,  0.5F, -0.5F, 0.0F, 1.0F, 1.0F, indicatorLight);
        vertex(builder, pose, normal, -0.5F, -0.5F, 0.0F, 0.0F, 1.0F, indicatorLight);

        matrixStack.popPose();
    }

    private static void vertex(IVertexBuilder builder, Matrix4f pose, Matrix3f normal,
                               float x, float y, float z, float u, float v, int light) {
        builder.vertex(pose, x, y, z)
                .color(1.0F, 1.0F, 1.0F, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }
}
