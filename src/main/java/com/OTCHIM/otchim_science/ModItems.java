package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.items.ItemAetherCarbon;
import com.OTCHIM.otchim_science.items.ItemAnthracene;
import com.OTCHIM.otchim_science.items.ItemArcanium;
import com.OTCHIM.otchim_science.items.ItemBeamAmmo;
import com.OTCHIM.otchim_science.items.ItemBeamGun;
import com.OTCHIM.otchim_science.items.ItemBlockGravitonium;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import com.OTCHIM.otchim_science.items.ItemEtherometer;
import com.OTCHIM.otchim_science.items.ItemGravitonium;
import com.OTCHIM.otchim_science.items.ItemGravitoniumBoots;
import com.OTCHIM.otchim_science.items.ItemGravityPendant;
import com.OTCHIM.otchim_science.items.ItemGravityWellAmulet;
import com.OTCHIM.otchim_science.items.ItemLeadCase;
import com.OTCHIM.otchim_science.items.ItemLivingSteel;
import com.OTCHIM.otchim_science.items.ItemLuminium;
import com.OTCHIM.otchim_science.items.ItemLuminiumBullet;
import com.OTCHIM.otchim_science.items.ItemManaBattery;
import com.OTCHIM.otchim_science.items.ItemManaCrystal;
import com.OTCHIM.otchim_science.items.ItemPendantCase;
import com.OTCHIM.otchim_science.items.ItemResearchJournal;
import com.OTCHIM.otchim_science.items.ItemSylvariumIngot;
import com.OTCHIM.otchim_science.items.ItemUnknown;
import net.minecraft.world.item.ArmorItem;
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
    /** New mechanic (2.5.0): Research Journal — opens the per-player journal UI. */
    public static final DeferredItem<ItemResearchJournal> RESEARCH_JOURNAL = ITEMS.register("research_journal",
            () -> new ItemResearchJournal(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ItemUnknown> UNKNOWN_ITEM = ITEMS.register("unknown_item",
            () -> new ItemUnknown(new Item.Properties()));

    /** Port of 1.12.2 {@code ItemChaosium} (id {@code chaosium_shard}, stack size 16). */
    public static final DeferredItem<ItemChaosium> CHAOSIUM_SHARD = ITEMS.register("chaosium_shard",
            () -> new ItemChaosium(new Item.Properties().stacksTo(16)));

    // ---- Stage 4, batch 2: items with custom entities / behaviour ----

    /** Port of 1.12.2 {@code ItemBeamGun} (id {@code beamgun}, 560 durability). */
    public static final DeferredItem<ItemBeamGun> BEAM_GUN = ITEMS.register("beamgun",
            () -> new ItemBeamGun(new Item.Properties().stacksTo(1).durability(560)));

    /** Port of 1.12.2 {@code ItemGravitonium} (id {@code gravitonium_ingot}, stack size 1). */
    public static final DeferredItem<ItemGravitonium> GRAVITONIUM_INGOT = ITEMS.register("gravitonium_ingot",
            () -> new ItemGravitonium(new Item.Properties().stacksTo(1)));

    /** Port of 1.12.2 {@code ItemLuminium} (id {@code luminium}, stack size 64). */
    public static final DeferredItem<ItemLuminium> LUMINIUM = ITEMS.register("luminium",
            () -> new ItemLuminium(new Item.Properties().stacksTo(64)));

    /** Port of 1.12.2 {@code ItemGravitoniumBoots} (id {@code gravitonium_boots}, 2048 durability). */
    public static final DeferredItem<ItemGravitoniumBoots> GRAVITONIUM_BOOTS = ITEMS.register("gravitonium_boots",
            () -> new ItemGravitoniumBoots(ModMaterials.GRAVITONIUM, ArmorItem.Type.BOOTS,
                    new Item.Properties().durability(2048)));

    /** Port of 1.12.2 {@code ItemGravityPendant} (id {@code gravity_pendant}, Curios necklace). */
    public static final DeferredItem<ItemGravityPendant> GRAVITY_PENDANT = ITEMS.register("gravity_pendant",
            () -> new ItemGravityPendant(new Item.Properties().stacksTo(1)));

    /** Port of 1.12.2 {@code ItemGravityWellAmulet} (id {@code gravity_well_amulet}, Curios necklace). */
    public static final DeferredItem<ItemGravityWellAmulet> GRAVITY_WELL_AMULET = ITEMS.register("gravity_well_amulet",
            () -> new ItemGravityWellAmulet(new Item.Properties().stacksTo(1)));

    // ---- Stage 3 block items ----
    public static final DeferredItem<BlockItem> MANA_ORE =
            ITEMS.registerSimpleBlockItem("mana_ore", ModBlocks.MANA_ORE);
    /** Port of 1.12.2 {@code ItemBlockGravitonium}: dropped block becomes a heavy custom item entity. */
    public static final DeferredItem<ItemBlockGravitonium> GRAVITONIUM_BLOCK = ITEMS.register("gravitonium_block",
            () -> new ItemBlockGravitonium(ModBlocks.GRAVITONIUM_BLOCK.get(), new Item.Properties().stacksTo(64)));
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
