package com.OTCHIM.otchim_science;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Biome source codec registry scaffold. The custom desert-archipelago biome
 * source is ported in Stage 2.
 *
 * Note: in 1.21.1 {@code Registries.BIOME_SOURCE} holds {@link MapCodec}s,
 * not {@code Codec}s.
 */
public final class ModBiomeSources {
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, OtchimScience.MODID);

    private ModBiomeSources() {
    }
}