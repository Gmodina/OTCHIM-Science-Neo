package com.OTCHIM.otchim_science.jei;

import net.minecraft.world.item.ItemStack;

/**
 * Port of 1.12.2 {@code jei/FreezeConversionWrapper} data: one JEI info recipe
 * of the "anthracene crystallization" category - an HBM fluid tank (input,
 * may be empty when HBM is absent) freezes into Anthracene (output).
 */
public record FreezeConversionRecipe(ItemStack input, ItemStack output) {
}
