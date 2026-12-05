package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.laser.LaserCatcherBlock;
import net.glacier.common.sorted.laser.LaserCatcherTileEntity;
import net.glacier.common.sorted.laser.LoweredLaserCatcherBlock;
import net.glacier.common.sorted.laser.LoweredWallLaserCatcherBlock;
import net.glacier.common.sorted.laser.WallLaserCatcherBlock;
import net.glacier.init.BlockInit;
import net.glacier.util.DyedLaserUtil;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

/** Tile renderer for the Java-model Laser Catcher. */
public class LaserCatcherRenderer extends TileEntityRenderer<LaserCatcherTileEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_catcher_boxuv_full.png");
    private static final ResourceLocation HYPERFLUID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_catcher_boxuv_full.png");
    private static final ResourceLocation WALL_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/wall_laser_catcher_boxuv.png");
    private static final ResourceLocation HYPERFLUID_WALL_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_wall_laser_catcher_boxuv.png");
    private static final ResourceLocation LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation HYPERFLUID_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_lowered_laser_catcher_boxuv.png");
    private static final ResourceLocation DYED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_catcher_boxuv_full.png");
    private static final ResourceLocation DYED_WALL_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_wall_laser_catcher_boxuv.png");
    private static final ResourceLocation DYED_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_lowered_laser_catcher_boxuv.png");
    private static final double PROTRUDING_FLOOR_CEILING_SINK = 8.0D / 16.0D;


    private static RenderType loweredCatcherRenderType(ResourceLocation texture) {
        /* Keep the uploaded lowered catcher alpha. */
        return RenderType.entityTranslucent(texture);
    }

    private final LaserCatcherModel inactiveModel = new LaserCatcherModel(false);
    private final LaserCatcherModel activeModel = new LaserCatcherModel(true);
    private final WallLaserCatcherModel wallInactiveModel = new WallLaserCatcherModel(false);
    private final WallLaserCatcherModel wallActiveModel = new WallLaserCatcherModel(true);
    private final LoweredLaserCatcherFullModel loweredFullInactiveModel = new LoweredLaserCatcherFullModel();
    private final LoweredLaserCatcherFullActiveModel loweredFullActiveModel = new LoweredLaserCatcherFullActiveModel();
    private final LoweredWallLaserCatcherModel loweredWallInactiveModel = new LoweredWallLaserCatcherModel();
    private final LoweredWallLaserCatcherActiveModel loweredWallActiveModel = new LoweredWallLaserCatcherActiveModel();

    public LaserCatcherRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(LaserCatcherTileEntity tile) {
        return true;
    }

    public int getViewDistance() {
        return 512;
    }

    private static boolean isFullLoweredLaserCatcherBlock(net.minecraft.block.Block block) {
        return block == BlockInit.LASER_CATCHER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserCatcherBlock(block);
    }

    private static boolean isWallLoweredLaserCatcherBlock(net.minecraft.block.Block block) {
        return block == BlockInit.WALL_LASER_CATCHER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get()
                || DyedLaserUtil.isWallLoweredDyedLaserCatcherBlock(block);
    }

    private static boolean isThermalHyperfluidLaserCatcherBlock(net.minecraft.block.Block block) {
        return block == BlockInit.HYPERFLUID_LASER_CATCHER.get()
                || block == BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_CATCHER.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get();
    }

    private static float modelRed(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserBlock(block) ? DyedLaserUtil.red(block) : 1.0F;
    }

    private static float modelGreen(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserBlock(block) ? DyedLaserUtil.green(block) : 1.0F;
    }

    private static float modelBlue(net.minecraft.block.Block block) {
        return DyedLaserUtil.isDyedLaserBlock(block) ? DyedLaserUtil.blue(block) : 1.0F;
    }

    private static ResourceLocation fullCatcherTexture(net.minecraft.block.Block block) {
        if (isThermalHyperfluidLaserCatcherBlock(block)) return HYPERFLUID_TEXTURE;
        if (DyedLaserUtil.isDyedLaserBlock(block)) return DYED_TEXTURE;
        return TEXTURE;
    }

    private static ResourceLocation wallCatcherTexture(net.minecraft.block.Block block) {
        if (isThermalHyperfluidLaserCatcherBlock(block)) return HYPERFLUID_WALL_TEXTURE;
        if (DyedLaserUtil.isDyedLaserBlock(block)) return DYED_WALL_TEXTURE;
        return WALL_TEXTURE;
    }

    private static ResourceLocation loweredCatcherTexture(net.minecraft.block.Block block) {
        if (isThermalHyperfluidLaserCatcherBlock(block)) return HYPERFLUID_LOWERED_TEXTURE;
        if (DyedLaserUtil.isDyedLaserBlock(block)) return DYED_LOWERED_TEXTURE;
        return LOWERED_TEXTURE;
    }

    @Override
    public void render(LaserCatcherTileEntity tile, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int packedLight, int overlay) {
        BlockState state = tile.getBlockState();
        if (!(state.getBlock() instanceof LaserCatcherBlock)) {
            return;
        }

        Direction facing = state.getValue(LaserCatcherBlock.FACING);
        boolean active = state.getValue(LaserCatcherBlock.ENABLED);

        if (isFullLoweredLaserCatcherBlock(state.getBlock())) {
            renderLoweredFullCatcher(tile, partialTicks, matrixStack, buffer, packedLight, overlay, state, facing, active);
            return;
        }

        if (isWallLoweredLaserCatcherBlock(state.getBlock())) {
            renderLoweredWallCatcher(tile, partialTicks, matrixStack, buffer, packedLight, overlay, state, facing, active);
            return;
        }

        boolean wall = state.getBlock() instanceof WallLaserCatcherBlock;

        matrixStack.pushPose();

        /* Uploaded catcher/wall-catcher Java models default face NORTH. */
        translateCatcherModelToFacing(matrixStack, facing, wall);
        rotateNorthModelToFacing(matrixStack, facing);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        if (wall) {
            WallLaserCatcherModel model = active ? this.wallActiveModel : this.wallInactiveModel;
            model.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            ResourceLocation wallTexture = wallCatcherTexture(state.getBlock());
            model.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(wallTexture)),
                    packedLight,
                    overlay,
                    modelRed(state.getBlock()),
                    modelGreen(state.getBlock()),
                    modelBlue(state.getBlock()),
                    1.0F);
        } else {
            LaserCatcherModel model = active ? this.activeModel : this.inactiveModel;
            ResourceLocation catcherTexture = fullCatcherTexture(state.getBlock());
            model.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            model.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(RenderType.entityTranslucent(catcherTexture)),
                    packedLight,
                    overlay,
                    modelRed(state.getBlock()),
                    modelGreen(state.getBlock()),
                    modelBlue(state.getBlock()),
                    1.0F);
        }

        matrixStack.popPose();
    }

    private void renderLoweredFullCatcher(LaserCatcherTileEntity tile, float partialTicks, MatrixStack matrixStack,
                                          IRenderTypeBuffer buffer, int packedLight, int overlay,
                                          BlockState state, Direction facing, boolean active) {
        Direction placementRotation = state.hasProperty(LoweredLaserCatcherBlock.ROTATION)
                ? state.getValue(LoweredLaserCatcherBlock.ROTATION)
                : Direction.NORTH;

        matrixStack.pushPose();
        translateCatcherModelToFacing(matrixStack, facing, false);
        rotateNorthModelToFacing(matrixStack, facing);
        /* Undo the /artificial one-pixel rear inset. */
        applyLoweredFullRoll(matrixStack, placementRotation);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        if (active) {
            this.loweredFullActiveModel.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            this.loweredFullActiveModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(loweredCatcherRenderType(loweredCatcherTexture(state.getBlock()))),
                    packedLight, overlay,
                    modelRed(state.getBlock()), modelGreen(state.getBlock()), modelBlue(state.getBlock()), 1.0F);
        } else {
            this.loweredFullInactiveModel.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            this.loweredFullInactiveModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(loweredCatcherRenderType(loweredCatcherTexture(state.getBlock()))),
                    packedLight, overlay,
                    modelRed(state.getBlock()), modelGreen(state.getBlock()), modelBlue(state.getBlock()), 1.0F);
        }
        matrixStack.popPose();
    }

    private void renderLoweredWallCatcher(LaserCatcherTileEntity tile, float partialTicks, MatrixStack matrixStack,
                                          IRenderTypeBuffer buffer, int packedLight, int overlay,
                                          BlockState state, Direction facing, boolean active) {
        Direction placementRotation = state.hasProperty(LoweredWallLaserCatcherBlock.ROTATION)
                ? state.getValue(LoweredWallLaserCatcherBlock.ROTATION)
                : Direction.NORTH;

        matrixStack.pushPose();
        translateLoweredWallModelToFacing(matrixStack, facing, placementRotation);
        rotateNorthModelToFacing(matrixStack, facing);
        /* Match the lowered wall emitter transform again. */
        applyLoweredRoll(matrixStack, placementRotation);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        if (active) {
            this.loweredWallActiveModel.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            this.loweredWallActiveModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(loweredCatcherRenderType(loweredCatcherTexture(state.getBlock()))),
                    packedLight, overlay,
                    modelRed(state.getBlock()), modelGreen(state.getBlock()), modelBlue(state.getBlock()), 1.0F);
        } else {
            this.loweredWallInactiveModel.setupCatcherAnimation(tile.getClientCatcherSpinAngle(partialTicks));
            this.loweredWallInactiveModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(loweredCatcherRenderType(loweredCatcherTexture(state.getBlock()))),
                    packedLight, overlay,
                    modelRed(state.getBlock()), modelGreen(state.getBlock()), modelBlue(state.getBlock()), 1.0F);
        }
        matrixStack.popPose();
    }

    private static void translateCatcherModelToFacing(MatrixStack matrixStack, Direction facing, boolean wall) {
        if (wall) {
            translateWallMountedNorthModelToFacing(matrixStack, facing);
            return;
        }

        switch (facing) {
            case UP:
                matrixStack.translate(0.5D, 0.5D, 1.5D);
                break;
            case DOWN:
                matrixStack.translate(0.5D, 0.5D, -0.5D);
                break;
            case NORTH:
            case SOUTH:
            case EAST:
            case WEST:
            default:
                matrixStack.translate(0.5D, 1.5D, 0.5D);
                break;
        }
    }

    private static void translateWallMountedNorthModelToFacing(MatrixStack matrixStack, Direction facing) {
        switch (facing) {
            case UP:
                matrixStack.translate(0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 1.5D);
                break;
            case DOWN:
                matrixStack.translate(0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, -0.5D);
                break;
            case SOUTH:
            case EAST:
            case WEST:
            case NORTH:
            default:
                matrixStack.translate(0.5D, 1.5D, 0.5D);
                break;
        }
    }

    private static void translateLoweredWallModelToFacing(MatrixStack matrixStack, Direction facing, Direction placementRotation) {
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;

        if (facing.getAxis().isHorizontal()) {
            switch (rotation) {
                case EAST:
                    switch (facing) {
                        case SOUTH: matrixStack.translate(1.5D, 0.5D, 0.5D); break;
                        case EAST: matrixStack.translate(0.5D, 0.5D, -0.5D); break;
                        case WEST: matrixStack.translate(0.5D, 0.5D, 1.5D); break;
                        case NORTH:
                        default: matrixStack.translate(-0.5D, 0.5D, 0.5D); break;
                    }
                    return;
                case SOUTH:
                    matrixStack.translate(0.5D, -0.5D, 0.5D);
                    return;
                case WEST:
                    switch (facing) {
                        case SOUTH: matrixStack.translate(-0.5D, 0.5D, 0.5D); break;
                        case EAST: matrixStack.translate(0.5D, 0.5D, 1.5D); break;
                        case WEST: matrixStack.translate(0.5D, 0.5D, -0.5D); break;
                        case NORTH:
                        default: matrixStack.translate(1.5D, 0.5D, 0.5D); break;
                    }
                    return;
                case NORTH:
                default:
                    break;
            }
        }

        if (facing == Direction.UP) {
            switch (rotation) {
                case EAST: matrixStack.translate(-0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 0.5D); break;
                case SOUTH: matrixStack.translate(0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, -0.5D); break;
                case WEST: matrixStack.translate(1.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 0.5D); break;
                case NORTH:
                default: matrixStack.translate(0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 1.5D); break;
            }
            return;
        }

        if (facing == Direction.DOWN) {
            switch (rotation) {
                case EAST: matrixStack.translate(-0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 0.5D); break;
                case SOUTH: matrixStack.translate(0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 1.5D); break;
                case WEST: matrixStack.translate(1.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 0.5D); break;
                case NORTH:
                default: matrixStack.translate(0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, -0.5D); break;
            }
            return;
        }

        translateWallMountedNorthModelToFacing(matrixStack, facing);
    }

    private static void rotateNorthModelToFacing(MatrixStack matrixStack, Direction facing) {
        switch (facing) {
            case SOUTH:
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
                break;
            case EAST:
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(-90.0F));
                break;
            case WEST:
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(90.0F));
                break;
            case UP:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
                break;
            case DOWN:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
                break;
            case NORTH:
            default:
                break;
        }
    }

    private static void applyLoweredFullRoll(MatrixStack matrixStack, Direction placementRotation) {
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;
        if (rotation == Direction.NORTH) {
            return;
        }

        /* Full lowered catcher pivot fix: the Java model's block center is not the matrix origin. */
        matrixStack.translate(0.0D, -1.0D, 0.0D);
        applyLoweredRoll(matrixStack, rotation);
        matrixStack.translate(0.0D, 1.0D, 0.0D);
    }

    private static void applyLoweredRoll(MatrixStack matrixStack, Direction placementRotation) {
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;
        switch (rotation) {
            case EAST:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(90.0F));
                break;
            case SOUTH:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(180.0F));
                break;
            case WEST:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(270.0F));
                break;
            case NORTH:
            default:
                break;
        }
    }
}
