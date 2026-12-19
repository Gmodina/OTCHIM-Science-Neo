package com.OTCHIM.otchim_science.world;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * 1.21.1 instantiates biome sources from JSON/world preset without the world
 * seed. {@code ServerAboutToStartEvent} fires before levels and spawn chunks
 * are created (see DedicatedServer.initServer -> handleServerAboutToStart ->
 * loadLevel), so this is the safe point to inject the seed.
 *
 * <p>Client-side biome lookups go through chunk data, not the synced biome
 * source, so the server-side injection is sufficient for gameplay.</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class WorldSeedHandler {
    private WorldSeedHandler() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        long seed = event.getServer().getWorldData().worldGenOptions().seed();
        LevelStem overworld = event.getServer().registryAccess()
                .registryOrThrow(Registries.LEVEL_STEM)
                .get(LevelStem.OVERWORLD);
        if (overworld != null && overworld.generator().getBiomeSource() instanceof BiomeSourceOtchim source) {
            source.setSeed(seed);
            OtchimScience.LOGGER.info("[OTCHIM] Archipelago biome source seed set to {}", seed);
        }
    }
}
