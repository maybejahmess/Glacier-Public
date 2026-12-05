package net.glacier.client.render.clipbrush;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.glacier.Glacier;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

/** Always-visible Hammer editor overlay for the live Entrance/Exit selection. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class ClipbrushPassagePlacementOverlayRenderer {
    private static final ResourceLocation OUTSIDE =
            new ResourceLocation("glacier", "block/clipbrush_zone_field_outside");
    private static final ResourceLocation INSIDE =
            new ResourceLocation("glacier", "block/clipbrush_zone_field_inside");
    private static final BufferBuilder BUILDER = new BufferBuilder(8192);
    private static final VertexBuffer VERTEX_BUFFER =
            new VertexBuffer(DefaultVertexFormats.POSITION_TEX_COLOR);

    private ClipbrushPassagePlacementOverlayRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderSelection(RenderWorldLastEvent event) {
        if (!ClipbrushZoneSelectionClient.isPassageSelecting()) return;

        ClipbrushZoneTileEntity zone = ClipbrushZoneSelectionClient.selected();
        ClipbrushPassage preview = ClipbrushZoneSelectionClient.getPassagePreview();
        int boundary = ClipbrushZoneSelectionClient.boundaryIndex();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || zone == null || preview == null
                || boundary < 0 || boundary >= zone.getBoundaryCount()) return;

        AxisAlignedBB patch = preview.getWorldPatch(zone, boundary);
        if (patch == null) return;

        ResourceLocation texture = preview.getType() == ClipbrushPassage.Type.EXIT ? INSIDE : OUTSIDE;
        TextureAtlasSprite sprite = minecraft.getTextureAtlas(AtlasTexture.LOCATION_BLOCKS).apply(texture);
        if (sprite == null) return;

        Vector3d camera = minecraft.gameRenderer.getMainCamera().getPosition();
        MatrixStack stack = event.getMatrixStack();
        Matrix4f matrix = stack.last().pose();

        int red = preview.getType() == ClipbrushPassage.Type.EXIT ? 255 : 26;
        int green = preview.getType() == ClipbrushPassage.Type.EXIT ? 26 : 255;
        int blue = preview.getType() == ClipbrushPassage.Type.EXIT ? 26 : 46;

        BUILDER.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        putTexturedPatch(matrix, patch, preview.getFace(), camera, sprite, red, green, blue);
        BUILDER.end();
        VERTEX_BUFFER.upload(BUILDER);

        // This is editor UI rather than collision/world geometry.
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableTexture();
        minecraft.textureManager.bind(AtlasTexture.LOCATION_BLOCKS);
        try {
            VERTEX_BUFFER.bind();
            DefaultVertexFormats.POSITION_TEX_COLOR.setupBufferState(0L);
            VERTEX_BUFFER.draw(Matrix4f.createScaleMatrix(1.0F, 1.0F, 1.0F), GL11.GL_QUADS);
            DefaultVertexFormats.POSITION_TEX_COLOR.clearBufferState();
            VertexBuffer.unbind();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
    }

    private static void putTexturedPatch(Matrix4f matrix, AxisAlignedBB patch, Direction face,
                                         Vector3d camera, TextureAtlasSprite sprite, int red, int green, int blue) {
        final double offset = 0.0035D;
        double nx = face.getStepX() * offset;
        double ny = face.getStepY() * offset;
        double nz = face.getStepZ() * offset;

        if (face.getAxis() == Direction.Axis.X) {
            double x = (patch.minX + patch.maxX) * 0.5D + nx;
            for (int iy = floorCell(patch.minY); iy < ceilCell(patch.maxY); iy++) {
                double y0 = Math.max(patch.minY, iy), y1 = Math.min(patch.maxY, iy + 1.0D);
                float fy0 = (float)(y0 - iy), fy1 = (float)(y1 - iy);
                for (int iz = floorCell(patch.minZ); iz < ceilCell(patch.maxZ); iz++) {
                    double z0 = Math.max(patch.minZ, iz), z1 = Math.min(patch.maxZ, iz + 1.0D);
                    float fz0 = (float)(z0 - iz), fz1 = (float)(z1 - iz);
                    if (face == Direction.EAST) {
                        quad(matrix, sprite,
                                x-camera.x, y1-camera.y, z1-camera.z, 1-fz1, 1-fy1,
                                x-camera.x, y0-camera.y, z1-camera.z, 1-fz1, 1-fy0,
                                x-camera.x, y0-camera.y, z0-camera.z, 1-fz0, 1-fy0,
                                x-camera.x, y1-camera.y, z0-camera.z, 1-fz0, 1-fy1, red, green, blue);
                    } else {
                        quad(matrix, sprite,
                                x-camera.x, y1-camera.y, z0-camera.z, fz0, 1-fy1,
                                x-camera.x, y0-camera.y, z0-camera.z, fz0, 1-fy0,
                                x-camera.x, y0-camera.y, z1-camera.z, fz1, 1-fy0,
                                x-camera.x, y1-camera.y, z1-camera.z, fz1, 1-fy1, red, green, blue);
                    }
                }
            }
        } else if (face.getAxis() == Direction.Axis.Y) {
            double y = (patch.minY + patch.maxY) * 0.5D + ny;
            for (int iz = floorCell(patch.minZ); iz < ceilCell(patch.maxZ); iz++) {
                double z0 = Math.max(patch.minZ, iz), z1 = Math.min(patch.maxZ, iz + 1.0D);
                float fz0 = (float)(z0 - iz), fz1 = (float)(z1 - iz);
                for (int ix = floorCell(patch.minX); ix < ceilCell(patch.maxX); ix++) {
                    double x0 = Math.max(patch.minX, ix), x1 = Math.min(patch.maxX, ix + 1.0D);
                    float fx0 = (float)(x0 - ix), fx1 = (float)(x1 - ix);
                    if (face == Direction.UP) {
                        quad(matrix, sprite,
                                x0-camera.x, y-camera.y, z0-camera.z, fx0, fz0,
                                x0-camera.x, y-camera.y, z1-camera.z, fx0, fz1,
                                x1-camera.x, y-camera.y, z1-camera.z, fx1, fz1,
                                x1-camera.x, y-camera.y, z0-camera.z, fx1, fz0, red, green, blue);
                    } else {
                        quad(matrix, sprite,
                                x0-camera.x, y-camera.y, z1-camera.z, fx0, 1-fz1,
                                x0-camera.x, y-camera.y, z0-camera.z, fx0, 1-fz0,
                                x1-camera.x, y-camera.y, z0-camera.z, fx1, 1-fz0,
                                x1-camera.x, y-camera.y, z1-camera.z, fx1, 1-fz1, red, green, blue);
                    }
                }
            }
        } else {
            double z = (patch.minZ + patch.maxZ) * 0.5D + nz;
            for (int iy = floorCell(patch.minY); iy < ceilCell(patch.maxY); iy++) {
                double y0 = Math.max(patch.minY, iy), y1 = Math.min(patch.maxY, iy + 1.0D);
                float fy0 = (float)(y0 - iy), fy1 = (float)(y1 - iy);
                for (int ix = floorCell(patch.minX); ix < ceilCell(patch.maxX); ix++) {
                    double x0 = Math.max(patch.minX, ix), x1 = Math.min(patch.maxX, ix + 1.0D);
                    float fx0 = (float)(x0 - ix), fx1 = (float)(x1 - ix);
                    if (face == Direction.SOUTH) {
                        quad(matrix, sprite,
                                x0-camera.x, y1-camera.y, z-camera.z, fx0, 1-fy1,
                                x0-camera.x, y0-camera.y, z-camera.z, fx0, 1-fy0,
                                x1-camera.x, y0-camera.y, z-camera.z, fx1, 1-fy0,
                                x1-camera.x, y1-camera.y, z-camera.z, fx1, 1-fy1, red, green, blue);
                    } else {
                        quad(matrix, sprite,
                                x1-camera.x, y1-camera.y, z-camera.z, 1-fx1, 1-fy1,
                                x1-camera.x, y0-camera.y, z-camera.z, 1-fx1, 1-fy0,
                                x0-camera.x, y0-camera.y, z-camera.z, 1-fx0, 1-fy0,
                                x0-camera.x, y1-camera.y, z-camera.z, 1-fx0, 1-fy1, red, green, blue);
                    }
                }
            }
        }
    }

    private static void quad(Matrix4f matrix, TextureAtlasSprite sprite,
                             double x1,double y1,double z1,float u1,float v1,
                             double x2,double y2,double z2,float u2,float v2,
                             double x3,double y3,double z3,float u3,float v3,
                             double x4,double y4,double z4,float u4,float v4,
                             int red, int green, int blue) {
        vertex(matrix,sprite,x1,y1,z1,u1,v1,red,green,blue);
        vertex(matrix,sprite,x2,y2,z2,u2,v2,red,green,blue);
        vertex(matrix,sprite,x3,y3,z3,u3,v3,red,green,blue);
        vertex(matrix,sprite,x4,y4,z4,u4,v4,red,green,blue);
    }

    private static void vertex(Matrix4f matrix, TextureAtlasSprite sprite,
                               double x, double y, double z, float u, float v,
                               int red, int green, int blue) {
        BUILDER.vertex(matrix, (float)x, (float)y, (float)z)
                .uv(sprite.getU(u * sprite.getWidth()), sprite.getV(v * sprite.getHeight()))
                .color(red, green, blue, 196)
                .endVertex();
    }

    private static int floorCell(double value) {
        return (int)Math.floor(value + 1.0E-7D);
    }

    private static int ceilCell(double value) {
        return (int)Math.ceil(value - 1.0E-7D);
    }
}
