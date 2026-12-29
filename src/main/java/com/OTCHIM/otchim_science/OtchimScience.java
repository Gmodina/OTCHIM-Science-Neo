package com.OTCHIM.otchim_science;

import com.mojang.logging.LogUtils;
import com.OTCHIM.otchim_science.config.InfuserConfig;
import com.OTCHIM.otchim_science.mana.ManaManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.nio.file.Path;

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

    /** 1.12.2 config file names (format preserved). */
    public static final String MANA_CONFIG_FILE = "otchim_science_mana_config.cfg";

    public OtchimScience(IEventBus modEventBus, ModContainer modContainer) {
        // Registries
        ModBlocks.BLOCKS.register(modEventBus);
        // Armor materials must be registered before items that reference them
        ModMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModDataComponents.COMPONENTS.register(modEventBus);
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

        // NeoForge capabilities (energy / item handlers)
        modEventBus.addListener(ModCapabilities::register);

        // Research Journal built-in entries (2.5.0)
        com.OTCHIM.otchim_science.journal.JournalBuiltinEntries.register();

        modEventBus.addListener(this::commonSetup);

        LOGGER.info("OTCHIM Science {} initializing on NeoForge 1.21.1", Reference.VERSION);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Path configDir = FMLPaths.CONFIGDIR.get();

            // Global biome mana config (format preserved from 1.12.2).
            // Values are filled from the real biome registry on server start
            // (see ManaConfigEvents) because biome tags are not bound yet here.
            ManaManager.init(configDir.resolve(MANA_CONFIG_FILE));

            // Mana Infuser recipes config (.cfg format preserved)
            InfuserConfig.init(configDir);
        });
    }
}