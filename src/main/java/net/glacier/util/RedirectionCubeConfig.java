package net.glacier.util;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.cube.glacier.RedirectionCube;
import net.portalmod.common.sorted.cube.glacier.ThermalHyperfluidRedirectionCube;

/** Per-cube Ice Pick settings for Redirection and Thermal Hyperfluid Redirection cubes. */
public final class RedirectionCubeConfig {
    public static final String LASER_RANGE_NBT = "GlacierRedirectionLaserDistance";
    public static final String HYPERFLUID_BEND_NBT = "GlacierHyperfluidBendDistance";
    public static final String RANGE_CAPABLE_NBT = "RedirectionRangeCapable";
    public static final String BEND_CAPABLE_NBT = "HyperfluidBendCapable";
    public static final String RANGE_VALUE_NBT = "RedirectionLaserDistance";
    public static final String BEND_VALUE_NBT = "HyperfluidBendDistance";

    public static final int DEFAULT_LASER_DISTANCE = 64;
    public static final int MIN_LASER_DISTANCE = 1;
    /** Ice Pick GUI cap only. */
    public static final int MAX_LASER_DISTANCE = 128;
    /** Current straight-travel delay before normal Hyperfluid gravity begins. */
    public static final double DEFAULT_HYPERFLUID_BEND_DISTANCE = 4.0D;
    public static final double MIN_HYPERFLUID_BEND_DISTANCE = 1.0D;
    /** Ice Pick GUI cap only. */
    public static final double MAX_HYPERFLUID_BEND_DISTANCE = 128.0D;

    private RedirectionCubeConfig() {}

    public static boolean isNormalRedirection(Entity entity) {
        return entity instanceof RedirectionCube && !(entity instanceof ThermalHyperfluidRedirectionCube);
    }

    public static boolean isHyperfluidRedirection(Entity entity) {
        return entity instanceof ThermalHyperfluidRedirectionCube;
    }

    public static boolean isConfigurable(Entity entity) {
        return isNormalRedirection(entity) || isHyperfluidRedirection(entity);
    }

    public static int getLaserDistance(Entity entity) {
        if (!isNormalRedirection(entity)) return DEFAULT_LASER_DISTANCE;
        if (entity instanceof RedirectionCube) {
            return sanitizeRuntimeLaserDistance(((RedirectionCube)entity).getConfiguredLaserDistance());
        }
        CompoundNBT data = entity.getPersistentData();
        return sanitizeRuntimeLaserDistance(data.contains(LASER_RANGE_NBT, 99)
                ? data.getInt(LASER_RANGE_NBT) : DEFAULT_LASER_DISTANCE);
    }

    public static double getHyperfluidBendDistance(Entity entity) {
        if (!isHyperfluidRedirection(entity)) return DEFAULT_HYPERFLUID_BEND_DISTANCE;
        if (entity instanceof RedirectionCube) {
            return sanitizeRuntimeBendDistance(((RedirectionCube)entity).getConfiguredHyperfluidBendDistance());
        }
        CompoundNBT data = entity.getPersistentData();
        return sanitizeRuntimeBendDistance(data.contains(HYPERFLUID_BEND_NBT, 99)
                ? data.getDouble(HYPERFLUID_BEND_NBT) : DEFAULT_HYPERFLUID_BEND_DISTANCE);
    }

    public static void addSnapshot(Entity entity, CompoundNBT target) {
        if (entity == null || target == null) return;
        boolean range = isNormalRedirection(entity);
        boolean bend = isHyperfluidRedirection(entity);
        target.putBoolean(RANGE_CAPABLE_NBT, range);
        target.putBoolean(BEND_CAPABLE_NBT, bend);
        if (range) target.putInt(RANGE_VALUE_NBT, getLaserDistance(entity));
        if (bend) target.putInt(BEND_VALUE_NBT, (int)Math.round(getHyperfluidBendDistance(entity)));
    }

