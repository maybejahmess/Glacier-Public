package net.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.compat.GravityModCompat;
import net.glacier.compat.PehkuiCompat;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.fml.ModList;
import net.portalmod.common.sorted.cube.glacier.AbstractResizeCube;

import java.lang.reflect.Method;

/** Client-only optional bridge to Gravity Mod's animated model rotation. */
public final class GravityRenderCompat {
    private static final String MOD_ID = "gravitymod";
    private static final String GRAVITY_RENDER_HELPER_CLASS =
            "uk.co.mysterymayhem.gravitymod.util.GravityRenderHelper";
    private static final String CUBE_PHYSICS_CLASS =
            "uk.co.mysterymayhem.gravitymod.util.CubePhysics";

    private static Boolean available;
    private static Method getRotationMethod;
    private static Boolean cubePhysicsRenderAvailable;
    private static Method cubeRenderOrientationMethod;

    private GravityRenderCompat() {
    }

    /** Applies the exact interpolated quaternion used by Gravity Mod's LivingRenderer mixin. */
    public static void apply(Entity entity, float partialTicks, MatrixStack matrixStack) {
        if (entity == null || matrixStack == null || !ModList.get().isLoaded(MOD_ID)) {
            return;
        }

        if (isAnimatedBridgeAvailable()) {
            try {
                Object rotation = getRotationMethod.invoke(null, entity, partialTicks);
                if (rotation instanceof Quaternion) {
                    matrixStack.mulPose((Quaternion) rotation);
                    return;
                }
            } catch (Throwable ignored) {
                // Keep custom models usable with alternate Gravity Mod builds.
                available = false;
                getRotationMethod = null;
            }
        }

        applyCardinalFallback(entity, matrixStack);
    }


    /**
     * Applies Gravity Mod's own interpolated rigid-body cube orientation when its newer
     * CubePhysics system is actively controlling the entity. This is observation-only: Glacier
     * does not step, mutate, or invoke Gravity Mod's collision/physics solver here.
     *
     * @return true when a rigid-body quaternion was applied; callers should then skip their
     *         legacy gravity-frame + entity-yaw transform to avoid double rotation.
     */
    public static boolean applyCubePhysicsOrientation(Entity entity, float partialTicks, MatrixStack matrixStack) {
        if (entity == null || matrixStack == null || !ModList.get().isLoaded(MOD_ID)) {
            return false;
        }
        if (!isCubePhysicsRenderBridgeAvailable()) {
            return false;
        }
        try {
            Object rotation = cubeRenderOrientationMethod.invoke(null, entity, partialTicks);
            if (rotation instanceof Quaternion) {
                // EntityRenderer matrices are rooted at Entity#position(), which is the cube's
                // gravity-relative base/feet anchor. Gravity Mod's rigid body, and Glacier's MBC
                // profile laid onto that body, rotate around the MODEL CENTER instead. Rotating
                // custom EntityRenderer models directly at the entity origin made them orbit the
                // bottom of the hitbox (especially obvious on Water/Orbit/Hopping/Bunny/Copy).
                // Use the exact centre snapshot Glacier's MBC already consumes from Gravity Mod
                // so the visible custom model and the physical hitbox share one pivot.
                GravityModCompat.CubeRigidTransform rigid =
                        GravityModCompat.getCubeRigidTransform(entity);
                // Gravity Mod's rigid-body center is authoritative for every cube,
                // including Pehkui Resize Cubes. Using the resized vanilla AABB center here
                // is subtly wrong because the rigid model uses PortalMod's 13px cube body,
                // not the full entity box; that mismatch makes the model orbit around an
                // offset point as it rotates.
                Vector3d pivot = rigid == null
                        ? Vector3d.ZERO
                        : rigid.center.subtract(entity.position());

                // Pehkui applies the Resize Cube's entity scale outside LivingRenderer's
                // local model transform. MatrixStack translations made here are therefore
                // multiplied by that parent scale. Standard cubes (scale 1) were correct,
                // while Resize Cubes visibly orbited around a point scale-times too far from
                // their body center. Convert the world-space rigid pivot back into the
                // pre-Pehkui local render space before translating.
                if (entity instanceof AbstractResizeCube && PehkuiCompat.isLoaded()) {
                    float renderScale = PehkuiCompat.getScale(entity, 1.0F);
                    if (Float.isFinite(renderScale) && Math.abs(renderScale) > 1.0E-4F) {
                        pivot = pivot.scale(1.0D / renderScale);
                    }
                }

                if (pivot.lengthSqr() > 1.0E-12D) {
                    matrixStack.translate(pivot.x, pivot.y, pivot.z);
                    matrixStack.mulPose((Quaternion)rotation);
                    matrixStack.translate(-pivot.x, -pivot.y, -pivot.z);
                } else {
                    matrixStack.mulPose((Quaternion)rotation);
                }
                return true;
            }
        } catch (Throwable ignored) {
            cubePhysicsRenderAvailable = false;
            cubeRenderOrientationMethod = null;
        }
        return false;
    }

