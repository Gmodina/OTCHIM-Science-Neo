package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.util.RecipeGravityAmulet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Recipe serializer registry. Simple shaped/shapeless recipes are data-driven
 * JSON ({@code data/otchim_science/recipe/*.json}); the custom Gravity Amulet
 * recipe (pendant + case, carrying NBT &amp; enchantments) has its own serializer.
 */
public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, OtchimScience.MODID);

    /** Port of 1.12.2 {@code util/RecipeGravityAmulet} (special crafting recipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipeGravityAmulet>> GRAVITY_AMULET =
            RECIPE_SERIALIZERS.register("crafting_special_gravity_amulet",
                    () -> new SimpleCraftingRecipeSerializer<>(RecipeGravityAmulet::new));

    private ModRecipeSerializers() {
    }
}
