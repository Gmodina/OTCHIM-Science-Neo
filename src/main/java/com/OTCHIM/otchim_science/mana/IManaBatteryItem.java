package com.OTCHIM.otchim_science.mana;

import net.minecraft.world.item.ItemStack;

/**
 * Forward interface for mana batteries ({@code ItemManaBattery}, Stage 4).
 *
 * <p>Machines in Stage 3 (Mana Infuser, ManaManager battery bonus) must not
 * depend on the item class directly, so the contract lives here and the item
 * implements it later.</p>
 */
public interface IManaBatteryItem {
    /** Maximum flux storage of this battery tier. */
    int getCapacity(ItemStack stack);

    /** Currently stored flux. */
    int getCurrentFlux(ItemStack stack);

    /** Stores flux (clamped to [0, capacity]). */
    void setCurrentFlux(ItemStack stack, int flux);

    /** Whether the battery is switched on by the player. */
    boolean isActive(ItemStack stack);

    /** Extra biome mana ("Пси") granted while the battery is active. */
    int getBoostValue(ItemStack stack);
}