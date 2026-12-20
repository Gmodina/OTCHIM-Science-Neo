package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.items.ItemAetherCarbon;
import com.OTCHIM.otchim_science.items.ItemAnthracene;
import com.OTCHIM.otchim_science.items.ItemArcanium;
import com.OTCHIM.otchim_science.items.ItemBeamAmmo;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import com.OTCHIM.otchim_science.items.ItemEtherometer;
import com.OTCHIM.otchim_science.items.ItemLeadCase;
import com.OTCHIM.otchim_science.items.ItemLivingSteel;
import com.OTCHIM.otchim_science.items.ItemLuminiumBullet;
import com.OTCHIM.otchim_science.items.ItemManaBattery;
import com.OTCHIM.otchim_science.items.ItemManaCrystal;
import com.OTCHIM.otchim_science.items.ItemPendantCase;
import com.OTCHIM.otchim_science.items.ItemSylvariumIngot;
import com.OTCHIM.otchim_science.items.ItemUnknown;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry. Stage 3 block items + Stage 4 items.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OtchimScience.MODID);

    // ---- Stage 4: simple items ----
    public static final DeferredItem<ItemArcanium> ARCANIUM_INGOT = ITEMS.register("arcanium_ingot",
            () -> new ItemArcanium(new Item.Properties()));
    public static final DeferredItem<ItemEtherometer> ETHEROMETER = ITEMS.register("etherometer",
            () -> new ItemEtherometer(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ItemAnthracene> ANTHRACENE = ITEMS.register("anthracene",
            () -> new ItemAnthracene(new Item.Properties()));
    public static final DeferredItem<ItemAetherCarbon> AETHER_CARBON = ITEMS.register("aether_carbon",
            () -> new ItemAetherCarbon(new Item.Properties()));
    public static final DeferredItem<ItemLivingSteel> LIVING_STEEL_INGOT = ITEMS.register("living_steel_ingot",
            () -> new ItemLivingSteel(new Item.Properties()));
    public static final DeferredItem<ItemSylvariumIngot> SYLVARIUM_INGOT = ITEMS.register("sylvarium_ingot",
            () -> new ItemSylvariumIngot(new Item.Properties()));
    public static final DeferredItem<ItemBeamAmmo> BEAM_AMMO = ITEMS.register("beam_ammo",
            () -> new ItemBeamAmmo(new Item.Properties()));
    public static final DeferredItem<ItemLuminiumBullet> LUMINIUM_BULLET = ITEMS.register("luminium_bullet",
            () -> new ItemLuminiumBullet(new Item.Properties()));
    public static final DeferredItem<ItemPendantCase> PENDANT_CASE = ITEMS.register("pendant_case",
            () -> new ItemPendantCase(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ItemManaCrystal> MANA_CRYSTAL = ITEMS.register("mana_crystal",
            () -> new ItemManaCrystal(new Item.Properties()));
    public static final DeferredItem<ItemManaBattery> SMALL_MANA_BATTERY = ITEMS.register("small_mana_battery",
            () -> new ItemManaBattery(new Item.Properties().stacksTo(1), ItemManaBattery.Tier.SMALL));
    public static final DeferredItem<ItemManaBattery> MEDIUM_MANA_BATTERY = ITEMS.register("medium_mana_battery",
            () -> new ItemManaBattery(new Item.Properties().stacksTo(1), ItemManaBattery.Tier.MEDIUM));
    public static final DeferredItem<ItemManaBattery> LARGE_MANA_BATTERY = ITEMS.register("large_mana_battery",
            () -> new ItemManaBattery(new Item.Properties().stacksTo(1), ItemManaBattery.Tier.LARGE));
    public static final DeferredItem<ItemLeadCase> LEAD_CASE = ITEMS.register("lead_case",
            () -> new ItemLeadCase(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ItemUnknown> UNKNOWN_ITEM = ITEMS.register("unknown_item",
            () -> new ItemUnknown(new Item.Properties()));

    /** Port of 1.12.2 {@code ItemChaosium} (id {@code chaosium_shard}, stack size 16). */
    public static final DeferredItem<ItemChaosium> CHAOSIUM_SHARD = ITEMS.register("chaosium_shard",
            () -> new ItemChaosium(new Item.Properties().stacksTo(16)));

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

    private ModItems() {
    }
}
