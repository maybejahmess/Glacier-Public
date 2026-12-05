package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeRenderer;

/** Battery Cube renderer. */
public class BatteryCubeRenderer extends CubeRenderer {
    protected static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/battery_cube.png");

    public BatteryCubeRenderer(EntityRendererManager manager) {
        super(manager);
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return TEXTURE;
    }

    @Override
    public void render(Cube cube, float entityYaw, float partialTicks,
                       MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        /* Body render stays PortalMod's normal CubeRenderer path. */
        IRenderTypeBuffer cubeBuffer = buffer;
        super.render(cube, entityYaw, partialTicks, matrixStack, cubeBuffer, packedLight);

        /* Do not use Minecraft's LayerRenderer callback for the floating icon. */
        if (cube instanceof BatteryCubeBase && !cube.isFizzling()) {
            BatteryCubeIndicatorLayer.renderBillboard(
                    (BatteryCubeBase) cube,
                    partialTicks,
                    matrixStack,
                    buffer,
                    this.entityRenderDispatcher
            );
        }
    }
}
