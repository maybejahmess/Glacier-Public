package net.portalmod.common.sorted.lettering;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;

import java.util.List;
import java.util.Locale;

public class LetteringHostTileEntityRenderer extends TileEntityRenderer<LetteringHostTileEntity> {
    public LetteringHostTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(LetteringHostTileEntity te, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int light, int overlay) {
        buffer = buffer;
        // Legacy fallback only.
        return;
    }

    // PortalMod antline-style surface overlay depth.
    private static final float ANTLINE_SURFACE_D = 0.001F;
    private static final float ANTLINE_SURFACE_U = 0.999F;




    private void renderPart(LetterPart part, MatrixStack ms, IRenderTypeBuffer buffer, int light) {
        ResourceLocation texture = new ResourceLocation("glacier", "textures/block/lettering/lettering_" + part.letterId + ".png");
        IVertexBuilder vb = buffer.getBuffer(RenderType.entityTranslucent(texture));

        float[] rgb = accurateDyeRgb(part.color);
        float r = rgb[0];
        float g = rgb[1];
        float b = rgb[2];

        if (part.glowing) {
            float[] glow = accurateGlowRgb(part.color);
            r = glow[0];
            g = glow[1];
            b = glow[2];
        }

        float minA = part.offsetX / 16.0F;
        float minB = part.offsetY / 16.0F;
        float maxA = (part.offsetX + part.scale) / 16.0F;
        float maxB = (part.offsetY + part.scale) / 16.0F;

        drawFace(ms, vb, part.face, part.rotation, minA, minB, maxA, maxB, r, g, b, 1.0F, light);
    }

    private static float[] accurateDyeRgb(net.minecraft.item.DyeColor color) {
        if (color == null) color = net.minecraft.item.DyeColor.WHITE;

        // Vanilla-style dye/wool colors, normalized from common Minecraft dye RGB values.
        switch (color) {
            case WHITE: return rgb(249, 255, 254);
            case ORANGE: return rgb(249, 128, 29);
            case MAGENTA: return rgb(199, 78, 189);
            case LIGHT_BLUE: return rgb(58, 179, 218);
            case YELLOW: return rgb(254, 216, 61);
            case LIME: return rgb(128, 199, 31);
            case PINK: return rgb(243, 139, 170);
            case GRAY: return rgb(71, 79, 82);
            case LIGHT_GRAY: return rgb(157, 157, 151);
            case CYAN: return rgb(22, 156, 156);
            case PURPLE: return rgb(137, 50, 184);
            case BLUE: return rgb(60, 68, 170);
            case BROWN: return rgb(131, 84, 50);
            case GREEN: return rgb(94, 124, 22);
            case RED: return rgb(176, 46, 38);
            case BLACK: return rgb(29, 29, 33);
            default: return rgb(249, 255, 254);
        }
    }

    private static float[] accurateGlowRgb(net.minecraft.item.DyeColor color) {
        if (color == null) color = net.minecraft.item.DyeColor.WHITE;

        // Slightly brighter/saturated dye-specific glow colors.
        switch (color) {
            case WHITE: return rgb(255, 255, 245);
            case ORANGE: return rgb(255, 150, 45);
            case MAGENTA: return rgb(235, 95, 225);
            case LIGHT_BLUE: return rgb(90, 210, 255);
            case YELLOW: return rgb(255, 235, 75);
            case LIME: return rgb(155, 235, 55);
            case PINK: return rgb(255, 165, 195);
            case GRAY: return rgb(100, 110, 115);
            case LIGHT_GRAY: return rgb(190, 190, 185);
            case CYAN: return rgb(35, 205, 205);
            case PURPLE: return rgb(170, 80, 230);
            case BLUE: return rgb(85, 95, 225);
            case BROWN: return rgb(165, 105, 60);
            case GREEN: return rgb(120, 160, 35);
            case RED: return rgb(230, 65, 55);
            case BLACK: return rgb(55, 55, 65);
            default: return rgb(255, 255, 245);
        }
    }

    private static float[] rgb(int r, int g, int b) {
        return new float[] {r / 255.0F, g / 255.0F, b / 255.0F};
    }

    private static void drawFace(MatrixStack ms, IVertexBuilder vb, Direction face, Direction rotation,
                                 float minA, float minB, float maxA, float maxB,
                                 float r, float g, float b, float a, int light) {
        MatrixStack.Entry e = ms.last();
        float z = 0.001F;

        switch (face) {
            case SOUTH:
                // South wall only: flipped.
                quad(vb, e,
                        maxA, minB, 1.0F - z,
                        minA, minB, 1.0F - z,
                        minA, maxB, 1.0F - z,
                        maxA, maxB, 1.0F - z,
                        r, g, b, a, light);
                break;
            case NORTH:
                quad(vb, e,
                        minA, minB, z,
                        maxA, minB, z,
                        maxA, maxB, z,
                        minA, maxB, z,
                        r, g, b, a, light);
                break;
            case EAST:
                quad(vb, e,
                        1.0F - z, minB, minA,
                        1.0F - z, minB, maxA,
                        1.0F - z, maxB, maxA,
                        1.0F - z, maxB, minA,
                        r, g, b, a, light);
                break;
            case WEST:
                quad(vb, e,
                        z, minB, maxA,
                        z, minB, minA,
                        z, maxB, minA,
                        z, maxB, maxA,
                        r, g, b, a, light);
                break;
            case UP:
            case DOWN:
            default:
                // Floor and roof lettering variants are disabled.
                break;
        }
    }

    private static void quad(IVertexBuilder vb, MatrixStack.Entry e,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float r, float g, float b, float a, int light) {
        v(vb, e, x1, y1, z1, 0, 1, r, g, b, a, light);
        v(vb, e, x2, y2, z2, 1, 1, r, g, b, a, light);
        v(vb, e, x3, y3, z3, 1, 0, r, g, b, a, light);
        v(vb, e, x4, y4, z4, 0, 0, r, g, b, a, light);
    }

    private static void v(IVertexBuilder vb, MatrixStack.Entry e, float x, float y, float z, float u, float v,
                          float r, float g, float b, float a, int light) {
        Matrix4f pose = e.pose();
        vb.vertex(pose, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(e.normal(), 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
