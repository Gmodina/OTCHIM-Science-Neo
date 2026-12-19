package com.OTCHIM.otchim_science;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

/**
 * Main mod entry point for OTCHIM Science on NeoForge 1.21.1.
 * Ported from Cleanroom 1.12.2 (old project: D:\OTCHIM_SIENCE).
 */
@Mod(OtchimScience.MODID)
public class OtchimScience {
    public static final String MODID = Reference.MODID;
    public static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Ore ids whitelisted by the desert ore filter (Stage 2).
     * Kept from the 1.12.2 main class.
     */
    public static final String[] DESERT_ORE_IDS = {
            "minecraft:coal_ore",
            "minecraft:iron_ore",
            "otchim_science:mana_ore"
    };

    public OtchimScience(IEventBus modEventBus, ModContainer modContainer) {
        // Stage 1: registry scaffolds only. Content is added stage by stage.
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModMobEffects.MOB_EFFECTS.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModBiomeSources.BIOME_SOURCES.register(modEventBus);
        ModBiomeModifiers.BIOME_MODIFIERS.register(modEventBus);
        ModBiomeModifiers.BIOME_MODIFIER_SERIALIZERS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        LOGGER.info("OTCHIM Science {} initializing on NeoForge 1.21.1", Reference.VERSION);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Stage 6: brewing recipes, network-independent setup, etc.
        // (Kept as the future home for FMLCommonSetupEvent work that is not registry related.)
    }
}