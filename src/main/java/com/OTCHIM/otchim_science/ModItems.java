package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.items.ItemChaosium;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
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

    // ---- Stage 3 fluid buckets ----
    public static final DeferredItem<BucketItem> CHARCOAL_TAR_BUCKET = ITEMS.register("charcoal_tar_bucket",
            () -> new BucketItem(ModFluids.CHARCOAL_TAR.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> LIQUID_ANTHRACENE_BUCKET = ITEMS.register("liquid_anthracene_bucket",
            () -> new BucketItem(ModFluids.LIQUID_ANTHRACENE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    // ---- Stage 3 wires / mana network block items ----
    public static final DeferredItem<BlockItem> SYLVARIUM_WIRE =
            ITEMS.registerSimpleBlockItem("sylvarium_wire", ModBlocks.SYLVARIUM_WIRE);
    public static final DeferredItem<BlockItem> CREATIVE_WIRE =
            ITEMS.registerSimpleBlockItem("creative_wire", ModBlocks.CREATIVE_WIRE);
    public static final DeferredItem<BlockItem> CREATIVE_MANA_SOURCE =
            ITEMS.registerSimpleBlockItem("creative_mana_source", ModBlocks.CREATIVE_MANA_SOURCE);
    public static final DeferredItem<BlockItem> MANA_RECEIVER =
            ITEMS.registerSimpleBlockItem("mana_receiver", ModBlocks.MANA_RECEIVER);

    // ---- Stage 3 machines block items ----
    public static final DeferredItem<BlockItem> COOLER =
            ITEMS.registerSimpleBlockItem("cooler", ModBlocks.COOLER);
    public static final DeferredItem<BlockItem> MANA_INFUSER =
            ITEMS.registerSimpleBlockItem("mana_infuser", ModBlocks.MANA_INFUSER);
    public static final DeferredItem<BlockItem> MANA_TEMPERER =
            ITEMS.registerSimpleBlockItem("mana_temperer", ModBlocks.MANA_TEMPERER);

    // ---- Stage 3 multiblock extractor + chaos node ----
    public static final DeferredItem<BlockItem> LIVING_STEEL =
            ITEMS.registerSimpleBlockItem("living_steel_block", ModBlocks.LIVING_STEEL);
    public static final DeferredItem<BlockItem> SYLVARIUM_TUBES =
            ITEMS.registerSimpleBlockItem("sylvarium_tubes", ModBlocks.SYLVARIUM_TUBES);
    public static final DeferredItem<BlockItem> EXTRACTOR_CORE =
            ITEMS.registerSimpleBlockItem("extractor_core", ModBlocks.EXTRACTOR_CORE);
    public static final DeferredItem<BlockItem> CHAOS_NODE =
            ITEMS.registerSimpleBlockItem("chaos_node", ModBlocks.CHAOS_NODE);

    /** Port of 1.12.2 {@code ItemChaosium} (id {@code chaosium_shard}, stack size 16). */
    public static final DeferredItem<ItemChaosium> CHAOSIUM_SHARD = ITEMS.register("chaosium_shard",
            () -> new ItemChaosium(new Item.Properties().stacksTo(16)));

    private ModItems() {
    }
}
