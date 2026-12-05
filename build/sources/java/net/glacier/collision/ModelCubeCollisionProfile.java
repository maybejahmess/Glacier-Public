package net.glacier.collision;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.glacier.compat.GravityModCompat;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.glacier.OrbitCube;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Server-safe compound collision profile for a rendered cube model. */
public final class ModelCubeCollisionProfile {
    private final double modelWidthPixels;
    private final double modelHeightPixels;
    private final double baseEntityWidth;
    private final double baseEntityHeight;
    private final double pixelsPerBlock;
    private final List<LocalBox> boxes;

    public ModelCubeCollisionProfile(double modelWidthPixels,
                                     double modelHeightPixels,
                                     double baseEntityWidth,
                                     double baseEntityHeight,
                                     double pixelsPerBlock,
                                     List<LocalBox> boxes) {
        this.modelWidthPixels = Math.max(0.0001D, modelWidthPixels);
        this.modelHeightPixels = Math.max(0.0001D, modelHeightPixels);
        this.baseEntityWidth = Math.max(0.0001D, baseEntityWidth);
        this.baseEntityHeight = Math.max(0.0001D, baseEntityHeight);
        this.pixelsPerBlock = Math.max(0.0001D, pixelsPerBlock);
        this.boxes = Collections.unmodifiableList(new ArrayList<>(boxes));
    }

    public List<OrientedCollisionBox> build(Entity entity) {
        return buildInternal(entity, entity.position(), getEntityYawRadians(entity), false);
    }

    public List<OrientedCollisionBox> build(Entity entity,
                                            Vector3d entityPosition,
                                            double yawRadians) {
        return buildInternal(entity, entityPosition, yawRadians, false);
    }

    /**
     * Fast path retained for ordinary DOWN-gravity cubes. If Gravity Mod's newer rigid-body
     * physics is actively controlling the cube, buildInternal automatically uses its full X/Y/Z
     * orientation instead, even through this legacy-named helper.
     */
    List<OrientedCollisionBox> buildDownGravityCube(Entity entity) {
        return buildInternal(entity, entity.position(), getEntityYawRadians(entity), true);
    }

    List<OrientedCollisionBox> buildDownGravityCube(Entity entity,
                                                     Vector3d entityPosition,
                                                     double yawRadians) {
        return buildInternal(entity, entityPosition, yawRadians, true);
    }

    AxisAlignedBB getBoundsDownGravityCube(Entity entity) {
        return getBounds(buildDownGravityCube(entity));
    }

    AxisAlignedBB getBoundsDownGravityCube(Entity entity,
                                            Vector3d entityPosition,
                                            double yawRadians) {
        return getBounds(buildDownGravityCube(entity, entityPosition, yawRadians));
    }

