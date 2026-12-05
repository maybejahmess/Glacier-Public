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

public class WallLaserCatcherItemRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/wall_laser_catcher_boxuv.png");
    private static final ResourceLocation LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_wall_laser_catcher_boxuv.png");
    private static final ResourceLocation HYPERFLUID_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_wall_laser_catcher_boxuv.png");
    private static final ResourceLocation DYED_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_lowered_laser_catcher_boxuv.png");

    private final WallLaserCatcherModel model = new WallLaserCatcherModel(false);
    private final LoweredWallLaserCatcherModel loweredModel = new LoweredWallLaserCatcherModel();

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack matrixStack, IRenderTypeBuffer buffer,
                             int packedLight, int packedOverlay) {
        boolean lowered = stack.getItem() instanceof BlockItem
                && (((BlockItem) stack.getItem()).getBlock() == BlockInit.WALL_LASER_CATCHER_LOWERED.get()
                || ((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isWallLoweredDyedLaserCatcherBlock(((BlockItem) stack.getItem()).getBlock()));
        boolean hyperfluid = stack.getItem() instanceof BlockItem
                && (((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_WALL_LASER_CATCHER.get()
                || ((BlockItem) stack.getItem()).getBlock() == BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isWallLoweredDyedLaserCatcherBlock(((BlockItem) stack.getItem()).getBlock()));

        if (lowered) {
            this.loweredModel.setupCatcherAnimation(false, 0.0F);
        } else {
            this.model.setupCatcherAnimation(false, 0.0F);
        }

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 1.42D, 0.5D);

        if (transformType == ItemCameraTransforms.TransformType.GUI) {
            matrixStack.translate(0.0D, -0.18D, 0.0D);
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(25.0F));
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(225.0F));
            matrixStack.scale(0.58F, 0.58F, 0.58F);
        } else if (transformType == ItemCameraTransforms.TransformType.GROUND) {
            matrixStack.scale(0.38F, 0.38F, 0.38F);
        } else if (transformType == ItemCameraTransforms.TransformType.FIXED) {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
            matrixStack.scale(0.55F, 0.55F, 0.55F);
        } else {
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(35.0F));
            matrixStack.scale(0.50F, 0.50F, 0.50F);
        }

        matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
        matrixStack.translate(0.0D, 1.0D, 0.85D);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);
        if (lowered) {
            this.loweredModel.renderToBuffer(matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(itemWallCatcherTexture(stack, true))),
                    packedLight, packedOverlay,
                    itemRed(stack),
                    itemGreen(stack),
                    itemBlue(stack),
                    1.0F);
        } else {
            this.model.renderToBuffer(matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(itemWallCatcherTexture(stack, false))),
                    packedLight, packedOverlay,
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

    private static ResourceLocation itemWallCatcherTexture(ItemStack stack, boolean lowered) {
        if (stack.getItem() instanceof BlockItem) {
            net.minecraft.block.Block block = ((BlockItem) stack.getItem()).getBlock();
            if (block == BlockInit.HYPERFLUID_WALL_LASER_CATCHER.get() || block == BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get()) {
                return lowered ? HYPERFLUID_LOWERED_TEXTURE : HYPERFLUID_TEXTURE;
            }
            if (DyedLaserUtil.isDyedLaserBlock(block)) {
                return lowered ? DYED_LOWERED_TEXTURE : DYED_TEXTURE;
            }
        }
        return lowered ? LOWERED_TEXTURE : TEXTURE;
    }

}
