package net.glacier.util;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.ModList;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Optional ApertureProps power integration for Glacier-owned devices.
 *
 * ApertureProps injects its own input tally into PortalMod devices. Glacier's
 * new tile entities don't have those redirects, so they must use the same
 * DeviceDrivenTestElements and CableDrivenTestElements tally explicitly.
 *
 * Keep these lookups optional: Glacier must still load without ApertureProps.
 * The method handles are cached once; no per-tick class loading or searching.
 * IMPORTANT: do not call this from vanilla PortalMod tick redirects; AP already
 * folds those there, and folding twice would count the inputs twice.
 */
public final class AperturePropsPowerCompatibility {
    @Nullable private static final Method DEVICES_FOLD;
    @Nullable private static final Method CABLES_FOLD;
    @Nullable private static final Method CABLE_HOLDS_INDICATOR;
    @Nullable private static final Method TARDALINE_HOLDS_INDICATOR;

    static {
        Method devices = null;
        Method cables = null;
        Method holdsCable = null;
        Method holdsTardaline = null;
        try {
            if (ModList.get().isLoaded("apertureprops")) {
                Class<?> deviceClass = Class.forName("org.lex.apertureprops.util.DeviceDrivenTestElements");
                Class<?> cableClass = Class.forName("org.lex.apertureprops.util.CableDrivenTestElements");
                devices = deviceClass.getMethod("fold", IndicatorInfo.class, World.class, List.class);
                cables = cableClass.getMethod("fold", IndicatorInfo.class, World.class, BlockState.class, BlockPos.class);
                Class<?> driven = Class.forName("org.lex.apertureprops.util.CableDrivenAntlines");
                Class<?> tardalines = Class.forName("org.lex.apertureprops.server.LineNetworks");
                holdsCable = driven.getMethod("isDriven", World.class, BlockPos.class);
                holdsTardaline = tardalines.getMethod("isPoweredByTardiline", World.class, BlockPos.class, BlockState.class);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Graceful compatibility fallback if a different AP version is installed.
        }
        DEVICES_FOLD = devices;
        CABLES_FOLD = cables;
        CABLE_HOLDS_INDICATOR = holdsCable;
        TARDALINE_HOLDS_INDICATOR = holdsTardaline;
    }

    private AperturePropsPowerCompatibility() {}

    /**
     * ApertureProps' antline block mixins only target PortalMod's base indicator
     * method. Glacier Secondary/Dual indicators override that method and need
     * to preserve the external power themselves, including direct rescans that
     * would otherwise turn off a cable/Tardaline-powered indicator.
     */
    public static boolean isExternalIndicatorPowered(World world, BlockPos pos, BlockState state) {
        if (world == null || pos == null || state == null) return false;
        if (CABLE_HOLDS_INDICATOR != null) {
            try {
                if (Boolean.TRUE.equals(CABLE_HOLDS_INDICATOR.invoke(null, world, pos))) return true;
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        if (TARDALINE_HOLDS_INDICATOR != null) {
            try {
                return Boolean.TRUE.equals(TARDALINE_HOLDS_INDICATOR.invoke(null, world, pos, state));
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        return false;
    }

    /** A dark attached cable still counts as an input, even though it does not hold ON. */
    public static boolean isExternalIndicatorConnected(World world, BlockPos pos, BlockState state) {
        if (isExternalIndicatorPowered(world, pos, state)) return true;
        return foldCable(new IndicatorInfo(0, 0), world, state, pos).hasIndicators;
    }

    /** Incorporates Tardaline device inputs and cable-box inputs with their dark/unpowered states. */
    public static IndicatorInfo fold(IndicatorInfo base, World world, List<BlockPos> positions,
                                      BlockState state, BlockPos owner) {
        if (base == null || world == null || positions == null) return base;
        IndicatorInfo info = base;
        if (DEVICES_FOLD != null) {
            try {
                Object result = DEVICES_FOLD.invoke(null, info, world, positions);
                if (result instanceof IndicatorInfo) info = (IndicatorInfo)result;
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        return foldCable(info, world, state, owner);
    }

    /** Counts a cable attached to an additional emitter of the same field, if present. */
    public static IndicatorInfo foldCable(IndicatorInfo base, World world, BlockState state, BlockPos owner) {
        if (base == null || world == null || state == null || owner == null || CABLES_FOLD == null) return base;
        try {
            Object result = CABLES_FOLD.invoke(null, base, world, state, owner);
            if (result instanceof IndicatorInfo) return (IndicatorInfo)result;
        } catch (ReflectiveOperationException | LinkageError ignored) { }
        return base;
    }
}