    private List<OrientedCollisionBox> buildInternal(Entity entity,
                                                      Vector3d entityPosition,
                                                      double yawRadians,
                                                      boolean downGravityFastPath) {
        AxisAlignedBB entityBox = entity.getBoundingBox();
        if (entityBox == null || boxes.isEmpty()) {
            return Collections.emptyList();
        }

        // Scale in the entity's LOCAL gravity frame.
        double collisionWidth = entity.getBbWidth();
        double collisionHeight = entity.getBbHeight();
        if (entity instanceof ModelCubeCollisionDimensions) {
            ModelCubeCollisionDimensions dimensions = (ModelCubeCollisionDimensions)entity;
            double providedWidth = dimensions.glacier$getModelCollisionWidth();
            double providedHeight = dimensions.glacier$getModelCollisionHeight();
            if (Double.isFinite(providedWidth) && providedWidth > 0.0D) {
                collisionWidth = providedWidth;
            }
            if (Double.isFinite(providedHeight) && providedHeight > 0.0D) {
                collisionHeight = providedHeight;
            }
        }

        double entityScaleXZ = collisionWidth / baseEntityWidth;
        double entityScaleY = collisionHeight / baseEntityHeight;
        double scaleX = entityScaleXZ / pixelsPerBlock;
        double scaleY = entityScaleY / pixelsPerBlock;
        double scaleZ = entityScaleXZ / pixelsPerBlock;

        GravityModCompat.CubeRigidTransform rigid =
                GravityModCompat.getCubeRigidTransform(entity);

        Vector3d modelCenter;
        Vector3d worldAxisX;
        Vector3d worldAxisY;
        Vector3d worldAxisZ;
        double cos = Math.cos(yawRadians);
        double sin = Math.sin(yawRadians);

        if (rigid != null) {
            // Gravity Mod owns the cube's rigid-body orientation.  Its model-box centre is
            // authoritative for the entity anchor/gravity direction, while Glacier keeps its
            // own authored collision profile and simply lays those local boxes onto the rigid
            // body's X/Y/Z axes.  Hypothetical/swept positions preserve the same orientation.
            Vector3d positionDelta = entityPosition.subtract(entity.position());
            modelCenter = rigid.center.add(positionDelta);
            worldAxisX = rigid.axisX;
            worldAxisY = rigid.axisY;
            worldAxisZ = rigid.axisZ;
        } else {
            Vector3d currentOffset = entityBox.getCenter().subtract(entity.position());
            modelCenter = entityPosition.add(currentOffset);

            // PortalMod yaw is local yaw.  DOWN gravity is already world-space identity.
            Vector3d localAxisX = new Vector3d(cos, 0.0D, sin);
            Vector3d localAxisY = new Vector3d(0.0D, 1.0D, 0.0D);
            Vector3d localAxisZ = new Vector3d(-sin, 0.0D, cos);
            worldAxisX = downGravityFastPath
                    ? localAxisX
                    : GravityModCompat.localToWorld(entity, localAxisX);
            worldAxisY = downGravityFastPath
                    ? localAxisY
                    : GravityModCompat.localToWorld(entity, localAxisY);
            worldAxisZ = downGravityFastPath
                    ? localAxisZ
                    : GravityModCompat.localToWorld(entity, localAxisZ);
        }

        List<OrientedCollisionBox> result = new ArrayList<>(boxes.size());
        for (LocalBox local : boxes) {
            double localCenterX = (local.minX + local.maxX) * 0.5D * scaleX;
            double localCenterY = (local.minY + local.maxY) * 0.5D * scaleY;
            double localCenterZ = (local.minZ + local.maxZ) * 0.5D * scaleZ;

            Vector3d worldOffset;
            if (rigid != null) {
                worldOffset = worldAxisX.scale(localCenterX)
                        .add(worldAxisY.scale(localCenterY))
                        .add(worldAxisZ.scale(localCenterZ));
            } else {
                Vector3d yawedLocalOffset = new Vector3d(
                        localCenterX * cos - localCenterZ * sin,
                        localCenterY,
                        localCenterX * sin + localCenterZ * cos
                );
                worldOffset = downGravityFastPath
                        ? yawedLocalOffset
                        : GravityModCompat.localToWorld(entity, yawedLocalOffset);
            }

            Vector3d center = modelCenter.add(worldOffset);
            result.add(new OrientedCollisionBox(
                    center,
                    Math.abs(local.maxX - local.minX) * 0.5D * scaleX,
                    Math.abs(local.maxY - local.minY) * 0.5D * scaleY,
                    Math.abs(local.maxZ - local.minZ) * 0.5D * scaleZ,
                    worldAxisX,
                    worldAxisY,
                    worldAxisZ
            ));
        }
        return result;
    }

    /** Converts the rotated model profile into conservative axis-aligned slices. */
    public List<AxisAlignedBB> buildAxisAlignedSlices(Entity entity) {
        List<OrientedCollisionBox> oriented = build(entity);
        if (oriented.isEmpty()) {
            return Collections.emptyList();
        }

        List<AxisAlignedBB> slices = new ArrayList<>();
        for (OrientedCollisionBox box : oriented) {
            slices.addAll(box.toAxisAlignedSlices());
        }
        return slices;
    }

    public AxisAlignedBB getBounds(Entity entity) {
        return getBounds(build(entity));
    }

    public AxisAlignedBB getBounds(Entity entity,
                                   Vector3d entityPosition,
                                   double yawRadians) {
        return getBounds(build(entity, entityPosition, yawRadians));
    }

    public static AxisAlignedBB getBounds(List<OrientedCollisionBox> boxes) {
        AxisAlignedBB bounds = null;
        for (OrientedCollisionBox box : boxes) {
            AxisAlignedBB current = box.getBounds();
            bounds = bounds == null ? current : bounds.minmax(current);
        }
        return bounds;
    }

    public static double getEntityYawRadians(Entity entity) {
        float yaw = entity.yRot;

        /* Normal CubeRenderer instances extend LivingRenderer and visually use yBodyRot, so the established profile follows body yaw for those Cubes. */
        boolean usesOrbitRendererYaw = entity instanceof OrbitCube
                && ((OrbitCube)entity).glacier$usesOrbitRendererYaw();
        if (!usesOrbitRendererYaw && entity instanceof LivingEntity) {
            float bodyYaw = ((LivingEntity)entity).yBodyRot;
            if (Float.isFinite(bodyYaw)) {
                yaw = bodyYaw;
            }
        }
        return Math.toRadians(yaw);
    }

    public static final class LocalBox {
        public final double minX;
        public final double minY;
        public final double minZ;
        public final double maxX;
        public final double maxY;
        public final double maxZ;

        public LocalBox(double minX, double minY, double minZ,
                        double maxX, double maxY, double maxZ) {
            this.minX = Math.min(minX, maxX);
            this.minY = Math.min(minY, maxY);
            this.minZ = Math.min(minZ, maxZ);
            this.maxX = Math.max(minX, maxX);
            this.maxY = Math.max(minY, maxY);
            this.maxZ = Math.max(minZ, maxZ);
        }
    }
}
