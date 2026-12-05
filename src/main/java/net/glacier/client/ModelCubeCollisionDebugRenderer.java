package net.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.collision.ModelCubeCollisionProfile;
import net.glacier.collision.ModelCubeCollisionProfiles;
import net.glacier.collision.OrientedCollisionBox;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;

/** Draws Glacier's authoritative model-collision body in Minecraft's own F3+B entity-local render pass. */
public final class ModelCubeCollisionDebugRenderer {
    private static final int PURPLE_RED = 190;
    private static final int PURPLE_GREEN = 70;
    private static final int PURPLE_BLUE = 255;
    private static final int PURPLE_ALPHA = 255;

    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0},
            {4, 5}, {5, 6}, {6, 7}, {7, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private ModelCubeCollisionDebugRenderer() {
    }

    public static boolean render(Cube cube,
                                 MatrixStack matrices,
                                 IVertexBuilder vertices,
                                 float partialTicks) {
        if (cube == null || matrices == null || vertices == null
                || !cube.isAlive() || cube.removed
                || cube.isFizzling() || cube.getDamage() > 40.0F) {
            return false;
        }

        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile == null) {
            return false;
        }

        float oldYaw = cube instanceof LivingEntity
                ? ((LivingEntity)cube).yBodyRotO : cube.yRotO;
        float newYaw = cube instanceof LivingEntity
                ? ((LivingEntity)cube).yBodyRot : cube.yRot;
        float interpolatedYaw = CubeRotationInterpolation.lerpDegrees(
                partialTicks, oldYaw, newYaw);

        // EntityRendererManager has already translated this MatrixStack to the cube's
        // interpolated render position. Build the collision body at the current entity
        // origin, then convert every world-space corner back into entity-local space.
        // This deliberately avoids any separate camera/world-last interpolation path.
        Vector3d entityOrigin = cube.position();
        List<OrientedCollisionBox> pieces = profile.build(
                cube, entityOrigin, Math.toRadians(interpolatedYaw));
        Matrix4f matrix = matrices.last().pose();

        for (OrientedCollisionBox piece : pieces) {
            Vector3d[] corners = piece.getCorners();
            for (int[] edge : EDGES) {
                vertex(vertices, matrix, corners[edge[0]].subtract(entityOrigin));
                vertex(vertices, matrix, corners[edge[1]].subtract(entityOrigin));
            }
        }
        return !pieces.isEmpty();
    }

    private static void vertex(IVertexBuilder vertices, Matrix4f matrix, Vector3d point) {
        vertices.vertex(matrix, (float)point.x, (float)point.y, (float)point.z)
                .color(PURPLE_RED, PURPLE_GREEN, PURPLE_BLUE, PURPLE_ALPHA)
                .endVertex();
    }
}
