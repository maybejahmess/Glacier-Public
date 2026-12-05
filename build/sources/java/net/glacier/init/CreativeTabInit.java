package net.glacier.init;

import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;

/** Creative menu tab for PortalMod: Glacier items. */
public class CreativeTabInit {
    public static final ItemGroup GLACIER = new ItemGroup("glacier") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ItemInit.HAMMER.get());
        }
    };

    private CreativeTabInit() {}
}
