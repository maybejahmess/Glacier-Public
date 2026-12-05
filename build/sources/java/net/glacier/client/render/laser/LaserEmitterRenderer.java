package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.init.BlockInit;
import net.glacier.util.DyedLaserUtil;
import net.glacier.common.sorted.laser.LaserEmitterTileEntity;
import net.glacier.common.sorted.laser.LaserEmitterBlock;
import net.glacier.common.sorted.laser.WallLaserEmitterBlock;
import net.glacier.common.sorted.laser.LaserSegment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

public class LaserEmitterRenderer extends TileEntityRenderer<LaserEmitterTileEntity> {
    private static final double MIN_SEGMENT_LENGTH_SQ = 0.000001D;
    private static final double LASER_END_FADE_LENGTH = 2.0D;
    /** Client visual render reach must be larger than one 64-block laser leg. */
    private static final int LASER_VISUAL_VIEW_DISTANCE = 512;
    private static final ResourceLocation FULL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_boxuv_full.png");
    private static final ResourceLocation FULL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/laser_boxuv_full_lowered.png");
    private static final ResourceLocation HYPERFLUID_FULL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_boxuv_full.png");
    private static final ResourceLocation HYPERFLUID_FULL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_laser_boxuv_full_lowered.png");
    private static final ResourceLocation DYED_FULL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_boxuv_full.png");
    private static final ResourceLocation DYED_FULL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_laser_boxuv_full_lowered.png");
    private static final ResourceLocation WALL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/wall_laser_emitter_boxuv.png");
    private static final ResourceLocation WALL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/lowered_wall_laser_emitter_boxuv.png");
    private static final ResourceLocation HYPERFLUID_WALL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_wall_laser_emitter_boxuv.png");
    private static final ResourceLocation HYPERFLUID_WALL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/hyperfluid_lowered_wall_laser_emitter_boxuv.png");
    private static final ResourceLocation DYED_WALL_EMITTER_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_wall_laser_emitter_boxuv.png");
    private static final ResourceLocation DYED_WALL_EMITTER_LOWERED_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/dyed_lowered_wall_laser_emitter_boxuv.png");
    private static final double PROTRUDING_FLOOR_CEILING_SINK = 8.0D / 16.0D;

    private final WallLaserEmitterModel wallInactiveModel = new WallLaserEmitterModel(true); // Use centered normal geometry when powered off.
    private final WallLaserEmitterModel wallActiveModel = new WallLaserEmitterModel(true);
    private final WallLaserEmitterLoweredModel wallLoweredModel = new WallLaserEmitterLoweredModel();
    private final LaserEmitterFullCenteredModel fullEmitterModel = new LaserEmitterFullCenteredModel();
    private final LoweredLaserEmitterFullModel loweredFullEmitterModel = new LoweredLaserEmitterFullModel();

    public LaserEmitterRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(LaserEmitterTileEntity tile) {
        return true;
    }

    public int getViewDistance() {
        return LASER_VISUAL_VIEW_DISTANCE;
    }