    /** Applies an Ice Pick/dropper snapshot. */
    public static void applySnapshot(Entity entity, CompoundNBT source) {
        if (entity == null || source == null) return;
        if (isNormalRedirection(entity) && source.getBoolean(RANGE_CAPABLE_NBT)) {
            int value = sanitizeRuntimeLaserDistance(source.contains(RANGE_VALUE_NBT, 99)
                    ? source.getInt(RANGE_VALUE_NBT) : DEFAULT_LASER_DISTANCE);
            if (entity instanceof RedirectionCube) ((RedirectionCube)entity).setConfiguredLaserDistance(value);
            else entity.getPersistentData().putInt(LASER_RANGE_NBT, value);
        }
        if (isHyperfluidRedirection(entity) && source.getBoolean(BEND_CAPABLE_NBT)) {
            int value = (int)Math.round(sanitizeRuntimeBendDistance(source.contains(BEND_VALUE_NBT, 99)
                    ? source.getDouble(BEND_VALUE_NBT) : DEFAULT_HYPERFLUID_BEND_DISTANCE));
            if (entity instanceof RedirectionCube) ((RedirectionCube)entity).setConfiguredHyperfluidBendDistance(value);
            else entity.getPersistentData().putInt(HYPERFLUID_BEND_NBT, value);
        }
    }

    /** Writes persistent ForgeData into a Cube item/dropper spawn-template EntityTag. */
    public static void writeSnapshotToEntityNbt(CompoundNBT spawn, CompoundNBT source) {
        if (spawn == null || source == null) return;
        CompoundNBT forgeData = spawn.contains("ForgeData", 10)
                ? spawn.getCompound("ForgeData").copy() : new CompoundNBT();
        if (source.getBoolean(RANGE_CAPABLE_NBT)) {
            forgeData.putInt(LASER_RANGE_NBT, sanitizeRuntimeLaserDistance(
                    source.contains(RANGE_VALUE_NBT, 99) ? source.getInt(RANGE_VALUE_NBT) : DEFAULT_LASER_DISTANCE));
        }
        if (source.getBoolean(BEND_CAPABLE_NBT)) {
            forgeData.putInt(HYPERFLUID_BEND_NBT, (int)Math.round(sanitizeRuntimeBendDistance(
                    source.contains(BEND_VALUE_NBT, 99) ? source.getDouble(BEND_VALUE_NBT)
                            : DEFAULT_HYPERFLUID_BEND_DISTANCE)));
        }
        spawn.put("ForgeData", forgeData);
    }

    /** Restores Ice Pick values from a held-item/dropper EntityTag. */
    public static void loadFromEntityNbt(Entity entity, CompoundNBT entityNbt) {
        if (!isConfigurable(entity) || entityNbt == null || !entityNbt.contains("ForgeData", 10)) return;
        CompoundNBT forgeData = entityNbt.getCompound("ForgeData");
        CompoundNBT snapshot = new CompoundNBT();
        if (isNormalRedirection(entity)) {
            snapshot.putBoolean(RANGE_CAPABLE_NBT, true);
            snapshot.putInt(RANGE_VALUE_NBT, forgeData.contains(LASER_RANGE_NBT, 99)
                    ? forgeData.getInt(LASER_RANGE_NBT) : DEFAULT_LASER_DISTANCE);
        }
        if (isHyperfluidRedirection(entity)) {
            snapshot.putBoolean(BEND_CAPABLE_NBT, true);
            snapshot.putInt(BEND_VALUE_NBT, forgeData.contains(HYPERFLUID_BEND_NBT, 99)
                    ? forgeData.getInt(HYPERFLUID_BEND_NBT) : (int)DEFAULT_HYPERFLUID_BEND_DISTANCE);
        }
        applySnapshot(entity, snapshot);
    }

    /** GUI-only clamp. */
    public static int clampLaserDistance(int value) {
        return Math.max(MIN_LASER_DISTANCE, Math.min(MAX_LASER_DISTANCE, value));
    }

    /** GUI-only clamp. */
    public static double clampBendDistance(double value) {
        if (!Double.isFinite(value)) return DEFAULT_HYPERFLUID_BEND_DISTANCE;
        return Math.max(MIN_HYPERFLUID_BEND_DISTANCE, Math.min(MAX_HYPERFLUID_BEND_DISTANCE, value));
    }

    public static int sanitizeRuntimeLaserDistance(int value) {
        return Math.max(MIN_LASER_DISTANCE, value);
    }

    public static double sanitizeRuntimeBendDistance(double value) {
        if (!Double.isFinite(value)) return DEFAULT_HYPERFLUID_BEND_DISTANCE;
        return Math.max(MIN_HYPERFLUID_BEND_DISTANCE, value);
    }
}
