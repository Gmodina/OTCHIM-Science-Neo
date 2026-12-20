package com.OTCHIM.otchim_science.config;

import net.minecraft.world.item.ItemStack;

/**
 * Port of 1.12.2 {@code config/InfuserRecipe}: one Mana Infuser recipe
 * (input stack -> output stack at a required flux amount).
 */
public final class InfuserRecipe {
    public final ItemStack input;
    public final ItemStack output;
    public final float requiredFlux;

    public InfuserRecipe(ItemStack input, ItemStack output, float requiredFlux) {
        this.input = input;
        this.output = output;
        this.requiredFlux = requiredFlux;
    }

    /** Checks whether the given slot stack matches this recipe's input. */
    public boolean matchesInput(ItemStack stack) {
        return !stack.isEmpty() && !this.input.isEmpty() && ItemStack.isSameItem(this.input, stack);
    }
}