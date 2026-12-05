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

/** Java item/hand renderer for Laser Relay. */
public class LaserRelayItemRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_relay_boxuv.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_relay_boxuv.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_relay_boxuv.png");

    private final LaserRelayModel model = new LaserRelayModel();

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack matrixStack, IRenderTypeBuffer buffer,
                             int packedLight, int packedOverlay) {
        this.model.setMountedAgainstBlock(false);
        this.model.setRelayActiveModel(false);
        this.model.setupRelayAnimation(0.0F);

        matrixStack.pushPose();

        /* Render in item-space, not blockstate JSON-space. */
        matrixStack.translate(0.5D, 1.42D, 0.5D);

        if (transformType == ItemCameraTransforms.TransformType.GUI) {
            // Inventory icon was sitting a bit too high after the hand-item raise.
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

        /* Entity-model axis flip. */
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        ResourceLocation texture = itemRelayTexture(stack);

        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                packedLight,
                packedOverlay,
                itemRed(stack),
                itemGreen(stack),
                itemBlue(stack),
                1.0F);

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

    private static ResourceLocation itemRelayTexture(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem) {
            net.minecraft.block.Block block = ((BlockItem) stack.getItem()).getBlock();
            if (block == BlockInit.HYPERFLUID_LASER_RELAY.get()) return HYPERFLUID_TEXTURE;
            if (DyedLaserUtil.isDyedLaserBlock(block)) return DYED_TEXTURE;
        }
        return TEXTURE;
    }

}
