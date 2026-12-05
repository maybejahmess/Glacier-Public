package net.glacier.util;

import net.glacier.common.CubePhysicalProperties;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.cube.Cube;

/** Per-cube Cohesion Gel ceiling-stick timing configured from the Ice Pick Cube Weight page. */
public final class CohesionGelConfig {
    public static final int MIN_SECONDS = 0;
    public static final int MAX_SECONDS = 999;

    public static final String SNAPSHOT_MIN_NBT = "CohesionStickMinSeconds";
    public static final String SNAPSHOT_MAX_NBT = "CohesionStickMaxSeconds";
    public static final String SNAPSHOT_PERMANENT_NBT = "CohesionStickPermanent";
    public static final String SNAPSHOT_OVERRIDDEN_NBT = "CohesionStickOverridden";

    private static final String CONFIGURED_NBT = "GlacierCohesionStickConfigured";
    private static final String MIN_NBT = "GlacierCohesionStickMinSeconds";
    private static final String MAX_NBT = "GlacierCohesionStickMaxSeconds";
    private static final String PERMANENT_NBT = "GlacierCohesionStickPermanent";

    private CohesionGelConfig() {
    }

    public static int clampSeconds(int seconds) {
        return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
    }

    public static boolean hasOverride(Cube cube) {
        return cube != null && cube.getPersistentData().getBoolean(CONFIGURED_NBT);
    }

    public static boolean isPermanent(Cube cube) {
        return hasOverride(cube) && cube.getPersistentData().getBoolean(PERMANENT_NBT);
    }

    public static int getMinSeconds(Cube cube) {
        if (hasOverride(cube)) return clampSeconds(cube.getPersistentData().getInt(MIN_NBT));
        return defaultMinSeconds(CubePhysicalProperties.getWeight(cube));
    }

    public static int getMaxSeconds(Cube cube) {
        if (hasOverride(cube)) return clampSeconds(cube.getPersistentData().getInt(MAX_NBT));
        return defaultMaxSeconds(CubePhysicalProperties.getWeight(cube));
    }

    /** Native automatic range: the lightest Cubes use 10-15 seconds and the heaviest trend smoothly toward 5 seconds. */
    public static int defaultMinSeconds(double weight) {
        double t = normalizedWeight(weight);
        return clampSeconds((int)Math.round(10.0D - 5.0D * t));
    }

    public static int defaultMaxSeconds(double weight) {
        double t = normalizedWeight(weight);
        int min = defaultMinSeconds(weight);
        return Math.max(min, clampSeconds((int)Math.round(15.0D - 10.0D * t)));
    }

