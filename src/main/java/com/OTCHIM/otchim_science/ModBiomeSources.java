package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.world.BiomeSourceOtchim;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Biome source codecs. In 1.21.1 {@code Registries.BIOME_SOURCE} holds
 * {@link MapCodec}s, not {@code Codec}s.
 */
public final class ModBiomeSources {
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, OtchimScience.MODID);

    /**
     * Custom desert-archipelago biome source (port of BiomeProviderOtchim).
     * Referenced from data/minecraft/worldgen/world_preset/normal.json.
     */
    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<BiomeSourceOtchim>> OTCHIM_ARCHIPELAGO =
            BIOME_SOURCES.register("otchim_archipelago", () -> BiomeSourceOtchim.CODEC);

    private ModBiomeSources() {
    }
}
