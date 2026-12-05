package net.glacier.client;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

/** Render-only shortest-path interpolation helpers for PortalMod cubes. */
public final class CubeRotationInterpolation {
    private CubeRotationInterpolation() {
    }

    public static float lerpDegrees(float partialTicks, float previousDegrees, float currentDegrees) {
        if (!Float.isFinite(previousDegrees) || !Float.isFinite(currentDegrees)) {
            return Float.isFinite(currentDegrees) ? currentDegrees : 0.0F;
        }
        return previousDegrees + MathHelper.wrapDegrees(currentDegrees - previousDegrees) * partialTicks;
    }

    public static float nearestPrevious(float previousDegrees, float currentDegrees) {
        if (!Float.isFinite(previousDegrees) || !Float.isFinite(currentDegrees)) {
            return Float.isFinite(currentDegrees) ? currentDegrees : 0.0F;
        }
        return currentDegrees - MathHelper.wrapDegrees(currentDegrees - previousDegrees);
    }

    /** Normalize every rotation history field used by vanilla/PortalMod renderers. */
    public static void normalizePreviousRotations(Entity entity) {
        if (entity == null) {
            return;
        }

        entity.xRotO = nearestPrevious(entity.xRotO, entity.xRot);
        entity.yRotO = nearestPrevious(entity.yRotO, entity.yRot);

        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            living.yBodyRotO = nearestPrevious(living.yBodyRotO, living.yBodyRot);
            living.yHeadRotO = nearestPrevious(living.yHeadRotO, living.yHeadRot);
        }
    }
}
