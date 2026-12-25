package com.OTCHIM.otchim_science.jei;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.util.HbmCompat;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Port of 1.12.2 {@code jei/OtchimJEIPlugin} for JEI 19.x (1.21.1).
 * Adds one custom category "Кристаллизация антрацена": dropping an HBM fluid
 * tank with liquid anthracene into ice-cooled water freezes it into Anthracene.
 */
@JeiPlugin
public class OtchimJEIPlugin implements IModPlugin {
    public static final String ANTHRACENE_INFO =
            "Чтобы кристаллизовать антрацен "
                    + "попробуйте выкинуть 1000мб жидкого антрацена в ЛЕДЯНУЮ воду."
                    + "\n\n(Подсказка: блок воды нужно охладить снаружи самым прямым образом)";

    public static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new FreezeConversionCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // Input (HBM tank) may be empty when HBM is not installed
        ItemStack tank = HbmCompat.getAnthraceneTankStack();
        FreezeConversionRecipe recipe = new FreezeConversionRecipe(tank, new ItemStack(ModItems.ANTHRACENE.get()));
        registration.addRecipes(FreezeConversionCategory.RECIPE_TYPE, List.of(recipe));
    }
}
