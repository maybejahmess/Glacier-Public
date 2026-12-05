package net.portalmod.common.sorted.cube.fizzleproof;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeRenderer;

/** Fizzle-Proof Cube renderer using your editable base texture and local copies of PortalMod's storage cube glow/active-glow textures. */
public class FizzleProofCubeRenderer extends CubeRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/fizzle_proof_cube.png");

    public FizzleProofCubeRenderer(EntityRendererManager erm) {
        super(erm);
        this.addLayer(new FizzleProofCubeGlowLayer<>(this));
    }

    @Override
    public void render(Cube cube, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        buffer = buffer;
        super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return TEXTURE;
    }
}