    /** Converts a model/local-space vector into the exact world-space gravity frame used for rendering. */
    public static Vector3d localToWorld(Entity entity, float partialTicks, Vector3d localVector) {
        if (localVector == null) {
            return Vector3d.ZERO;
        }
        if (entity == null || !ModList.get().isLoaded(MOD_ID)) {
            return localVector;
        }

        if (isAnimatedBridgeAvailable()) {
            try {
                Object rotation = getRotationMethod.invoke(null, entity, partialTicks);
                if (rotation instanceof Quaternion) {
                    Vector3f transformed = new Vector3f(
                            (float) localVector.x,
                            (float) localVector.y,
                            (float) localVector.z);
                    transformed.transform((Quaternion) rotation);
                    return new Vector3d(transformed.x(), transformed.y(), transformed.z());
                }
            } catch (Throwable ignored) {
                available = false;
                getRotationMethod = null;
            }
        }

        return GravityModCompat.localToWorld(entity, localVector);
    }


    /** Converts a world-space vector into the exact model/local gravity frame used for rendering. */
    public static Vector3d worldToLocal(Entity entity, float partialTicks, Vector3d worldVector) {
        if (worldVector == null) {
            return Vector3d.ZERO;
        }
        if (entity == null || !ModList.get().isLoaded(MOD_ID)) {
            return worldVector;
        }

        if (isAnimatedBridgeAvailable()) {
            try {
                Object rotation = getRotationMethod.invoke(null, entity, partialTicks);
                if (rotation instanceof Quaternion) {
                    Quaternion inverse = ((Quaternion) rotation).copy();
                    inverse.conj();
                    Vector3f transformed = new Vector3f(
                            (float) worldVector.x,
                            (float) worldVector.y,
                            (float) worldVector.z);
                    transformed.transform(inverse);
                    return new Vector3d(transformed.x(), transformed.y(), transformed.z());
                }
            } catch (Throwable ignored) {
                available = false;
                getRotationMethod = null;
            }
        }

        return GravityModCompat.worldToLocal(entity, worldVector);
    }


    private static boolean isCubePhysicsRenderBridgeAvailable() {
        if (cubePhysicsRenderAvailable != null) {
            return cubePhysicsRenderAvailable;
        }
        synchronized (GravityRenderCompat.class) {
            if (cubePhysicsRenderAvailable != null) {
                return cubePhysicsRenderAvailable;
            }
            try {
                ClassLoader loader = GravityRenderCompat.class.getClassLoader();
                Class<?> cubePhysics = Class.forName(CUBE_PHYSICS_CLASS, false, loader);
                cubeRenderOrientationMethod = cubePhysics.getMethod(
                        "renderOrientation", Entity.class, float.class);
                cubePhysicsRenderAvailable = true;
            } catch (Throwable ignored) {
                cubePhysicsRenderAvailable = false;
                cubeRenderOrientationMethod = null;
            }
            return Boolean.TRUE.equals(cubePhysicsRenderAvailable);
        }
    }

    private static boolean isAnimatedBridgeAvailable() {
        if (available != null) {
            return available;
        }

        synchronized (GravityRenderCompat.class) {
            if (available != null) {
                return available;
            }

            try {
                ClassLoader loader = GravityRenderCompat.class.getClassLoader();
                Class<?> helper = Class.forName(GRAVITY_RENDER_HELPER_CLASS, false, loader);
                getRotationMethod = helper.getMethod("getRotation", Entity.class, float.class);
                available = true;
            } catch (Throwable ignored) {
                available = false;
                getRotationMethod = null;
            }
            return Boolean.TRUE.equals(available);
        }
    }

    private static void applyCardinalFallback(Entity entity, MatrixStack matrixStack) {
        Vector3d gravityDown = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, -1.0D, 0.0D));
        if (gravityDown.lengthSqr() < 0.5D) {
            return;
        }
        gravityDown = gravityDown.normalize();

        if (gravityDown.y > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(180.0F));
        } else if (gravityDown.z < -0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
        } else if (gravityDown.z > 0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
        } else if (gravityDown.x > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(90.0F));
        } else if (gravityDown.x < -0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(-90.0F));
        }
    }
}
