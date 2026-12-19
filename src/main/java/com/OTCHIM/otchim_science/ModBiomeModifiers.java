package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.world.ManaOreBiomeModifier;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Biome modifier registry + serializers.
 * JSON biome modifiers live in data/otchim_science/neoforge/biome_modifier/.
 */
public final class ModBiomeModifiers {
    public static final DeferredRegister<BiomeModifier> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, OtchimScience.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, OtchimScience.MODID);

    /**
     * Serializer for {@code otchim_science:mana_ore} biome modifier: adds the
     * mana ore placed feature to configured biomes except desert.
     */
    public static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<ManaOreBiomeModifier>> MANA_ORE_MODIFIER =
            BIOME_MODIFIER_SERIALIZERS.register("mana_ore", () -> ManaOreBiomeModifier.CODEC);

    private ModBiomeModifiers() {
    }
}
