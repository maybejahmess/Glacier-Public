package net.glacier.recipe;

import net.glacier.init.ItemInit;
import net.glacier.init.RecipeInit;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.SpecialRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;

public class PermanentCopyCubeRecipe extends SpecialRecipe {
    private static final ResourceLocation PORTALMOD_STORAGE_CUBE = new ResourceLocation("portalmod", "storage_cube");

    public PermanentCopyCubeRecipe(ResourceLocation id) {
        super(id);
    }

    @Override
    public boolean matches(CraftingInventory inventory, World world) {
        int storageCubes = 0;
        int cubeIngredients = 0;
        Set<ResourceLocation> uniqueCubeIngredients = new HashSet<>();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }

            ResourceLocation itemId = stack.getItem().getRegistryName();
            if (itemId == null) {
                return false;
            }

            if (PORTALMOD_STORAGE_CUBE.equals(itemId)) {
                storageCubes++;
                continue;
            }

            if (!isValidCopyCubeIngredient(itemId)) {
                return false;
            }

            if (!uniqueCubeIngredients.add(itemId)) {
                return false;
            }

            cubeIngredients++;
        }

        return storageCubes == 1 && cubeIngredients == 4;
    }

    @Override
    public ItemStack assemble(CraftingInventory inventory) {
        return new ItemStack(ItemInit.PERMANENT_COPY_CUBE.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 5;
    }

    @Override
    public IRecipeSerializer<?> getSerializer() {
        return RecipeInit.PERMANENT_COPY_CUBE.get();
    }

    private static boolean isValidCopyCubeIngredient(ResourceLocation itemId) {
        String namespace = itemId.getNamespace();
        String path = itemId.getPath();

        if (!("glacier".equals(namespace) || "portalmod".equals(namespace))) {
            return false;
        }

        if (!path.endsWith("_cube")) {
            return false;
        }

        if ("storage_cube".equals(path)) {
            return false;
        }

        if ("permanent_copy_cube".equals(path)) {
            return false;
        }

        if (path.startsWith("copy_cube_")) {
            return false;
        }

        return true;
    }
}
