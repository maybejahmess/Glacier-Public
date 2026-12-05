package net.portalmod.common.sorted.turret.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretRenderer;

public class GrindTurretRenderer extends TurretRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation("glacier", "textures/entity/turret/grind_turret.png");

    public GrindTurretRenderer(EntityRendererManager manager) {
        super(manager);
    }

    @Override
    public void render(TurretEntity turret, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        super.render(turret, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(TurretEntity turret) {
        return TEXTURE;
    }
}
