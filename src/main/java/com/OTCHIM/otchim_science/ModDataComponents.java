package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.items.LeadCaseContent;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mod data components (1.21.1 replacement for 1.12.2 item metadata / NBT).
 */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, OtchimScience.MODID);

    /** Mana flux stored in a Mana Crystal (replaces 1.12.2 item metadata). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MANA_FLUX =
            COMPONENTS.registerComponentType("mana_flux", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Whether a Sylvarium Ingot is coated with an Ag3Kh film (replaces 1.12.2 metadata 1). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> SYLVARIUM_COATED =
            COMPONENTS.registerComponentType("sylvarium_coated", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /** Contents of a Lead Case (a single chaosium shard). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LeadCaseContent>> LEAD_CASE_CONTENT =
            COMPONENTS.registerComponentType("lead_case_content", builder -> builder
                    .persistent(LeadCaseContent.CODEC)
                    .networkSynchronized(LeadCaseContent.STREAM_CODEC));

    /** Mana saturation stored in a Chaosium Shard (0..10000). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHAOSIUM_SATURATION =
            COMPONENTS.registerComponentType("chaosium_saturation", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {
    }
}
