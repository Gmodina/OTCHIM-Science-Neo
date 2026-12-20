package com.OTCHIM.otchim_science.mana;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Reloads the biome mana table with the full (modded) biome registry when a
 * server starts. The 1.12.2 mod did the same in FMLServerStartingEvent.
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ManaConfigEvents {

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        ManaManager.reload(event.getServer().registryAccess().registryOrThrow(Registries.BIOME));
    }

    private ManaConfigEvents() {
    }
}