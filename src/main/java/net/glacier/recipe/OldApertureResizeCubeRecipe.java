package net.glacier.recipe;

import net.glacier.init.ItemInit;
import net.glacier.init.RecipeInit;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.SpecialRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class OldApertureResizeCubeRecipe extends SpecialRecipe {
    private static final ResourceLocation PORTALMOD_VINTAGE_CUBE = new ResourceLocation("portalmod", "vintage_cube");
    private static final Set<ResourceLocation> VARIED_SCALE_CUBES = new HashSet<>(Arrays.asList(
            new ResourceLocation("glacier", "quarter_cube"),
            new ResourceLocation("glacier", "small_cube"),
            new ResourceLocation("glacier", "point_eight_five_cube"),
            new ResourceLocation("glacier", "medium_cube"),
            new ResourceLocation("glacier", "one_point_eight_five_cube"),
            new ResourceLocation("glacier", "big_cube"),
            new ResourceLocation("glacier", "huge_cube")
    ));

    public OldApertureResizeCubeRecipe(ResourceLocation id) {
        super(id);
    }

    @Override
    public boolean matches(CraftingInventory inventory, World world) {
        int baseCubes = 0;
        int scaleCubes = 0;
        Set<ResourceLocation> uniqueScaleCubes = new HashSet<>();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            ResourceLocation itemId = stack.getItem().getRegistryName();
            if (itemId == null) {
                return false;
            }

            if (PORTALMOD_VINTAGE_CUBE.equals(itemId)) {
                baseCubes++;
                continue;
            }

            if (!VARIED_SCALE_CUBES.contains(itemId)) {
                return false;
            }

            if (!uniqueScaleCubes.add(itemId)) {
                return false;
            }

            scaleCubes++;
        }

        return baseCubes == 1 && scaleCubes == 4;
    }

    @Override
    public ItemStack assemble(CraftingInventory inventory) {
        return new ItemStack(ItemInit.OLD_APERTURE_RESIZE_CUBE.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 5;
    }

    @Override
    public IRecipeSerializer<?> getSerializer() {
        return RecipeInit.OLD_APERTURE_RESIZE_CUBE.get();
    }
}
