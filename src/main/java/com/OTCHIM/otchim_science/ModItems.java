package com.OTCHIM.otchim_science;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry. Actual items are added in Stage 4; block items are added
 * together with their blocks in Stage 3.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OtchimScience.MODID);

    /**
     * Temporary stub so the creative tab has an icon and the item pipeline is
     * validated early. Replaced by the real {@code ItemArcanium} in Stage 4
     * (same registry id: {@code otchim_science:arcanium_ingot}).
     */
    public static final DeferredItem<Item> ARCANIUM_INGOT = ITEMS.registerSimpleItem("arcanium_ingot");

    // ---- Stage 3 block items ----
    public static final DeferredItem<BlockItem> MANA_ORE =
            ITEMS.registerSimpleBlockItem("mana_ore", ModBlocks.MANA_ORE);
    public static final DeferredItem<BlockItem> GRAVITONIUM_BLOCK =
            ITEMS.registerSimpleBlockItem("gravitonium_block", ModBlocks.GRAVITONIUM_BLOCK);
    public static final DeferredItem<BlockItem> GRAVITONIUM_ROD =
            ITEMS.registerSimpleBlockItem("gravitonium_rod", ModBlocks.GRAVITONIUM_ROD);

    private ModItems() {
    }
}