    /** The beam can extend far outside the emitter's one-block tile entity bounds. */
    public boolean shouldRender(LaserEmitterTileEntity tile, ClippingHelper camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public void render(LaserEmitterTileEntity tile, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int light, int overlay) {
        BlockState state = tile.getBlockState();
        boolean hasBeam = !tile.getBeamSegments().isEmpty();

        /* Check lowered full-block emitters before centered full-block emitters. */
        if (isFullLoweredLaserEmitterBlock(state.getBlock())) {
            renderLoweredFullEmitterModel(matrixStack, buffer, light, overlay, state);
        } else if (isFullCenteredLaserEmitterBlock(state.getBlock())) {
            renderFullCenteredEmitterModel(matrixStack, buffer, light, overlay, state);
        }

        if (state.getBlock() instanceof WallLaserEmitterBlock) {
            if (isWallLaserEmitterLoweredBlock(state.getBlock())) {
                renderLoweredWallEmitterModel(tile, partialTicks, matrixStack, buffer, light, overlay, state, hasBeam);
            } else {
                renderWallEmitterModel(tile, partialTicks, matrixStack, buffer, light, overlay, state, hasBeam);
            }
        }

        if (!hasBeam) return;

        /* Keep the stable/old rendering path: vanilla lightning RenderType. */
        RenderType laserRenderType = RenderType.lightning();
        IRenderTypeBuffer renderBuffer = buffer;
        IVertexBuilder builder = renderBuffer.getBuffer(laserRenderType);
        Matrix4f matrix = matrixStack.last().pose();
        Vector3d origin = Vector3d.atLowerCornerOf(tile.getBlockPos());
        boolean fabulous = isFabulousGraphicsMode();
        boolean hyperfluid = tile.isHyperfluidEmitter();

        java.util.List<LaserSegment> segments = tile.getBeamSegments();
        for (int segmentIndex = 0; segmentIndex < segments.size(); segmentIndex++) {
            LaserSegment segment = segments.get(segmentIndex);
            boolean fadeEnd = segment.shouldFadeAtEnd();
            Vector3d start = segment.getStart().subtract(origin);
            Vector3d end = segment.getEnd().subtract(origin);

            // Centered on the true beam path, with tiny layer nudges to kill self z-fighting.
            if (hyperfluid) {
                // Thermal Hyperfluid / "piss laser": radioactive uranium-green shell, white-hot center.
                drawCenteredBeamLayer(builder, matrix, start, end, 0.08F, 1.00F, 0.00F, 0.062F, 0.0000D, fabulous ? 0.28F : 0.68F, fadeEnd);
                drawCenteredBeamLayer(builder, matrix, start, end, 0.24F, 1.00F, 0.02F, 0.040F, 0.0008D, fabulous ? 0.40F : 0.80F, fadeEnd);
                drawCenteredBeamLayer(builder, matrix, start, end, 0.52F, 1.00F, 0.18F, 0.024F, 0.0016D, fabulous ? 0.54F : 0.90F, fadeEnd);
                drawCenteredBeamLayer(builder, matrix, start, end, 0.92F, 1.00F, 0.92F, 0.012F, 0.0024D, fabulous ? 0.68F : 0.96F, fadeEnd);
            } else {
                int renderColor = segment.getColorRgb();
                if (tile.isSendificatorVisualActive()) {
                    /* Portal 2-style Sendificator transfer: lime/green charge, then a short yellow tail before normal beam color returns. */
                    renderColor = tile.getSendificatorVisualTicks() > 5 ? 0x9CFF35 : 0xFFD84A;
                }
                drawColoredBeamLayerStack(builder, matrix, start, end, renderColor, fabulous, fadeEnd);
            }
        }

        /* Fizzler/hitbox rendering fix: F3+B debug hitboxes force Minecraft to flush line/render batches. */
        if (buffer instanceof IRenderTypeBuffer.Impl) {
            ((IRenderTypeBuffer.Impl) buffer).endBatch(laserRenderType);
        }
    }

    private static boolean isFullCenteredLaserEmitterBlock(net.minecraft.block.Block block) {
        return block == BlockInit.LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER.get()
                || (DyedLaserUtil.isFullDyedLaserEmitterBlock(block)
                && !DyedLaserUtil.isFullLoweredDyedLaserEmitterBlock(block));
    }

    private static boolean isFullLoweredLaserEmitterBlock(net.minecraft.block.Block block) {
        return block == BlockInit.LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isFullLoweredDyedLaserEmitterBlock(block);
    }

    private static boolean isWallLaserEmitterLoweredBlock(net.minecraft.block.Block block) {
        return block == BlockInit.WALL_LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get()
                || DyedLaserUtil.isWallLoweredDyedLaserEmitterBlock(block);
    }

    private static boolean isThermalHyperfluidLaserEmitterBlock(net.minecraft.block.Block block) {
        return block == BlockInit.HYPERFLUID_LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER.get()
                || block == BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get();
    }


    private static ResourceLocation getWallEmitterTexture(net.minecraft.block.Block block, boolean lowered) {
        if (isThermalHyperfluidLaserEmitterBlock(block)) {
            return lowered ? HYPERFLUID_WALL_EMITTER_LOWERED_TEXTURE : HYPERFLUID_WALL_EMITTER_TEXTURE;
        }
        if (DyedLaserUtil.isDyedLaserBlock(block)) {
            return lowered ? DYED_WALL_EMITTER_LOWERED_TEXTURE : DYED_WALL_EMITTER_TEXTURE;
        }
        return lowered ? WALL_EMITTER_LOWERED_TEXTURE : WALL_EMITTER_TEXTURE;
    }

    private static ResourceLocation getFullEmitterTexture(net.minecraft.block.Block block, boolean lowered) {
        if (isThermalHyperfluidLaserEmitterBlock(block)) {
            return lowered ? HYPERFLUID_FULL_EMITTER_LOWERED_TEXTURE : HYPERFLUID_FULL_EMITTER_TEXTURE;
        }
        if (DyedLaserUtil.isDyedLaserBlock(block)) {
            return lowered ? DYED_FULL_EMITTER_LOWERED_TEXTURE : DYED_FULL_EMITTER_TEXTURE;
        }
        return lowered ? FULL_EMITTER_LOWERED_TEXTURE : FULL_EMITTER_TEXTURE;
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

    private void renderFullCenteredEmitterModel(MatrixStack matrixStack,
                                                IRenderTypeBuffer buffer,
                                                int light,
                                                int overlay,
                                                BlockState state) {
        if (!state.hasProperty(LaserEmitterBlock.FACING)) {
            return;
        }

        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        matrixStack.pushPose();
        translateFullEmitterModelToFacing(matrixStack, facing);
        rotateNorthModelToFacing(matrixStack, facing);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.fullEmitterModel.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(getFullEmitterTexture(state.getBlock(), false))),
                light,
                overlay,
                modelRed(state.getBlock()),
                modelGreen(state.getBlock()),
                modelBlue(state.getBlock()),
                1.0F);
        matrixStack.popPose();
    }

