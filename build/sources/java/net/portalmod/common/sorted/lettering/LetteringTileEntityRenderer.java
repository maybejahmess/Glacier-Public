package net.portalmod.common.sorted.lettering;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.block.BlockState;

public class LetteringTileEntityRenderer extends TileEntityRenderer<LetteringTileEntity> {
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final float EPS = 0.002F;

    public LetteringTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(LetteringTileEntity tile, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight, int packedOverlay) {
        buffer = buffer;
        BlockState state = tile.getBlockState();
        if (!(state.getBlock() instanceof LetteringBlock)) return;

        Direction facing = state.getValue(LetteringBlock.FACING);
        ResourceLocation texture = new ResourceLocation("glacier", "textures/block/lettering/lettering_" + tile.getLetterId() + ".png");
        IVertexBuilder builder = buffer.getBuffer(RenderType.entityTranslucent(texture));

        int rgb = tile.getColorRgb();
        float r = ((rgb >> 16) & 255) / 255.0F;
        float g = ((rgb >> 8) & 255) / 255.0F;
        float b = (rgb & 255) / 255.0F;
        int light = tile.isGlowing() ? FULL_BRIGHT : packedLight;

        int scale = Math.max(1, Math.min(16, tile.getScale()));
        float minUPos = tile.getOffsetX() / 16.0F;
        float maxUPos = (tile.getOffsetX() + scale) / 16.0F;
        float minVPos = tile.getOffsetY() / 16.0F;
        float maxVPos = (tile.getOffsetY() + scale) / 16.0F;

        MatrixStack.Entry entry = matrixStack.last();
        Matrix4f pose = entry.pose();
        Matrix3f normal = entry.normal();

        switch (facing) {
            case SOUTH:
                quad(builder, pose, normal, minUPos, minVPos, 1.0F - EPS, maxUPos, maxVPos, 1.0F - EPS, 0, 0, 1, r, g, b, light);
                break;
            case EAST:
                quadX(builder, pose, normal, 1.0F - EPS, minUPos, minVPos, maxUPos, maxVPos, 1, 0, 0, r, g, b, light);
                break;
            case WEST:
                quadX(builder, pose, normal, EPS, minUPos, minVPos, maxUPos, maxVPos, -1, 0, 0, r, g, b, light);
                break;
            case UP:
                quadY(builder, pose, normal, 1.0F - EPS, minUPos, minVPos, maxUPos, maxVPos, 0, 1, 0, r, g, b, light);
                break;
            case DOWN:
                quadY(builder, pose, normal, EPS, minUPos, minVPos, maxUPos, maxVPos, 0, -1, 0, r, g, b, light);
                break;
            case NORTH:
            default:
                quad(builder, pose, normal, minUPos, minVPos, EPS, maxUPos, maxVPos, EPS, 0, 0, -1, r, g, b, light);
                break;
        }
    }

    private void quad(IVertexBuilder builder, Matrix4f pose, Matrix3f normal, float minX, float minY, float z, float maxX, float maxY, float z2, int nx, int ny, int nz, float r, float g, float b, int light) {
        vertex(builder, pose, normal, minX, maxY, z, 0, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, maxX, maxY, z, 1, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, maxX, minY, z2, 1, 1, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, minX, minY, z2, 0, 1, nx, ny, nz, r, g, b, light);
    }

    private void quadX(IVertexBuilder builder, Matrix4f pose, Matrix3f normal, float x, float minZ, float minY, float maxZ, float maxY, int nx, int ny, int nz, float r, float g, float b, int light) {
        vertex(builder, pose, normal, x, maxY, minZ, 0, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, x, maxY, maxZ, 1, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, x, minY, maxZ, 1, 1, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, x, minY, minZ, 0, 1, nx, ny, nz, r, g, b, light);
    }

    private void quadY(IVertexBuilder builder, Matrix4f pose, Matrix3f normal, float y, float minX, float minZ, float maxX, float maxZ, int nx, int ny, int nz, float r, float g, float b, int light) {
        vertex(builder, pose, normal, minX, y, minZ, 0, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, maxX, y, minZ, 1, 0, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, maxX, y, maxZ, 1, 1, nx, ny, nz, r, g, b, light);
        vertex(builder, pose, normal, minX, y, maxZ, 0, 1, nx, ny, nz, r, g, b, light);
    }

    private void vertex(IVertexBuilder builder, Matrix4f pose, Matrix3f normal, float x, float y, float z, float u, float v, int nx, int ny, int nz, float r, float g, float b, int light) {
        builder.vertex(pose, x, y, z)
                .color(r, g, b, 1.0F)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }
}
