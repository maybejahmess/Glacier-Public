package net.portalmod.common.sorted.lettering;

public final class LetteringGridSnapState {
    private static boolean enabled = false;

    private LetteringGridSnapState() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
    }
}