    private void renderLoweredFullEmitterModel(MatrixStack matrixStack,
                                               IRenderTypeBuffer buffer,
                                               int light,
                                               int overlay,
                                               BlockState state) {
        if (!state.hasProperty(LaserEmitterBlock.FACING)) {
            return;
        }

        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        Direction placementRotation = state.hasProperty(LaserEmitterBlock.ROTATION)
                ? state.getValue(LaserEmitterBlock.ROTATION)
                : Direction.NORTH;

        matrixStack.pushPose();
        translateFullEmitterModelToFacing(matrixStack, facing);
        rotateNorthModelToFacing(matrixStack, facing);
        applyLoweredFullEmitterRoll(matrixStack, placementRotation);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.loweredFullEmitterModel.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(getFullEmitterTexture(state.getBlock(), true))),
                light,
                overlay,
                modelRed(state.getBlock()),
                modelGreen(state.getBlock()),
                modelBlue(state.getBlock()),
                1.0F);
        matrixStack.popPose();
    }

    private static void translateFullEmitterModelToFacing(MatrixStack matrixStack, Direction facing) {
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

    private static void applyLoweredFullEmitterRoll(MatrixStack matrixStack, Direction placementRotation) {
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;
        if (rotation == Direction.NORTH) {
            return;
        }

        /* Match the known-good lowered full-block catcher pivot. */
        matrixStack.translate(0.0D, -1.0D, 0.0D);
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
        matrixStack.translate(0.0D, 1.0D, 0.0D);
    }

    private void renderRotatedFullLoweredEmitterSideModel(MatrixStack matrixStack,
                                                          IRenderTypeBuffer buffer,
                                                          int light,
                                                          int overlay,
                                                          BlockState state) {
        if (!state.hasProperty(LaserEmitterBlock.ROTATION)
                || !state.hasProperty(LaserEmitterBlock.FACING)) {
            return;
        }

        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        if (!facing.getAxis().isHorizontal()) {
            return;
        }

        Direction rotation = state.getValue(LaserEmitterBlock.ROTATION);
        if (rotation != Direction.EAST && rotation != Direction.WEST) {
            return;
        }

        /* Only horizontal/wall-mounted full lowered emitters need this runtime model path. */
        float angle = rotation == Direction.EAST ? -90.0F : 90.0F;
        if (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
            angle = -angle;
        }

        BlockState renderState = state.setValue(LaserEmitterBlock.ROTATION, Direction.NORTH);

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.5D, 0.5D);
        switch (facing.getAxis()) {
            case X:
                matrixStack.mulPose(Vector3f.XP.rotationDegrees(angle));
                break;
            case Y:
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(angle));
                break;
            case Z:
            default:
                matrixStack.mulPose(Vector3f.ZP.rotationDegrees(angle));
                break;
        }
        matrixStack.translate(-0.5D, -0.5D, -0.5D);

        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(renderState, matrixStack, buffer, light, overlay);
        matrixStack.popPose();
    }

    private void renderWallEmitterModel(LaserEmitterTileEntity tile, float partialTicks, MatrixStack matrixStack,
                                        IRenderTypeBuffer buffer, int light, int overlay,
                                        BlockState state, boolean active) {
        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        boolean lowered = isWallLaserEmitterLoweredBlock(state.getBlock());
        Direction placementRotation = state.hasProperty(LaserEmitterBlock.ROTATION)
                ? state.getValue(LaserEmitterBlock.ROTATION)
                : Direction.NORTH;
        WallLaserEmitterModel model = active ? this.wallActiveModel : this.wallInactiveModel;
        model.setLoweredVisual(lowered, facing, placementRotation);
        model.setupEmitterAnimation(active, tile.getLevel() == null ? 0.0F : (float)tile.getLevel().getGameTime() + partialTicks);

        matrixStack.pushPose();
        translateWallMountedNorthModelToFacing(matrixStack, facing);
        rotateNorthModelToFacing(matrixStack, facing);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        model.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(getWallEmitterTexture(state.getBlock(), false))),
                light,
                overlay,
                modelRed(state.getBlock()),
                modelGreen(state.getBlock()),
                modelBlue(state.getBlock()),
                1.0F);

        matrixStack.popPose();
    }

    private void renderLoweredWallEmitterModel(LaserEmitterTileEntity tile, float partialTicks, MatrixStack matrixStack,
                                               IRenderTypeBuffer buffer, int light, int overlay,
                                               BlockState state, boolean active) {
        Direction facing = state.getValue(LaserEmitterBlock.FACING);
        Direction placementRotation = state.hasProperty(LaserEmitterBlock.ROTATION)
                ? state.getValue(LaserEmitterBlock.ROTATION)
                : Direction.NORTH;

        this.wallLoweredModel.setupEmitterAnimation(active, tile.getLevel() == null ? 0.0F : (float)tile.getLevel().getGameTime() + partialTicks);

        matrixStack.pushPose();
        /* Do NOT use the X/Y blockstate-style rotation for the Java lowered wall model. */
        translateLoweredWallEmitterModelToFacing(matrixStack, facing, placementRotation);
        rotateNorthModelToFacing(matrixStack, facing);
        applyLoweredWallEmitterRoll(matrixStack, facing, placementRotation);
        matrixStack.scale(-1.0F, -1.0F, 1.0F);

        this.wallLoweredModel.renderToBuffer(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(getWallEmitterTexture(state.getBlock(), true))),
                light,
                overlay,
                modelRed(state.getBlock()),
                modelGreen(state.getBlock()),
                modelBlue(state.getBlock()),
                1.0F);

        matrixStack.popPose();
    }

    private static void translateLoweredWallEmitterModelToFacing(MatrixStack matrixStack, Direction facing, Direction placementRotation) {
        /* The lowered wall emitter Java model rolls around an off-center model origin on floor/ceiling placements. */
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;

        if (facing.getAxis().isHorizontal()) {
            /* Side-mounted lowered wall emitter wrench cycle. */
            switch (rotation) {
                case EAST:
                    switch (facing) {
                        case SOUTH:
                            matrixStack.translate(1.5D, 0.5D, 0.5D);
                            break;
                        case EAST:
                            matrixStack.translate(0.5D, 0.5D, -0.5D);
                            break;
                        case WEST:
                            matrixStack.translate(0.5D, 0.5D, 1.5D);
                            break;
                        case NORTH:
                        default:
                            matrixStack.translate(-0.5D, 0.5D, 0.5D);
                            break;
                    }
                    return;
                case SOUTH:
                    /* Side-mounted lowered wall emitter, wrench-flipped state. */
                    matrixStack.translate(0.5D, -0.5D, 0.5D);
                    return;
                case WEST:
                    switch (facing) {
                        case SOUTH:
                            matrixStack.translate(-0.5D, 0.5D, 0.5D);
                            break;
                        case EAST:
                            matrixStack.translate(0.5D, 0.5D, 1.5D);
                            break;
                        case WEST:
                            matrixStack.translate(0.5D, 0.5D, -0.5D);
                            break;
                        case NORTH:
                        default:
                            matrixStack.translate(1.5D, 0.5D, 0.5D);
                            break;
                    }
                    return;
                case NORTH:
                default:
                    break;
            }
        }

        if (facing == Direction.UP) {
            switch (rotation) {
                case EAST:
                    matrixStack.translate(-0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 0.5D);
                    break;
                case SOUTH:
                    matrixStack.translate(0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, -0.5D);
                    break;
                case WEST:
                    matrixStack.translate(1.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 0.5D);
                    break;
                case NORTH:
                default:
                    matrixStack.translate(0.5D, 1.0D - PROTRUDING_FLOOR_CEILING_SINK, 1.5D);
                    break;
            }
            return;
        }

        if (facing == Direction.DOWN) {
            switch (rotation) {
                case EAST:
                    matrixStack.translate(-0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 0.5D);
                    break;
                case SOUTH:
                    matrixStack.translate(0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 1.5D);
                    break;
                case WEST:
                    matrixStack.translate(1.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, 0.5D);
                    break;
                case NORTH:
                default:
                    matrixStack.translate(0.5D, 0.0D + PROTRUDING_FLOOR_CEILING_SINK, -0.5D);
                    break;
            }
            return;
        }

        translateWallMountedNorthModelToFacing(matrixStack, facing);
    }

    private static void applyLoweredWallEmitterRoll(MatrixStack matrixStack, Direction facing, Direction placementRotation) {
        /* Restored the earlier Java-model behavior. */
        Direction rotation = placementRotation == null ? Direction.NORTH : placementRotation;
        if (facing.getAxis().isHorizontal()) {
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
            return;
        }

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

    private static void translateWallMountedNorthModelToFacing(MatrixStack matrixStack, Direction facing) {
        /* Sink protruding emitter/catcher models 8px into the mounted block on every face direction. */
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

    private static boolean isFabulousGraphicsMode() {
        /* Do not trust one field name here. */
        try {
            for (Method method : Minecraft.class.getDeclaredMethods()) {
                int modifiers = method.getModifiers();
                if (method.getReturnType() == boolean.class
                        && java.lang.reflect.Modifier.isStatic(modifiers)
                        && (method.getName().equals("useShaderTransparency")
                        || method.getName().equals("func_228018_at_"))) {
                    method.setAccessible(true);
                    return Boolean.TRUE.equals(method.invoke(null));
                }
            }
        } catch (Throwable ignored) {
        }

        try {
            Object options = Minecraft.getInstance().options;
            for (Field field : options.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                Object value = field.get(options);
                if (value != null && value.toString().toLowerCase(Locale.ROOT).contains("fabulous")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }

        return false;
    }

    private static void drawColoredBeamLayerStack(IVertexBuilder builder, Matrix4f matrix, Vector3d start, Vector3d end, int colorRgb, boolean fabulous, boolean fadeEnd) {
        float r = ((colorRgb >> 16) & 255) / 255.0F;
        float g = ((colorRgb >> 8) & 255) / 255.0F;
        float b = (colorRgb & 255) / 255.0F;

        if (DyedLaserUtil.isBlackLaserRgb(colorRgb)) {
            /* The normal color stack adds a bright inner core so most dyed beams still look like glowing lasers. */
            drawCenteredBeamLayer(builder, matrix, start, end, 0.045F, 0.045F, 0.052F, 0.070F, 0.0000D, fabulous ? 0.32F : 0.72F, fadeEnd);
            drawCenteredBeamLayer(builder, matrix, start, end, 0.075F, 0.075F, 0.090F, 0.048F, 0.0008D, fabulous ? 0.44F : 0.84F, fadeEnd);
            drawCenteredBeamLayer(builder, matrix, start, end, 0.125F, 0.125F, 0.145F, 0.028F, 0.0016D, fabulous ? 0.56F : 0.92F, fadeEnd);
            drawCenteredBeamLayer(builder, matrix, start, end, 0.22F, 0.22F, 0.25F, 0.012F, 0.0024D, fabulous ? 0.68F : 0.96F, fadeEnd);
            return;
        }

        drawCenteredBeamLayer(builder, matrix, start, end, r, g, b, 0.062F, 0.0000D, fabulous ? 0.26F : 0.64F, fadeEnd);
        drawCenteredBeamLayer(builder, matrix, start, end, r, g, b, 0.040F, 0.0008D, fabulous ? 0.38F : 0.78F, fadeEnd);
        drawCenteredBeamLayer(builder, matrix, start, end, Math.min(1.0F, r + 0.18F), Math.min(1.0F, g + 0.18F), Math.min(1.0F, b + 0.18F), 0.024F, 0.0016D, fabulous ? 0.52F : 0.88F, fadeEnd);
        drawCenteredBeamLayer(builder, matrix, start, end, Math.min(1.0F, r + 0.72F), Math.min(1.0F, g + 0.72F), Math.min(1.0F, b + 0.72F), 0.012F, 0.0024D, fabulous ? 0.66F : 0.94F, fadeEnd);
    }

    private static void drawCenteredBeamLayer(IVertexBuilder builder, Matrix4f matrix, Vector3d start, Vector3d end,
                                              float r, float g, float b, float halfWidth, double nudge, float alpha) {
        drawCenteredBeamLayer(builder, matrix, start, end, r, g, b, halfWidth, nudge, alpha, false);
    }

    private static void drawCenteredBeamLayer(IVertexBuilder builder, Matrix4f matrix, Vector3d start, Vector3d end,
                                              float r, float g, float b, float halfWidth, double nudge, float alpha, boolean fadeEnd) {
        Vector3d segment = end.subtract(start);
        if (segment.lengthSqr() <= MIN_SEGMENT_LENGTH_SQ) return;
        double length = segment.length();
        Vector3d direction = segment.normalize();

        Vector3d reference = Math.abs(direction.y) < 0.90D
                ? new Vector3d(0.0D, 1.0D, 0.0D)
                : new Vector3d(1.0D, 0.0D, 0.0D);

        Vector3d right = direction.cross(reference);
        if (right.lengthSqr() <= MIN_SEGMENT_LENGTH_SQ) {
            right = direction.cross(new Vector3d(0.0D, 0.0D, 1.0D));
        }
        right = right.normalize();

        Vector3d up = right.cross(direction).normalize();

        // Same centerline, different tiny camera-independent layer offsets.
        Vector3d layerNudge = right.add(up).normalize().scale(nudge);
        Vector3d nudgedStart = start.add(layerNudge);
        Vector3d nudgedEnd = end.add(layerNudge);
        Vector3d rightOffset = right.scale(halfWidth);
        Vector3d upOffset = up.scale(halfWidth);

        if (!fadeEnd || length <= MIN_SEGMENT_LENGTH_SQ) {
            drawCenteredQuad(builder, matrix, nudgedStart, nudgedEnd, rightOffset, r, g, b, alpha);
            drawCenteredQuad(builder, matrix, nudgedStart, nudgedEnd, upOffset, r, g, b, alpha);
            return;
        }

        double fadeLength = Math.min(LASER_END_FADE_LENGTH, length);
        Vector3d fadeStart = nudgedEnd.subtract(direction.scale(fadeLength));
        if (length > fadeLength + 0.001D) {
            drawCenteredQuad(builder, matrix, nudgedStart, fadeStart, rightOffset, r, g, b, alpha);
            drawCenteredQuad(builder, matrix, nudgedStart, fadeStart, upOffset, r, g, b, alpha);
        }
        drawCenteredQuadFade(builder, matrix, fadeStart, nudgedEnd, rightOffset, r, g, b, alpha, 0.0F);
        drawCenteredQuadFade(builder, matrix, fadeStart, nudgedEnd, upOffset, r, g, b, alpha, 0.0F);
    }

    private static void drawCenteredQuad(IVertexBuilder builder, Matrix4f matrix, Vector3d start, Vector3d end,
                                         Vector3d offset, float r, float g, float b, float alpha) {
        Vector3d s1 = start.subtract(offset);
        Vector3d s2 = start.add(offset);
        Vector3d e2 = end.add(offset);
        Vector3d e1 = end.subtract(offset);

        vertex(builder, matrix, s1.x, s1.y, s1.z, r, g, b, alpha);
        vertex(builder, matrix, s2.x, s2.y, s2.z, r, g, b, alpha);
        vertex(builder, matrix, e2.x, e2.y, e2.z, r, g, b, alpha);
        vertex(builder, matrix, e1.x, e1.y, e1.z, r, g, b, alpha);

        vertex(builder, matrix, s2.x, s2.y, s2.z, r, g, b, alpha);
        vertex(builder, matrix, s1.x, s1.y, s1.z, r, g, b, alpha);
        vertex(builder, matrix, e1.x, e1.y, e1.z, r, g, b, alpha);
        vertex(builder, matrix, e2.x, e2.y, e2.z, r, g, b, alpha);
    }

    private static void drawCenteredQuadFade(IVertexBuilder builder, Matrix4f matrix, Vector3d start, Vector3d end,
                                             Vector3d offset, float r, float g, float b, float startAlpha, float endAlpha) {
        Vector3d s1 = start.subtract(offset);
        Vector3d s2 = start.add(offset);
        Vector3d e2 = end.add(offset);
        Vector3d e1 = end.subtract(offset);

        vertex(builder, matrix, s1.x, s1.y, s1.z, r, g, b, startAlpha);
        vertex(builder, matrix, s2.x, s2.y, s2.z, r, g, b, startAlpha);
        vertex(builder, matrix, e2.x, e2.y, e2.z, r, g, b, endAlpha);
        vertex(builder, matrix, e1.x, e1.y, e1.z, r, g, b, endAlpha);

        vertex(builder, matrix, s2.x, s2.y, s2.z, r, g, b, startAlpha);
        vertex(builder, matrix, s1.x, s1.y, s1.z, r, g, b, startAlpha);
        vertex(builder, matrix, e1.x, e1.y, e1.z, r, g, b, endAlpha);
        vertex(builder, matrix, e2.x, e2.y, e2.z, r, g, b, endAlpha);
    }

    private static void vertex(IVertexBuilder builder, Matrix4f matrix, double x, double y, double z,
                               float r, float g, float b, float alpha) {
        builder.vertex(matrix, (float) x, (float) y, (float) z)
                .color(r, g, b, alpha)
                .endVertex();
    }
}
