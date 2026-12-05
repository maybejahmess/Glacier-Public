package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeModel;

public class GravityChangingCubeGlowLayer extends LayerRenderer<Cube, CubeModel<Cube>> {
    private static final ResourceLocation GLOW_DOWN = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_down.png");
    private static final ResourceLocation GLOW_UP = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_up.png");

    private static final ResourceLocation ACTIVE_GLOW_DOWN = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_down.png");
    private static final ResourceLocation ACTIVE_GLOW_UP = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_up.png");

    private static final ResourceLocation[][] WALL_GLOW_TEXTURES = new ResourceLocation[][]{
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_north_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_north_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_north_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_north_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_south_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_south_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_south_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_south_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_east_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_east_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_east_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_east_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_west_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_west_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_west_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_glow_wall_west_yaw_3.png")
            }
    };

    private static final ResourceLocation[][] WALL_ACTIVE_GLOW_TEXTURES = new ResourceLocation[][]{
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_north_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_north_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_north_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_north_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_south_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_south_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_south_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_south_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_east_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_east_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_east_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_east_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_west_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_west_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_west_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_active_glow_wall_west_yaw_3.png")
            }
    };

    private final GravityChangingCubeRenderer renderer;

    public GravityChangingCubeGlowLayer(GravityChangingCubeRenderer renderer) {
        super(renderer);
        this.renderer = renderer;
    }

    @Override
    public void render(MatrixStack matrixStack, IRenderTypeBuffer renderTypeBuffer, int packedLight, Cube cube, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        renderTypeBuffer = renderTypeBuffer;
        if (!(cube instanceof GravityChangingCube)) {
            return;
        }

        Direction worldGravityDirection = this.renderer.getCurrentWorldGravityDirection();
        int yawIndex = this.renderer.getCurrentYawIndex();
        boolean active = cube.isActive();
        ResourceLocation texture = active ? getActiveGlowTexture(worldGravityDirection, yawIndex) : getGlowTexture(worldGravityDirection, yawIndex);
        RenderType renderType = RenderType.entityTranslucent(texture);
        IVertexBuilder builder = renderTypeBuffer.getBuffer(renderType);

        this.getParentModel().renderToBuffer(matrixStack, builder, LightTexture.pack(
                Math.max(LightTexture.block(packedLight), 9),
                Math.max(LightTexture.sky(packedLight), 9)
        ), OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F,
                CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks));
    }

    public static ResourceLocation getGlowTexture(Direction worldGravityDirection, int yawIndex) {
        if (worldGravityDirection == null) {
            return GLOW_DOWN;
        }

        if (worldGravityDirection == Direction.UP) {
            return GLOW_UP;
        }

        if (worldGravityDirection == Direction.DOWN) {
            return GLOW_DOWN;
        }

        return WALL_GLOW_TEXTURES[getWallRow(worldGravityDirection)][positiveMod(yawIndex, 4)];
    }

    public static ResourceLocation getActiveGlowTexture(Direction worldGravityDirection, int yawIndex) {
        if (worldGravityDirection == null) {
            return ACTIVE_GLOW_DOWN;
        }

        if (worldGravityDirection == Direction.UP) {
            return ACTIVE_GLOW_UP;
        }

        if (worldGravityDirection == Direction.DOWN) {
            return ACTIVE_GLOW_DOWN;
        }

        return WALL_ACTIVE_GLOW_TEXTURES[getWallRow(worldGravityDirection)][positiveMod(yawIndex, 4)];
    }

    private static int getWallRow(Direction worldGravityDirection) {
        switch (worldGravityDirection) {
            case NORTH:
                return 0;
            case SOUTH:
                return 1;
            case EAST:
                return 2;
            case WEST:
                return 3;
            default:
                return 0;
        }
    }

    private static int positiveMod(int value, int mod) {
        int result = value % mod;
        return result < 0 ? result + mod : result;
    }
}
