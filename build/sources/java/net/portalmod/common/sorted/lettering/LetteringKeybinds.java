package net.portalmod.common.sorted.lettering;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.glfw.GLFW;

public final class LetteringKeybinds {
    public static final String CATEGORY = "key.categories.glacier.lettering";
    public static KeyBinding TOGGLE_GRID_SNAP;

    private LetteringKeybinds() {}

    public static void register() {
        TOGGLE_GRID_SNAP = new KeyBinding(
                "key.glacier.lettering.toggle_grid_snap",
                GLFW.GLFW_KEY_G,
                CATEGORY
        );
        ClientRegistry.registerKeyBinding(TOGGLE_GRID_SNAP);
    }
}
