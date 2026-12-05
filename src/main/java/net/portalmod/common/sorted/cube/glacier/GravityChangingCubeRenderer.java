package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.GravityRenderCompat;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.CubeRenderer;

public class GravityChangingCubeRenderer extends CubeRenderer {
    private static final ResourceLocation TEXTURE_DOWN = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_down.png");
    private static final ResourceLocation TEXTURE_UP = new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_up.png");

    private static final ResourceLocation[][] WALL_TEXTURES = new ResourceLocation[][]{
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_north_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_north_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_north_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_north_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_south_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_south_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_south_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_south_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_east_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_east_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_east_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_east_yaw_3.png")
            },
            {
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_west_yaw_0.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_west_yaw_1.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_west_yaw_2.png"),
                    new ResourceLocation("glacier", "textures/entity/cube/gravity_changing_cube_wall_west_yaw_3.png")
            }
    };

    private static final float SCALE = 1.0F;

    private Direction currentWorldGravityDirection = Direction.DOWN;
    private int currentYawIndex = 0;

    public GravityChangingCubeRenderer(EntityRendererManager manager) {
        super(manager);
        this.addLayer(new GravityChangingCubeGlowLayer(this));
    }

    @Override
    public void render(Cube cube, float entityYaw, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight) {
        buffer = buffer;
        Direction worldGravityDirection = Direction.DOWN;

        if (cube instanceof GravityChangingCube) {
            worldGravityDirection = ((GravityChangingCube) cube).getGravityDirection();
        }

        Direction safeWorldDirection = worldGravityDirection == null ? Direction.DOWN : worldGravityDirection;
        Vector3d worldNormal = Vector3d.atLowerCornerOf(safeWorldDirection.getNormal());
        Vector3d renderLocalNormal = GravityRenderCompat.worldToLocal(cube, partialTicks, worldNormal);
        this.currentWorldGravityDirection = renderLocalNormal.lengthSqr() <= 0.000001D
                ? safeWorldDirection
                : Direction.getNearest(renderLocalNormal.x, renderLocalNormal.y, renderLocalNormal.z);
        this.currentYawIndex = getYawIndex(entityYaw);

        /* No model rotation. */
        matrixStack.pushPose();
        matrixStack.scale(SCALE, SCALE, SCALE);
        super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
        matrixStack.popPose();

        this.currentWorldGravityDirection = Direction.DOWN;
        this.currentYawIndex = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Cube cube) {
        return getBaseTexture(this.currentWorldGravityDirection, this.currentYawIndex);
    }

    public Direction getCurrentWorldGravityDirection() {
        return this.currentWorldGravityDirection == null ? Direction.DOWN : this.currentWorldGravityDirection;
    }

    public int getCurrentYawIndex() {
        return this.currentYawIndex;
    }

    public static ResourceLocation getBaseTexture(Direction worldGravityDirection, int yawIndex) {
        if (worldGravityDirection == null) {
            return TEXTURE_DOWN;
        }

        if (worldGravityDirection == Direction.UP) {
            return TEXTURE_UP;
        }

        if (worldGravityDirection == Direction.DOWN) {
            return TEXTURE_DOWN;
        }

        int row = getWallRow(worldGravityDirection);
        int column = positiveMod(yawIndex, 4);
        return WALL_TEXTURES[row][column];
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

    private static int getYawIndex(float entityYaw) {
        return positiveMod(Math.round(entityYaw / 90.0F), 4);
    }

    private static int positiveMod(int value, int mod) {
        int result = value % mod;
        return result < 0 ? result + mod : result;
    }
}
