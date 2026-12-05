package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.Glacier;
import net.glacier.client.CubeRotationInterpolation;
import net.glacier.client.GravityRenderCompat;
import net.glacier.compat.GravityModCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.portal.PortalRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Draws main-world Orbit Cube rings after the complete opaque/entity scene. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class OrbitCubeLateRingRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/orbit_cube.png");
    private static final OrbitCubeModel MODEL = new OrbitCubeModel();

    private OrbitCubeLateRingRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderLateRings(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || PortalRenderer.getInstance().currentlyRenderingPortals) {
            return;
        }

        float partialTicks = event.getPartialTicks();
        Vector3d cameraPos = minecraft.gameRenderer.getMainCamera().getPosition();
        List<RingEntry> rings = new ArrayList<>();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!entity.isAlive()) {
                continue;
            }
            if (entity instanceof net.portalmod.common.entities.TestElementEntity
                    && CustomCubeRenderState.isInvisibleToLocalPlayer(
                    (net.portalmod.common.entities.TestElementEntity) entity)) {
                continue;
            }

            // CopyCubeBase now subclasses OrbitCube so it can reuse the complete controller.
            if (entity instanceof CopyCubeBase) {
                CopyCubeBase copy = (CopyCubeBase) entity;
                float fizzleBrightness = copy.getCopyCubeFizzleBrightness(partialTicks);
                float fizzleAlpha = copy.getCopyCubeFizzleAlpha(partialTicks)
                        * copy.getRingVisibility(partialTicks);
                float tintR = 0.955F * fizzleBrightness;
                float tintG = 0.985F * fizzleBrightness;
                float tintB = fizzleBrightness;

                if (copy.isCopyTextureTransitioning()) {
                    float blend = copy.getCopyTextureBlend(partialTicks);
                    if (isOrbitEntityId(copy.getTransitionBaseEntityId()) && 1.0F - blend > 0.001F) {
                        rings.add(new RingEntry(copy, tintR, tintG, tintB, (1.0F - blend) * fizzleAlpha));
                    }
                    if (copy.isCopiedOrbitCubeProfile() && blend > 0.001F) {
                        rings.add(new RingEntry(copy, tintR, tintG, tintB, blend * fizzleAlpha));
                    }
                } else if (copy.isCopiedOrbitCubeProfile()) {
                    rings.add(new RingEntry(copy, tintR, tintG, tintB, fizzleAlpha));
                }
                continue;
            }

            // The ring and Saturn spin are part of the Orbit Cube's permanent appearance.
            if (entity instanceof OrbitCube
                    && isOrbitEntityId(entity.getType().getRegistryName())) {
                OrbitCube cube = (OrbitCube) entity;
                float brightness = CustomCubeRenderState.getFizzleBrightness(cube, partialTicks);
                float alpha = cube.getRingVisibility(partialTicks);
                if (alpha > 0.001F) {
                    rings.add(new RingEntry(cube, brightness, brightness, brightness, alpha));
                }
            }
        }

        if (rings.isEmpty()) {
            return;
        }

        rings.sort(Comparator.comparingDouble(
                entry -> -entry.entity.getPosition(partialTicks).distanceToSqr(cameraPos)));

        IRenderTypeBuffer.Impl buffers = minecraft.renderBuffers().bufferSource();
        buffers.endBatch();

        RenderType ringType = GlacierCubeRenderTypes.lateWorldTranslucentNoCullNoDepth(TEXTURE);
        MatrixStack matrixStack = event.getMatrixStack();

        for (RingEntry entry : rings) {
            Entity entity = entry.entity;
            Vector3d position = entity.getPosition(partialTicks);
            float yaw = CubeRotationInterpolation.lerpDegrees(partialTicks, entity.yRotO, entity.yRot);
            int packedLight = minecraft.getEntityRenderDispatcher().getPackedLightCoords(entity, partialTicks);
            if (entity instanceof net.portalmod.common.entities.TestElementEntity) {
                packedLight = CustomCubeRenderState.getFizzleLight(
                        (net.portalmod.common.entities.TestElementEntity) entity, packedLight);
            }

            matrixStack.pushPose();
            matrixStack.translate(
                    position.x - cameraPos.x,
                    position.y - cameraPos.y,
                    position.z - cameraPos.z
            );

            boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(
                    entity, partialTicks, matrixStack);
            if (!rigidRotation) {
                applyGravityOrientation(entity, matrixStack);
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(360.0F - yaw));
            }
            matrixStack.translate(0.0D, 1.5D, 0.0D);
            matrixStack.scale(-1.0F, -1.0F, 1.0F);

            MODEL.setupAnim(entity, 0.0F, 0.0F,
                    entity.tickCount + partialTicks, 0.0F, 0.0F);
            MODEL.renderRing(
                    matrixStack,
                    buffers.getBuffer(ringType),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    entry.red, entry.green, entry.blue,
                    entry.alpha * (entity instanceof net.portalmod.common.sorted.cube.Cube
                            ? CustomCubeRenderState.getSendificatorAlpha((net.portalmod.common.sorted.cube.Cube) entity, partialTicks)
                            : 1.0F)
            );
            matrixStack.popPose();
        }

        buffers.endBatch(ringType);
    }

    private static boolean isOrbitEntityId(ResourceLocation id) {
        return id != null
                && "glacier".equals(id.getNamespace())
                && "orbit_cube".equals(id.getPath());
    }

    private static final class RingEntry {
        private final Entity entity;
        private final float red;
        private final float green;
        private final float blue;
        private final float alpha;

        private RingEntry(Entity entity, float red, float green, float blue, float alpha) {
            this.entity = entity;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.alpha = alpha;
        }
    }

    private static void applyGravityOrientation(Entity entity, MatrixStack matrixStack) {
        Vector3d gravityDown = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, -1.0D, 0.0D));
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

}
