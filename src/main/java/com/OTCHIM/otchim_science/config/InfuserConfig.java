package com.OTCHIM.otchim_science.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Port of 1.12.2 {@code config/InfuserConfig}: parses the Mana Infuser recipe
 * config while keeping the original {@code .cfg} format.
 *
 * <pre>
 * recipe_1 {
 *     S:input=minecraft:iron_ingot
 *     S:output=minecraft:gold_ingot
 *     D:required_flux=100.0
 * }
 * </pre>
 */
public final class InfuserConfig {
    public static final List<InfuserRecipe> RECIPES = new ArrayList<>();

    /** 1.12.2 main class used {@code infuser_recipes.cfg}; newer builds used {@code otchim_science_infuser_recipes.cfg}. */
    private static final String[] FILE_NAMES = {
            "otchim_science_infuser_recipes.cfg",
            "infuser_recipes.cfg"
    };

    public static void init(Path configDir) {
        RECIPES.clear();

        Path file = null;
        for (String name : FILE_NAMES) {
            Path candidate = configDir.resolve(name);
            if (java.nio.file.Files.exists(candidate)) {
                file = candidate;
                break;
            }
        }
        if (file == null) {
            file = configDir.resolve(FILE_NAMES[0]);
        }

        CfgFile cfg = CfgFile.load(file);

        // If the config is completely empty, add examples for clarity (like 1.12.2)
        if (cfg.sectionNames().isEmpty()) {
            CfgFile.Section r1 = cfg.section("recipe_1");
            cfg.getString(r1, "input", "minecraft:iron_ingot", "Входной предмет (формат: modid:name или modid:name:meta)");
            cfg.getString(r1, "output", "minecraft:gold_ingot", "Выходной предмет");
            cfg.getDouble(r1, "required_flux", 100.0, "Требуемое кол-во флюксов для идеального синтеза");

            CfgFile.Section r2 = cfg.section("recipe_2");
            cfg.getString(r2, "input", "minecraft:gold_ingot", "Входной предмет");
            cfg.getString(r2, "output", "minecraft:diamond", "Выходной предмет");
            cfg.getDouble(r2, "required_flux", 250.0, "Требуемое кол-во флюксов");
        }

        for (String category : cfg.sectionNames()) {
            if (!category.startsWith("recipe_")) {
                continue;
            }
            CfgFile.Section section = cfg.existingSection(category);
            String inputStr = cfg.getString(section, "input", "", null);
            String outputStr = cfg.getString(section, "output", "", null);
            float reqFlux = (float) cfg.getDouble(section, "required_flux", 100.0, null);

            ItemStack input = parseItemStack(inputStr);
            ItemStack output = parseItemStack(outputStr);

            if (!input.isEmpty() && !output.isEmpty()) {
                RECIPES.add(new InfuserRecipe(input, output, reqFlux));
            }
        }

        if (cfg.wasChanged()) {
            cfg.save(file);
        }
    }

    /**
     * Parses a "modid:name" / "modid:name:meta" string into an ItemStack.
     * Any 1.12 metadata suffix is accepted but ignored (1.21.1 has no metadata).
     */
    private static ItemStack parseItemStack(String str) {
        if (str == null || str.isBlank()) {
            return ItemStack.EMPTY;
        }
        String[] split = str.trim().split(":");
        if (split.length < 2) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(split[0] + ":" + split[1]);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
        return item.map(value -> new ItemStack(value, 1)).orElse(ItemStack.EMPTY);
    }

    private InfuserConfig() {
    }
}