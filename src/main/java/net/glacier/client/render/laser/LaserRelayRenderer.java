package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.laser.LaserRelayBlock;
import net.glacier.common.sorted.laser.LaserRelayTileEntity;
import net.glacier.init.BlockInit;
import net.glacier.util.DyedLaserUtil;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.world.World;

/** Tile renderer for the Java-model Laser Relay. */
public class LaserRelayRenderer extends TileEntityRenderer<LaserRelayTileEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_relay_boxuv.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_relay_boxuv.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_relay_boxuv.png");

    /* Push the Java model 6.75 pixels into the support block. */
    private static final double SUPPORT_EMBED = 6.9D / 16.0D;
    private static final double BOTTOM_SUPPORT_FLUSH_ADJUST = 0.25D / 16.0D;
    private static final double CENTER = 0.5D;

    private final LaserRelayModel model = new LaserRelayModel();

    public LaserRelayRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(LaserRelayTileEntity tile) {
        return true;
    }

    public int getViewDistance() {
        return 512;
    }

    @Override
    public void render(LaserRelayTileEntity tile, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int packedLight, int overlay) {
        BlockState state = tile.getBlockState();
        if (!(state.getBlock() instanceof LaserRelayBlock)) {
            return;
        }

        Direction facing = state.getValue(LaserRelayBlock.FACING);
        boolean active = state.getValue(LaserRelayBlock.ENABLED);
        boolean mountedAgainstBlock = isMountedAgainstBlock(tile, facing);
        // The model now keeps the same visible support pieces in both states.
        this.model.setMountedAgainstBlock(mountedAgainstBlock);
        this.model.setRelayActiveModel(active);
        this.model.setupRelayAnimation(tile.getClientRelaySpinAngle(partialTicks));

        matrixStack.pushPose();
        translateToFacingOrigin(matrixStack, facing);
        rotateToFacing(matrixStack, facing);

        /* Blockbench's 1.15/1.16 Java entity export expects the normal entity-model axis flip. */
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        ResourceLocation texture = getRelayTexture(state.getBlock());

        this.model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                packedLight,
                overlay,
                modelRed(state.getBlock()),
                modelGreen(state.getBlock()),
                modelBlue(state.getBlock()),
                1.0F);

        matrixStack.popPose();
    }

    private static ResourceLocation getRelayTexture(net.minecraft.block.Block block) {
        if (block == BlockInit.HYPERFLUID_LASER_RELAY.get()) {
            return HYPERFLUID_TEXTURE;
        }
        if (DyedLaserUtil.isDyedLaserRelayBlock(block)) {
            return DYED_TEXTURE;
        }
        return TEXTURE;
    }

    private static float modelRed(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserRelayBlock(block) ? DyedLaserUtil.red(block) : 1.0F;
    }

    private static float modelGreen(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserRelayBlock(block) ? DyedLaserUtil.green(block) : 1.0F;
    }

    private static float modelBlue(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserRelayBlock(block) ? DyedLaserUtil.blue(block) : 1.0F;
    }

    private static boolean isMountedAgainstBlock(LaserRelayTileEntity tile, Direction facing) {
        World world = tile.getLevel();
        if (world == null) {
            return false;
        }

        BlockPos supportPos = tile.getBlockPos().relative(facing.getOpposite());
        return !world.isEmptyBlock(supportPos);
    }

    private static void translateToFacingOrigin(MatrixStack matrixStack, Direction facing) {
        /* Placement cleanup: center every non-support axis exactly at 0.5 so the relay no longer sits a hair to one side and peeks through the. */
        switch (facing) {
            case DOWN:
                // Support block is above, so embed upward.
                matrixStack.translate(CENTER, -1.0D + SUPPORT_EMBED - BOTTOM_SUPPORT_FLUSH_ADJUST, CENTER);
                break;
            case SOUTH:
                // Support block is north, so embed north.
                matrixStack.translate(CENTER, CENTER, 2.0D - SUPPORT_EMBED);
                break;
            case NORTH:
                // Support block is south, so embed south.
                matrixStack.translate(CENTER, CENTER, -1.0D + SUPPORT_EMBED);
                break;
            case EAST:
                // Support block is west, so embed west.
                matrixStack.translate(2.0D - SUPPORT_EMBED, CENTER, CENTER);
                break;
            case WEST:
                // Support block is east, so embed east.
                matrixStack.translate(-1.0D + SUPPORT_EMBED, CENTER, CENTER);
                break;
            case UP:
            default:
                // Support block is below, so embed downward.
                matrixStack.translate(CENTER, 2.0D - SUPPORT_EMBED, CENTER);
                break;
        }
    }

    private static void rotateToFacing(MatrixStack matrixStack, Direction facing) {
        /* Default Java model orientation = FACING UP. */
        switch (facing) {
            case DOWN:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(180.0F));
                break;
            case SOUTH:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
                break;
            case NORTH:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
                break;
            case EAST:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(-90.0F));
                break;
            case WEST:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(90.0F));
                break;
            case UP:
            default:
                break;
        }
    }
}
