package com.OTCHIM.otchim_science.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * Optional HBM (HBM's Nuclear Tech Mod) integration helpers. Every entry point
 * is a safe no-op / empty result when HBM is not installed.
 *
 * <p>The 1.12.2 mod keyed the anthracene-filled fluid tank by item metadata:
 * {@code hbm:fluid_tank_full} with meta {@code 1101} (1000 mB of liquid
 * anthracene). 1.21.1 has no item metadata; until an HBM 1.21.1 port is
 * verified, the base item id {@code hbm:fluid_tank_full} is matched (frozen
 * fallback: nothing matches while HBM is absent).</p>
 */
public final class HbmCompat {
    public static final String HBM_MODID = "hbm";
    private static final ResourceLocation TANK_ID =
            ResourceLocation.fromNamespaceAndPath(HBM_MODID, "fluid_tank_full");

    private HbmCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(HBM_MODID);
    }

    private static Item findTankItem() {
        if (!isLoaded()) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(TANK_ID);
        return item == null || item == Items.AIR ? null : item;
    }

    /**
     * The HBM fluid tank stack (old {@code fluid_tank_full:1101}) shown as the
     * input of the freeze conversion recipe; empty when HBM is not installed.
     */
    public static ItemStack getAnthraceneTankStack() {
        Item item = findTankItem();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Whether the stack is the HBM fluid tank that freezes into anthracene. */
    public static boolean isAnthraceneTank(ItemStack stack) {
        Item item = findTankItem();
        return item != null && !stack.isEmpty() && stack.is(item);
    }
}
