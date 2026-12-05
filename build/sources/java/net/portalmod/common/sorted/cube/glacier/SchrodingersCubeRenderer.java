package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;

/** Same visual render behavior as the redirection cube, using Null's Schrödinger cube texture. */
public class SchrodingersCubeRenderer extends GlacierCubeRenderer {
    public SchrodingersCubeRenderer(EntityRendererManager manager) {
        super(manager, "schrodingers_cube");
    }

    @Override
    public void render(Cube cube, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    protected RenderType getRenderType(Cube cube, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(cube);

        if (bodyVisible || translucent) {
            return RenderType.entityTranslucent(texture);
        }

        return glowing ? RenderType.outline(texture) : null;
    }
}
