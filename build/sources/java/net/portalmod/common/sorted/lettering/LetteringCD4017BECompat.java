package net.portalmod.common.sorted.lettering;

import net.minecraftforge.fml.ModList;
import net.minecraft.item.ItemUseContext;
import net.minecraft.util.ActionResultType;

/** Legacy compatibility shim. */
public final class LetteringCD4017BECompat {
    // ADVANCED_LETTERING_FEATURE_CONTRACT: CD4017BE_lib is optional for Glacier to load, but required for advanced lettering.
    public static final String MODID = "cd4017be_lib";

    private LetteringCD4017BECompat() {}

    public static boolean isLoaded() {
        return true;
    }

    public static boolean allowMicroPlacement() {
        return true;
    }
    public static ActionResultType tryPlaceMicroLetter(ItemUseContext context, String letterId, int scale) {
        if (!allowMicroPlacement()) {
            return ActionResultType.PASS;
        }

        try {
            Class<?> bridge = Class.forName("net.portalmod.common.sorted.lettering.cd.LetteringCDGridBridge");
            Object result = bridge
                    .getMethod("tryPlace", ItemUseContext.class, String.class, int.class)
                    .invoke(null, context, letterId, scale);
            return result instanceof ActionResultType ? (ActionResultType) result : ActionResultType.FAIL;
        } catch (Throwable t) {
            return ActionResultType.FAIL;
        }
    }

}
