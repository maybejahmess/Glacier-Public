package net.portalmod.common.sorted.lettering;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;

public final class LetteringScaleState {
    private static int clientScale = 16;

    private LetteringScaleState() {}

    public static int getClientScale() {
        return clamp(clientScale);
    }

    public static void setClientScale(int scale) {
        clientScale = clamp(scale);
    }

    public static int changeClientScale(int delta) {
        clientScale = clamp(clientScale + delta);
        return clientScale;
    }

    public static int getScaleFromStackOrGlobal(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            CompoundNBT tag = stack.getTag();
            if (tag != null && tag.contains(LetteringBlockItem.SCALE_KEY)) {
                int scale = clamp(tag.getInt(LetteringBlockItem.SCALE_KEY));
                setClientScale(scale);
                return scale;
            }
        }
        return getClientScale();
    }

    private static int clamp(int scale) {
        return Math.max(1, Math.min(16, scale));
    }
}
