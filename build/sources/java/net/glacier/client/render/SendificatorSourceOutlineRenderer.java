package net.glacier.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.glacier.Glacier;
import net.glacier.client.SendificatorFadeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** Portal 2-style Sendificator transfer ghost. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class SendificatorSourceOutlineRenderer {
    private static final BufferBuilder BUILDER = new BufferBuilder(32768);
    private static final VertexBuffer VERTEX_BUFFER = new VertexBuffer(DefaultVertexFormats.POSITION_COLOR);

    private SendificatorSourceOutlineRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderSourceOutline(RenderWorldLastEvent event) {
        List<SendificatorFadeClient.SourceOutline> ghosts =
                SendificatorFadeClient.getSourceOutlines(event.getPartialTicks());
        if (ghosts.isEmpty()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;

        Vector3d camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Matrix4f matrix = event.getMatrixStack().last().pose();

        BUILDER.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (SendificatorFadeClient.SourceOutline ghost : ghosts) {
            AxisAlignedBB box = ghost.getBox();
            if (box == null) continue;
            putCubeHologram(matrix, box, camera, ghost.getYaw(), ghost.getPitch(), ghost.getAlpha());
        }
        BUILDER.end();
        VERTEX_BUFFER.upload(BUILDER);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        try {
            VERTEX_BUFFER.bind();
            DefaultVertexFormats.POSITION_COLOR.setupBufferState(0L);
            VERTEX_BUFFER.draw(Matrix4f.createScaleMatrix(1.0F, 1.0F, 1.0F), GL11.GL_QUADS);
            DefaultVertexFormats.POSITION_COLOR.clearBufferState();
            VertexBuffer.unbind();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.enableTexture();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    private static void putCubeHologram(Matrix4f matrix, AxisAlignedBB box, Vector3d camera,
                                        float yaw, float pitch, float alpha) {
        double cx = (box.minX + box.maxX) * 0.5D;
        double cy = (box.minY + box.maxY) * 0.5D;
        double cz = (box.minZ + box.maxZ) * 0.5D;
        double hx = (box.maxX - box.minX) * 0.5D;
        double hy = (box.maxY - box.minY) * 0.5D;
        double hz = (box.maxZ - box.minZ) * 0.5D;

        // Reverted to a simple Portal-2-style green transfer square:
        // outer shell at roughly 75% transparency, plus a smaller brighter inner cube at roughly 90% transparency.
        int outerAlpha = clampAlpha(alpha * 64.0F);
        int innerAlpha = clampAlpha(alpha * 26.0F);

        putRotatedBox(matrix, camera, cx, cy, cz,
                hx * 0.88D, hy * 0.88D, hz * 0.88D,
                yaw, pitch, 194, 255, 86, outerAlpha);

        putRotatedBox(matrix, camera, cx, cy, cz,
                hx * 0.70D, hy * 0.70D, hz * 0.70D,
                yaw, pitch, 88, 255, 118, innerAlpha);
    }

    private static int clampAlpha(float alpha) {
        return Math.max(0, Math.min(220, Math.round(alpha)));
    }

    private static void putRotatedBox(Matrix4f matrix, Vector3d camera,
                                      double cx,double cy,double cz,
                                      double hx,double hy,double hz,
                                      float yaw,float pitch,
                                      int red,int green,int blue,int alpha) {
        double[][] p = new double[8][];
        int i=0;
        for (int sx : new int[]{-1,1}) {
            for (int sy : new int[]{-1,1}) {
                for (int sz : new int[]{-1,1}) {
                    p[i++] = transform(cx,cy,cz,sx*hx,sy*hy,sz*hz,yaw,pitch,camera);
                }
            }
        }
        // index = sx group*4 + sy group*2 + sz group
        quad(matrix,p[0],p[1],p[3],p[2],red,green,blue,alpha); // -X
        quad(matrix,p[4],p[6],p[7],p[5],red,green,blue,alpha); // +X
        quad(matrix,p[0],p[4],p[5],p[1],red,green,blue,alpha); // -Y
        quad(matrix,p[2],p[3],p[7],p[6],red,green,blue,alpha); // +Y
        quad(matrix,p[0],p[2],p[6],p[4],red,green,blue,alpha); // -Z
        quad(matrix,p[1],p[5],p[7],p[3],red,green,blue,alpha); // +Z
    }

    private static double[] transform(double cx,double cy,double cz,
                                      double x,double y,double z,
                                      float yaw,float pitch, Vector3d camera) {
        // Match the normal living/cube renderer convention: 180 - entity yaw.
        double yawRad = Math.toRadians(180.0D - yaw);
        double pitchRad = Math.toRadians(pitch);
        double cosY=Math.cos(yawRad), sinY=Math.sin(yawRad);
        double x1=x*cosY + z*sinY;
        double z1=-x*sinY + z*cosY;
        double cosP=Math.cos(pitchRad), sinP=Math.sin(pitchRad);
        double y2=y*cosP - z1*sinP;
        double z2=y*sinP + z1*cosP;
        return new double[]{cx+x1-camera.x, cy+y2-camera.y, cz+z2-camera.z};
    }

    private static void quad(Matrix4f matrix,double[] a,double[] b,double[] c,double[] d,
                             int red,int green,int blue,int alpha) {
        vertex(matrix,a,red,green,blue,alpha);
        vertex(matrix,b,red,green,blue,alpha);
        vertex(matrix,c,red,green,blue,alpha);
        vertex(matrix,d,red,green,blue,alpha);
    }

    private static void vertex(Matrix4f matrix,double[] p,int red,int green,int blue,int alpha) {
        BUILDER.vertex(matrix,(float)p[0],(float)p[1],(float)p[2])
                .color(red,green,blue,Math.max(0,Math.min(255,alpha))).endVertex();
    }
}
