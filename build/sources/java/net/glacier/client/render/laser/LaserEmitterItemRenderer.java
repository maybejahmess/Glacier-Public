package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.init.BlockInit;
import net.glacier.util.DyedLaserUtil;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Item renderer for the centered and lowered full-block Laser Emitters. */
public class LaserEmitterItemRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_boxuv_full.png");
    private static final ResourceLocation LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_boxuv_full_lowered.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_boxuv_full.png");
    private static final ResourceLocation HYPERFLUID_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_boxuv_full_lowered.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_boxuv_full.png");
    private static final ResourceLocation DYED_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_boxuv_full_lowered.png");

    private final LaserEmitterFullCenteredModel centeredModel = new LaserEmitterFullCenteredModel();
    private final LoweredLaserEmitterFullModel loweredModel = new LoweredLaserEmitterFullModel();

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack matrixStack, IRenderTypeBuffer buffer,
                             int packedLight, int packedOverlay) {
        Block block = stack.getItem() instanceof BlockItem
                ? ((BlockItem) stack.getItem()).getBlock()
                : null;
        boolean lowered = block == BlockInit.LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserEmitterBlock(block);

        matrixStack.pushPose();

        /* Regression fix: Forge has already applied the exact item JSON display transform before invoking this custom renderer. */
        matrixStack.translate(0.5D, 1.50D, 0.5D);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        ResourceLocation texture = itemEmitterTexture(block, lowered);
        if (lowered) {
            this.loweredModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(texture)),
                    packedLight,
                    packedOverlay,
                    itemRed(stack),
                    itemGreen(stack),
                    itemBlue(stack),
                    1.0F);
        } else {
            this.centeredModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(texture)),
                    packedLight,
                    packedOverlay,
                    itemRed(stack),
                    itemGreen(stack),
                    itemBlue(stack),
                    1.0F);
        }

        matrixStack.popPose();
    }

    private static ResourceLocation itemEmitterTexture(Block block, boolean lowered) {
        if (block == BlockInit.HYPERFLUID_LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()) {
            return lowered ? HYPERFLUID_LOWERED_TEXTURE : HYPERFLUID_TEXTURE;
        }
        if (DyedLaserUtil.isDyedLaserBlock(block)) {
            return lowered ? DYED_LOWERED_TEXTURE : DYED_TEXTURE;
        }
        return lowered ? LOWERED_TEXTURE : TEXTURE;
    }

    private static float itemRed(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null
                ? DyedLaserUtil.red(stack.getItem())
                : 1.0F;
    }

    private static float itemGreen(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null
                ? DyedLaserUtil.green(stack.getItem())
                : 1.0F;
    }

    private static float itemBlue(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null
                ? DyedLaserUtil.blue(stack.getItem())
                : 1.0F;
    }
}
