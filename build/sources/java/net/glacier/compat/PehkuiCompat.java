package net.glacier.compat;

import net.minecraft.entity.Entity;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class PehkuiCompat {
    private static Boolean loadedCache = null;
    private static Object baseScaleType = null;
    private static Object motionScaleType = null;
    private static Method getScaleDataMethod = null;
    private static Method getScaleMethod = null;
    private static Method setScaleMethod = null;
    private static Method setTargetScaleMethod = null;
    private static Method setScaleTickDelayMethod = null;

    private PehkuiCompat() {}

    public static boolean isLoaded() {
        if (loadedCache == null) {
            loadedCache = ModList.get().isLoaded("pehkui") && initReflection();
        }

        return loadedCache;
    }

    public static float getScale(Entity entity, float fallback) {
        return getTypedScale(baseScaleType, entity, fallback);
    }

    public static void setScale(Entity entity, float scale, int tickDelay) {
        setTypedScale(baseScaleType, entity, scale, tickDelay);
    }

    /** Sets Pehkui's raw MOTION scale independently of the BASE/dimension scale. */
    public static void setMotionScale(Entity entity, float scale, int tickDelay) {
        setTypedScale(motionScaleType, entity, scale, tickDelay);
    }

    private static float getTypedScale(Object scaleType, Entity entity, float fallback) {
        if (!isLoaded() || scaleType == null || entity == null) return fallback;

        try {
            Object scaleData = getScaleData(scaleType, entity);
            Object value = getScaleMethod.invoke(scaleData);
            if (value instanceof Number) {
                return ((Number) value).floatValue();
            }
        } catch (Throwable ignored) {
            loadedCache = false;
        }

        return fallback;
    }

    private static void setTypedScale(Object scaleType, Entity entity, float scale, int tickDelay) {
        if (!isLoaded() || scaleType == null || entity == null) return;

        try {
            Object scaleData = getScaleData(scaleType, entity);

            if (setScaleTickDelayMethod != null) {
                setScaleTickDelayMethod.invoke(scaleData, tickDelay);
            }

            if (setTargetScaleMethod != null) {
                setTargetScaleMethod.invoke(scaleData, scale);
            } else {
                setScaleMethod.invoke(scaleData, scale);
            }
        } catch (Throwable ignored) {
            loadedCache = false;
        }
    }

    private static Object getScaleData(Object scaleType, Entity entity) throws Exception {
        return getScaleDataMethod.invoke(scaleType, entity);
    }

    private static boolean initReflection() {
        try {
            Class<?> scaleTypesClass = Class.forName("virtuoel.pehkui.api.ScaleTypes");
            Field baseField = scaleTypesClass.getField("BASE");
            Field motionField = scaleTypesClass.getField("MOTION");
            baseScaleType = baseField.get(null);
            motionScaleType = motionField.get(null);

            getScaleDataMethod = baseScaleType.getClass().getMethod("getScaleData", Entity.class);

            Class<?> scaleDataClass = Class.forName("virtuoel.pehkui.api.ScaleData");
            getScaleMethod = scaleDataClass.getMethod("getScale");
            setScaleMethod = scaleDataClass.getMethod("setScale", float.class);

            try {
                setTargetScaleMethod = scaleDataClass.getMethod("setTargetScale", float.class);
            } catch (NoSuchMethodException ignored) {
                setTargetScaleMethod = null;
            }

            try {
                setScaleTickDelayMethod = scaleDataClass.getMethod("setScaleTickDelay", int.class);
            } catch (NoSuchMethodException ignored) {
                setScaleTickDelayMethod = null;
            }

            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
