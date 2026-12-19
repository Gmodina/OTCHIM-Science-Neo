package com.OTCHIM.otchim_science;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Biome modifier + serializer registry scaffold. The mana ore modifier and the
 * desert ore removal modifier are ported in Stage 2.
 */
public final class ModBiomeModifiers {
    public static final DeferredRegister<BiomeModifier> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, OtchimScience.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, OtchimScience.MODID);

    private ModBiomeModifiers() {
    }
}