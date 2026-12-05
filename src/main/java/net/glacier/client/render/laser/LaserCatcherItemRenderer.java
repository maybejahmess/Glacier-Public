package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.init.BlockInit;
import net.glacier.util.DyedLaserUtil;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

/** Java item/hand renderer for Laser Catcher. */
public class LaserCatcherItemRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_catcher_boxuv_full.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_catcher_boxuv_full.png");
    private static final ResourceLocation LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation HYPERFLUID_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_catcher_boxuv_full.png");
    private static final ResourceLocation DYED_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_lowered_laser_catcher_boxuv.png");

    private final LaserCatcherModel model = new LaserCatcherModel(false);
    private final LoweredLaserCatcherFullModel loweredModel = new LoweredLaserCatcherFullModel();

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack matrixStack, IRenderTypeBuffer buffer,
                             int packedLight, int packedOverlay) {
        boolean lowered = stack.getItem() instanceof BlockItem
                && (((BlockItem) stack.getItem()).getBlock() == BlockInit.LASER_CATCHER_LOWERED.get()
                || ((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserCatcherBlock(((BlockItem) stack.getItem()).getBlock()));
        boolean hyperfluid = stack.getItem() instanceof BlockItem
                && (((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_LASER_CATCHER.get()
                || ((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserCatcherBlock(((BlockItem) stack.getItem()).getBlock()));

        if (lowered) {
            this.loweredModel.setupCatcherAnimation(false, 0.0F);
        } else {
            this.model.setupCatcherAnimation(false, 0.0F);
        }

        matrixStack.pushPose();

        boolean thirdPersonFullCatcher = transformType == ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND
                || transformType == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND;

        /* All full Catcher item variants now receive their third-person rotation/translation/scale in their item-model JSON. */
        if (!thirdPersonFullCatcher) {
            matrixStack.translate(0.5D, 1.08D, 0.5D);
        }

        if (transformType == ItemCameraTransforms.TransformType.GUI) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(30.0F));
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(225.0F));
            matrixStack.scale(0.62F, 0.62F, 0.62F);
        } else if (transformType == ItemCameraTransforms.TransformType.GROUND) {
            matrixStack.scale(0.35F, 0.35F, 0.35F);
        } else if (transformType == ItemCameraTransforms.TransformType.FIXED) {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
            matrixStack.scale(0.55F, 0.55F, 0.55F);
        } else if (transformType == ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND
                || transformType == ItemCameraTransforms.TransformType.THIRD_PERSON_LEFT_HAND) {
            /* Forge has already applied the Catcher-only camera transform from the item JSON. */
            matrixStack.translate(0.5D, 1.50D, 0.5D);
        } else if (transformType == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND) {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(315.0F));
            matrixStack.scale(0.42F, 0.42F, 0.42F);
        } else {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(135.0F));
            matrixStack.scale(0.42F, 0.42F, 0.42F);
        }

        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        if (lowered) {
            this.loweredModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(itemCatcherTexture(stack, true))),
                    packedLight,
                    packedOverlay,
                    itemRed(stack),
                    itemGreen(stack),
                    itemBlue(stack),
                    1.0F);
        } else {
            ResourceLocation texture = itemCatcherTexture(stack, false);
            this.model.renderToBuffer(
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

    private static float itemRed(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null ? DyedLaserUtil.red(stack.getItem()) : 1.0F;
    }

    private static float itemGreen(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null ? DyedLaserUtil.green(stack.getItem()) : 1.0F;
    }

    private static float itemBlue(ItemStack stack) {
        return DyedLaserUtil.getColorForLaserItem(stack.getItem()) != null ? DyedLaserUtil.blue(stack.getItem()) : 1.0F;
    }

    private static ResourceLocation itemCatcherTexture(ItemStack stack, boolean lowered) {
        if (stack.getItem() instanceof BlockItem) {
            net.minecraft.block.Block block = ((BlockItem) stack.getItem()).getBlock();
            if (block == BlockInit.HYPERFLUID_LASER_CATCHER.get() || block == BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()) {
                return lowered ? HYPERFLUID_LOWERED_TEXTURE : HYPERFLUID_TEXTURE;
            }
            if (DyedLaserUtil.isDyedLaserBlock(block)) {
                return lowered ? DYED_LOWERED_TEXTURE : DYED_TEXTURE;
            }
        }
        return lowered ? LOWERED_TEXTURE : TEXTURE;
    }

}
