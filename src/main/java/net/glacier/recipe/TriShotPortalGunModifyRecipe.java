package net.glacier.recipe;

import net.glacier.init.RecipeInit;
import net.glacier.item.TriShotPortalGun;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.SpecialRecipe;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/**
 * PortalMod-style 3x3 modifier recipe for the Tri-Shot Portal Gun.
 *
 * Layout:
 *   [   ][ Accent ][   ]
 *   [ P ][  Gun   ][ S ]
 *   [   ][ Portal3][   ]
 *
 * Accent accepts dye only. Primary/Secondary/Tertiary accept dye or one chain
 * total, matching PortalMod's single-lock behavior.
 */
public class TriShotPortalGunModifyRecipe extends SpecialRecipe {
    public static final Ingredient CHAIN_INGREDIENT = Ingredient.of(Items.CHAIN);

    private static final int ACCENT_SLOT = 1;
    private static final int PRIMARY_SLOT = 3;
    private static final int GUN_SLOT = 4;
    private static final int SECONDARY_SLOT = 5;
    private static final int TERTIARY_SLOT = 7;

    public TriShotPortalGunModifyRecipe(ResourceLocation id) {
        super(id);
    }

    @Override
    public boolean matches(CraftingInventory inventory, World world) {
        ItemStack gun = inventory.getItem(GUN_SLOT);
        if (gun.isEmpty() || !(gun.getItem() instanceof TriShotPortalGun)) {
            return false;
        }

        boolean hasModifier = false;
        boolean hasChain = false;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item.isEmpty() || i == GUN_SLOT) {
                continue;
            }

            hasModifier = true;

            if (i == ACCENT_SLOT) {
                if (item.getItem() instanceof DyeItem) {
                    continue;
                }
                return false;
            }

            if (i == PRIMARY_SLOT || i == SECONDARY_SLOT || i == TERTIARY_SLOT) {
                if (item.getItem() instanceof DyeItem) {
                    continue;
                }
                if (CHAIN_INGREDIENT.test(item) && !hasChain) {
                    hasChain = true;
                    continue;
                }
            }

            return false;
        }

        return hasModifier;
    }

    @Override
    public ItemStack assemble(CraftingInventory inventory) {
        ItemStack result = inventory.getItem(GUN_SLOT).copy();
        CompoundNBT nbt = result.getOrCreateTag();

        ItemStack accent = inventory.getItem(ACCENT_SLOT);
        ItemStack primary = inventory.getItem(PRIMARY_SLOT);
        ItemStack secondary = inventory.getItem(SECONDARY_SLOT);
        ItemStack tertiary = inventory.getItem(TERTIARY_SLOT);

        if (!accent.isEmpty() && accent.getItem() instanceof DyeItem) {
            nbt.putString("AccentColor", ((DyeItem) accent.getItem()).getDyeColor().getName());
        }
        if (!primary.isEmpty() && primary.getItem() instanceof DyeItem) {
            nbt.putString("LeftColor", ((DyeItem) primary.getItem()).getDyeColor().getName());
        }
        if (!secondary.isEmpty() && secondary.getItem() instanceof DyeItem) {
            nbt.putString("RightColor", ((DyeItem) secondary.getItem()).getDyeColor().getName());
        }
        if (!tertiary.isEmpty() && tertiary.getItem() instanceof DyeItem) {
            nbt.putString(TriShotPortalGun.TERTIARY_COLOR_KEY,
                    ((DyeItem) tertiary.getItem()).getDyeColor().getName());
        }

        String lock = "None";
        if (!primary.isEmpty() && CHAIN_INGREDIENT.test(primary)) lock = "Left";
        if (!secondary.isEmpty() && CHAIN_INGREDIENT.test(secondary)) lock = "Right";
        if (!tertiary.isEmpty() && CHAIN_INGREDIENT.test(tertiary)) lock = "Tertiary";

        nbt.putString("Locked", lock);
        nbt.remove(PortalGunHammerConfiguration.FIRE_MASK_NBT);
        PortalGunHammerConfiguration.setFireMask(result,
                "Left".equals(lock)
                        ? PortalGunHammerConfiguration.SECONDARY | PortalGunHammerConfiguration.TERTIARY
                        : "Right".equals(lock)
                        ? PortalGunHammerConfiguration.PRIMARY | PortalGunHammerConfiguration.TERTIARY
                        : "Tertiary".equals(lock)
                        ? PortalGunHammerConfiguration.PRIMARY | PortalGunHammerConfiguration.SECONDARY
                        : PortalGunHammerConfiguration.PRIMARY | PortalGunHammerConfiguration.SECONDARY | PortalGunHammerConfiguration.TERTIARY);
        nbt.putInt("LastPortal", 0);

        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width == 3 && height == 3;
    }

    @Override
    public IRecipeSerializer<?> getSerializer() {
        return RecipeInit.TRI_SHOT_PORTAL_GUN_MODIFY.get();
    }
}
