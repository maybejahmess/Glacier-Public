package net.glacier.util;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.cube.glacier.BatteryCubeBase;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;

/** Shared Hammer, dropper, and pick-block timer configuration for timed cubes. */
public final class CubeTimerConfig {
    public static final int MAX_SECONDS = 999;
    public static final String ENTITY_TAG = "EntityTag";

    private CubeTimerConfig() {
    }

    public static boolean isTimed(Entity entity) {
        if (entity instanceof CopyCubeBase || entity instanceof BatteryCubeBase) return true;
        if (entity == null || entity.getType() == null || entity.getType().getRegistryName() == null) return false;
        net.minecraft.util.ResourceLocation id = entity.getType().getRegistryName();
        if (!"glacier".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return path.equals("copy_cube") || path.startsWith("copy_cube_")
                || path.equals("permanent_copy_cube")
                || path.equals("battery_cube") || path.startsWith("battery_cube_");
    }

    public static boolean isPermanent(Entity entity) {
        if (entity instanceof CopyCubeBase) return ((CopyCubeBase)entity).isTimerPermanent();
        if (entity instanceof BatteryCubeBase) return ((BatteryCubeBase)entity).isTimerPermanent();
        if (isTimed(entity)) {
            try {
                Object value = entity.getClass().getMethod("isTimerPermanent").invoke(entity);
                if (value instanceof Boolean) return (Boolean)value;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return false;
    }

    public static int getSeconds(Entity entity) {
        if (entity instanceof CopyCubeBase) return ((CopyCubeBase)entity).getConfiguredTimerSeconds();
        if (entity instanceof BatteryCubeBase) return ((BatteryCubeBase)entity).getConfiguredTimerSeconds();
        if (isTimed(entity)) {
            try {
                Object value = entity.getClass().getMethod("getConfiguredTimerSeconds").invoke(entity);
                if (value instanceof Number) return Math.max(0, ((Number)value).intValue());
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return 0;
    }

    public static void configure(Entity entity, int seconds, boolean permanent) {
        int clamped = Math.max(1, Math.min(MAX_SECONDS, seconds));
        if (entity instanceof CopyCubeBase) {
            ((CopyCubeBase)entity).configureTimer(clamped, permanent);
        } else if (entity instanceof BatteryCubeBase) {
            ((BatteryCubeBase)entity).configureTimer(clamped, permanent);
        } else if (isTimed(entity)) {
            try {
                entity.getClass().getMethod("configureTimer", int.class, boolean.class)
                        .invoke(entity, clamped, permanent);
            } catch (ReflectiveOperationException ignored) {
                // Unknown compatibility entity: do not fail the Hammer session.
            }
        }
    }

    public static void addSnapshot(Entity entity, CompoundNBT data) {
        boolean timed = isTimed(entity);
        data.putBoolean("Timed", timed);
        if (!timed) return;
        data.putBoolean("Permanent", isPermanent(entity));
        int seconds = getSeconds(entity);
        data.putInt("TimeSeconds", seconds <= 0 ? 1 : seconds);
    }

    public static void applySnapshot(Entity entity, CompoundNBT data) {
        if (!isTimed(entity) || !data.getBoolean("Timed")) return;
        configure(entity, data.getInt("TimeSeconds"), data.getBoolean("Permanent"));
    }

    public static void writeTimerToItem(ItemStack stack, Entity entity) {
        if (stack == null || stack.isEmpty() || !isTimed(entity)) return;
        CompoundNBT entityTag = stack.getOrCreateTagElement(ENTITY_TAG);
        if (entity instanceof CopyCubeBase) {
            CopyCubeBase cube = (CopyCubeBase)entity;
            entityTag.putInt("GlacierCopyCubeCopyDuration", cube.getConfiguredTimerTicks());
            entityTag.putInt("GlacierCopyCubeRemainingTicks", cube.getRemainingTimerTicks());
        } else {
            BatteryCubeBase cube = (BatteryCubeBase)entity;
            entityTag.putInt("GlacierBatteryCubeTotalTicks", cube.getTotalChargeTicks());
            entityTag.putInt("GlacierBatteryCubeRemainingTicks", cube.getTotalChargeTicks());
        }
    }

    public static TimerItemInfo readItemInfo(ItemStack stack, boolean battery) {
        if (stack == null || !stack.hasTag()) return null;
        CompoundNBT root = stack.getTag();
        if (root == null || !root.contains(ENTITY_TAG, 10)) return null;
        CompoundNBT entityTag = root.getCompound(ENTITY_TAG);
        String key = battery ? "GlacierBatteryCubeTotalTicks" : "GlacierCopyCubeCopyDuration";
        if (!entityTag.contains(key)) return null;
        int ticks = Math.max(0, entityTag.getInt(key));
        return new TimerItemInfo(ticks <= 0, ticks <= 0 ? 0 : Math.max(1, (ticks + 19) / 20));
    }

    public static final class TimerItemInfo {
        public final boolean permanent;
        public final int seconds;

        private TimerItemInfo(boolean permanent, int seconds) {
            this.permanent = permanent;
            this.seconds = seconds;
        }
    }
}
