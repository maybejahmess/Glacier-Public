package net.glacier.client;

import net.glacier.Glacier;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

import java.util.List;

/** Adds search-only aliases for Glacier's laser testing elements. */
public final class LaserSearchAliasClientEvents {
    private static final String LASER_SEARCH_ALIAS = "laser thermal discouragement beam";

    private LaserSearchAliasClientEvents() {
    }

    /** Called by the client-only ItemStack tooltip mixin during search indexing. */
    public static void addAliasIfNeeded(ItemStack stack, List<ITextComponent> tooltip) {
        if (stack == null || tooltip == null || stack.isEmpty()) {
            return;
        }

        ResourceLocation itemId = stack.getItem().getRegistryName();
        if (itemId == null || !isLaserRelated(itemId)) {
            return;
        }

        for (ITextComponent line : tooltip) {
            if (line != null && LASER_SEARCH_ALIAS.equalsIgnoreCase(line.getString())) {
                return;
            }
        }

        tooltip.add(new StringTextComponent(LASER_SEARCH_ALIAS));
    }

    private static boolean isLaserRelated(ResourceLocation itemId) {
        if (!Glacier.MODID.equals(itemId.getNamespace())) {
            return false;
        }

        String path = itemId.getPath();

        // Every emitter, catcher, relay, dyed/hyperfluid variant, wall/full/ lowered form, and the Laser Field carries "laser" in its registry ID.
        if (path.contains("laser")) {
            return true;
        }

        // Laser-routing and laser-reflection testing elements whose display names use Portal terminology instead of the word laser.
        if (path.contains("redirection_cube")
                || path.equals("schrodingers_cube")
                || path.equals("reflection_gel")
                || path.contains("reflective_glass")) {
            return true;
        }

        // Cubes and fields whose defining Glacier behavior is passing, blocking, tinting, or reflecting Thermal Discouragement Beams.
        return path.equals("glass_cube")
                || path.endsWith("_stained_glass_cube")
                || path.equals("wire_mesh_cube")
                || path.equals("dirty_wire_mesh_cube")
                || path.equals("light_disruption_field_emitter")
                || path.equals("refractive_smokescreen_field_emitter");
    }
}
