package com.OTCHIM.otchim_science;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry scaffold. Actual items are added in Stage 4.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OtchimScience.MODID);

    /**
     * Temporary stub so the creative tab has an icon and the item pipeline is
     * validated early. Replaced by the real {@code ItemArcanium} in Stage 4
     * (same registry id: {@code otchim_science:arcanium_ingot}).
     */
    public static final DeferredItem<Item> ARCANIUM_INGOT = ITEMS.registerSimpleItem("arcanium_ingot");

    /**
     * Block item for the mana ore stub (Stage 2 worldgen validation).
     */
    public static final DeferredItem<net.minecraft.world.item.BlockItem> MANA_ORE =
            ITEMS.registerSimpleBlockItem("mana_ore", ModBlocks.MANA_ORE);

    private ModItems() {
    }
}