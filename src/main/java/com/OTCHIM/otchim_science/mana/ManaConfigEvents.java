package com.OTCHIM.otchim_science.mana;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.multiblock.ExtractorRegistry;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Reloads the biome mana table with the full (modded) biome registry when a
 * server starts. The 1.12.2 mod did the same in FMLServerStartingEvent.
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ManaConfigEvents {

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        ManaManager.reload(event.getServer().registryAccess().registryOrThrow(Registries.BIOME));
        // Static registries must not leak between world sessions.
        ManaManager.clearBonusProviders();
        ExtractorRegistry.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ManaManager.clearBonusProviders();
        ExtractorRegistry.clear();
    }

    private ManaConfigEvents() {
    }
}