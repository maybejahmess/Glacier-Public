package net.portalmod.common.sorted.turret.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.PortalMod;
import net.portalmod.common.entities.TestElementEntityRenderer;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;
import net.portalmod.core.math.Mat4;
import net.portalmod.core.math.Vec3;

public class IncendiaryTurretRenderer extends TestElementEntityRenderer<TurretEntity, IncendiaryTurretV2Model<TurretEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("glacier", "textures/entity/turret/incendiary_turret.png");
    private static final ResourceLocation LASER_TEXTURE = new ResourceLocation(PortalMod.MODID, "textures/entity/turret/laser.png");
    private static final VertexBuffer LASER_BUFFER = new VertexBuffer(DefaultVertexFormats.POSITION_TEX_COLOR);

    public IncendiaryTurretRenderer(EntityRendererManager manager) {
        super(manager, new IncendiaryTurretV2Model<>(), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TurretEntity turret) {
        return TEXTURE;
    }

    @Override
    public void render(TurretEntity turret, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        TurretState turretState = turret.getState();

        /* PortalMod's stock TurretRenderer is patched by Gravity Mod. */
        float bodyRotation = -MathHelper.lerp(partialTicks, turret.yBodyRotO, turret.yBodyRot)
                * ((float) Math.PI / 180.0F);
        Vector3d localForward = new Vector3d(
                MathHelper.sin(bodyRotation),
                0.0D,
                MathHelper.cos(bodyRotation));
        Vector3d worldForward = GravityModCompat.localToWorld(turret, localForward);
        if (worldForward.lengthSqr() < 1.0E-6D) {
            worldForward = turret.getLookAngle();
        }
        if (worldForward.lengthSqr() < 1.0E-6D) {
            worldForward = new Vector3d(0.0D, 0.0D, 1.0D);
        }
        worldForward = worldForward.normalize();

        Vector3d localEyeOffset = new Vector3d(
                localForward.x * 2.5D / 16.0D,
                turret.getEyeHeight(),
                localForward.z * 2.5D / 16.0D);
        Vector3d worldEyeOffset = GravityModCompat.localToWorld(turret, localEyeOffset);
        Vector3d turretWorldPosition = turret.getPosition(partialTicks);
        Vector3d turretEyeWorldPosition = turretWorldPosition.add(worldEyeOffset);

        Vector3d targetPos;
        if (turret.hasTarget() && turret.shouldLaserMove()) {
            Vector3d targetCenterOffset = GravityModCompat.localToWorld(
                    turret.targetEntity,
                    new Vector3d(0.0D, turret.targetEntity.getBbHeight() * 0.5D, 0.0D));
            targetPos = turret.targetEntity.getPosition(partialTicks).add(targetCenterOffset);
        } else {
            targetPos = turretEyeWorldPosition.add(worldForward.scale(5.0D));
        }

        if (turret.lastLaserPos == Vector3d.ZERO) {
            turret.lastLaserPos = targetPos;
        }

        if (turret.shouldLaserEase()) {
            double deltaTime = Minecraft.getInstance().getDeltaFrameTime();
            targetPos = turret.lastLaserPos.add(
                    targetPos.subtract(turret.lastLaserPos)
                            .scale(1.0D - Math.exp(-0.5D * deltaTime)));
        }

        Vector3d turretToTarget = targetPos.subtract(turretEyeWorldPosition);
        if (turretToTarget.lengthSqr() < 1.0E-6D) {
            turretToTarget = worldForward.scale(5.0D);
            targetPos = turretEyeWorldPosition.add(turretToTarget);
        }

        // Set this before super.render so the Blockbench gun/search animation uses the current frame's gravity-correct world vector instead of.
        turret.turretToTarget = turretToTarget;

        // Fire Turret has its own Blockbench-authored collapse animation.
        super.render(turret, entityYaw, partialTicks, matrixStack, buffer, packedLight);

        // Overrides PortalMod's TurretRenderer, so the stock renderer mixin cannot suppress its custom orange beam.
        if (CubeLockdown.isDisabledElement(turret) || IcePickConfig.isDeactivated(turret)) {
            turret.lastLaserPos = Vector3d.ZERO;
            turret.turretToTarget = Vector3d.ZERO;
            return;
        }
        if (IcePickConfig.isStealth(turret)) {
            // Stealth hides only the rendered beam; the turret keeps its live target.
            return;
        }

        if (turret.isFizzling()) {
            turret.lastLaserPos = targetPos;
            return;
        }

        Vec3 turretEyePos = new Vec3(turretEyeWorldPosition);
        Vec3 turretEyeToCamera = new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())
                .sub(turretEyePos)
                .normalize();

        Vec3 laserForward = new Vec3(turretToTarget).normalize();
        Vec3 projectedTurretEyeToCamera = turretEyeToCamera.sub(
                laserForward.clone().mul(turretEyeToCamera.dot(laserForward)));
        Vec3 laserUp = projectedTurretEyeToCamera.clone().normalize();
        Vec3 laserRight = laserUp.clone().cross(laserForward).normalize();

        Mat4 laserMatrix = new Mat4(
                laserRight.x, laserUp.x, laserForward.x, 0.0F,
                laserRight.y, laserUp.y, laserForward.y, 0.0F,
                laserRight.z, laserUp.z, laserForward.z, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F
        );

        Vector3d rayPath = turretToTarget.scale(
                Minecraft.getInstance().gameRenderer.getRenderDistance() * 2.0D);
        Vector3d from = turretEyeWorldPosition;
        Vector3d to = from.add(rayPath);

        float laserLen = (float) turret.traceAsFarAsPossible(from, to).getSecond().subtract(from).length();
        float opacity = 1.0F - ((float) Math.sin((double) System.currentTimeMillis() / 1000.0D) + 1.0F) / 2.0F * 0.3F;

        matrixStack.pushPose();
        matrixStack.translate(worldEyeOffset.x, worldEyeOffset.y, worldEyeOffset.z);
        matrixStack.last().pose().multiply(laserMatrix.to4f());

        BufferBuilder bufferBuilder = Tessellator.getInstance().getBuilder();
        bufferBuilder.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);

        bufferBuilder.vertex(1.0F / 32.0F, 0.0D, 0.0D).uv(0.0F, 0.0F).color(1.0F, 0.46F, 0.05F, opacity).endVertex();
        bufferBuilder.vertex(-1.0F / 32.0F, 0.0D, 0.0D).uv(0.0F, 1.0F).color(1.0F, 0.46F, 0.05F, opacity).endVertex();
        bufferBuilder.vertex(-1.0F / 32.0F, 0.0D, laserLen).uv(laserLen / 4.0F, 1.0F).color(1.0F, 0.46F, 0.05F, opacity).endVertex();
        bufferBuilder.vertex(1.0F / 32.0F, 0.0D, laserLen).uv(laserLen / 4.0F, 0.0F).color(1.0F, 0.46F, 0.05F, opacity).endVertex();

        bufferBuilder.end();
        LASER_BUFFER.upload(bufferBuilder);

        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();

        Minecraft.getInstance().textureManager.bind(LASER_TEXTURE);
        LASER_BUFFER.bind();
        DefaultVertexFormats.POSITION_TEX_COLOR.setupBufferState(0L);
        if (turretState.isStanding() && turret.getHurtTime() == 0) {
            LASER_BUFFER.draw(matrixStack.last().pose(), 7);
        }
        VertexBuffer.unbind();
        DefaultVertexFormats.POSITION_TEX_COLOR.clearBufferState();

        matrixStack.popPose();

        turret.lastLaserPos = targetPos;
    }

    @Override
    public boolean shouldRender(TurretEntity turret, ClippingHelper camera, double camX, double camY, double camZ) {
        return true;
    }
}