    private static double normalizedWeight(double weight) {
        double clamped = Math.max(CubePhysicalProperties.MIN_WEIGHT,
                Math.min(CubePhysicalProperties.MAX_WEIGHT, weight));
        double min = CubePhysicalProperties.MIN_WEIGHT;
        double max = CubePhysicalProperties.MAX_WEIGHT;
        double denominator = Math.log(max / min);
        if (!Double.isFinite(denominator) || denominator <= 0.0D) return 0.0D;
        double value = Math.log(clamped / min) / denominator;
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    public static void configure(Cube cube, int minSeconds, int maxSeconds, boolean permanent) {
        if (cube == null) return;
        int min = clampSeconds(minSeconds);
        int max = clampSeconds(maxSeconds);
        if (min > max) {
            int swap = min;
            min = max;
            max = swap;
        }
        CompoundNBT persistent = cube.getPersistentData();
        persistent.putBoolean(CONFIGURED_NBT, true);
        persistent.putInt(MIN_NBT, min);
        persistent.putInt(MAX_NBT, max);
        persistent.putBoolean(PERMANENT_NBT, permanent);
    }

    public static void clearOverride(Cube cube) {
        if (cube == null) return;
        CompoundNBT persistent = cube.getPersistentData();
        persistent.remove(CONFIGURED_NBT);
        persistent.remove(MIN_NBT);
        persistent.remove(MAX_NBT);
        persistent.remove(PERMANENT_NBT);
    }

    public static void addSnapshot(Cube cube, CompoundNBT snapshot) {
        if (cube == null || snapshot == null) return;
        snapshot.putInt(SNAPSHOT_MIN_NBT, getMinSeconds(cube));
        snapshot.putInt(SNAPSHOT_MAX_NBT, getMaxSeconds(cube));
        snapshot.putBoolean(SNAPSHOT_PERMANENT_NBT, isPermanent(cube));
        snapshot.putBoolean(SNAPSHOT_OVERRIDDEN_NBT, hasOverride(cube));
    }

    public static void applySnapshot(Cube cube, CompoundNBT snapshot) {
        if (cube == null || snapshot == null) return;
        if (!snapshot.contains(SNAPSHOT_MIN_NBT, 99)
                && !snapshot.contains(SNAPSHOT_MAX_NBT, 99)
                && !snapshot.contains(SNAPSHOT_PERMANENT_NBT)
                && !snapshot.contains(SNAPSHOT_OVERRIDDEN_NBT)) {
            return;
        }
        if (snapshot.contains(SNAPSHOT_OVERRIDDEN_NBT) && !snapshot.getBoolean(SNAPSHOT_OVERRIDDEN_NBT)) {
            clearOverride(cube);
            return;
        }
        int min = snapshot.contains(SNAPSHOT_MIN_NBT, 99)
                ? snapshot.getInt(SNAPSHOT_MIN_NBT) : getMinSeconds(cube);
        int max = snapshot.contains(SNAPSHOT_MAX_NBT, 99)
                ? snapshot.getInt(SNAPSHOT_MAX_NBT) : getMaxSeconds(cube);
        configure(cube, min, max, snapshot.getBoolean(SNAPSHOT_PERMANENT_NBT));
    }

    public static void writeSnapshotToEntityNbt(CompoundNBT entityNbt, CompoundNBT snapshot) {
        if (entityNbt == null || snapshot == null) return;
        if (!snapshot.contains(SNAPSHOT_MIN_NBT, 99)
                && !snapshot.contains(SNAPSHOT_MAX_NBT, 99)
                && !snapshot.contains(SNAPSHOT_PERMANENT_NBT)
                && !snapshot.contains(SNAPSHOT_OVERRIDDEN_NBT)) {
            return;
        }
        if (snapshot.contains(SNAPSHOT_OVERRIDDEN_NBT) && !snapshot.getBoolean(SNAPSHOT_OVERRIDDEN_NBT)) {
            entityNbt.remove(CONFIGURED_NBT);
            entityNbt.remove(MIN_NBT);
            entityNbt.remove(MAX_NBT);
            entityNbt.remove(PERMANENT_NBT);
            return;
        }
        int min = clampSeconds(snapshot.getInt(SNAPSHOT_MIN_NBT));
        int max = clampSeconds(snapshot.getInt(SNAPSHOT_MAX_NBT));
        if (min > max) {
            int swap = min;
            min = max;
            max = swap;
        }
        entityNbt.putBoolean(CONFIGURED_NBT, true);
        entityNbt.putInt(MIN_NBT, min);
        entityNbt.putInt(MAX_NBT, max);
        entityNbt.putBoolean(PERMANENT_NBT, snapshot.getBoolean(SNAPSHOT_PERMANENT_NBT));
    }

    public static void save(Cube cube, CompoundNBT entityNbt) {
        if (cube == null || entityNbt == null) return;
        if (!hasOverride(cube)) {
            entityNbt.remove(CONFIGURED_NBT);
            entityNbt.remove(MIN_NBT);
            entityNbt.remove(MAX_NBT);
            entityNbt.remove(PERMANENT_NBT);
            return;
        }
        entityNbt.putBoolean(CONFIGURED_NBT, true);
        entityNbt.putInt(MIN_NBT, getMinSeconds(cube));
        entityNbt.putInt(MAX_NBT, getMaxSeconds(cube));
        entityNbt.putBoolean(PERMANENT_NBT, isPermanent(cube));
    }

    public static void load(Cube cube, CompoundNBT entityNbt) {
        if (cube == null || entityNbt == null) return;
        if (!entityNbt.getBoolean(CONFIGURED_NBT)) {
            clearOverride(cube);
            return;
        }
        configure(cube, entityNbt.getInt(MIN_NBT), entityNbt.getInt(MAX_NBT),
                entityNbt.getBoolean(PERMANENT_NBT));
    }
}
