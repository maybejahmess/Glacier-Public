package net.glacier.init;

import net.glacier.Glacier;
import net.glacier.recipe.OldApertureResizeCubeRecipe;
import net.glacier.recipe.PermanentCopyCubeRecipe;
import net.glacier.recipe.ResizeCubeRecipe;
import net.glacier.recipe.TriShotPortalGunModifyRecipe;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.SpecialRecipeSerializer;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class RecipeInit {
    public static final DeferredRegister<IRecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Glacier.MODID);

    public static final RegistryObject<SpecialRecipeSerializer<PermanentCopyCubeRecipe>> PERMANENT_COPY_CUBE =
            RECIPE_SERIALIZERS.register("permanent_copy_cube", () -> new SpecialRecipeSerializer<>(PermanentCopyCubeRecipe::new));

    public static final RegistryObject<SpecialRecipeSerializer<ResizeCubeRecipe>> RESIZE_CUBE =
            RECIPE_SERIALIZERS.register("resize_cube", () -> new SpecialRecipeSerializer<>(ResizeCubeRecipe::new));

    public static final RegistryObject<SpecialRecipeSerializer<OldApertureResizeCubeRecipe>> OLD_APERTURE_RESIZE_CUBE =
            RECIPE_SERIALIZERS.register("old_aperture_resize_cube", () -> new SpecialRecipeSerializer<>(OldApertureResizeCubeRecipe::new));

    public static final RegistryObject<SpecialRecipeSerializer<TriShotPortalGunModifyRecipe>> TRI_SHOT_PORTAL_GUN_MODIFY =
            RECIPE_SERIALIZERS.register("tri_shot_portal_gun_modifying",
                    () -> new SpecialRecipeSerializer<>(TriShotPortalGunModifyRecipe::new));

    private RecipeInit() {
    }
}
