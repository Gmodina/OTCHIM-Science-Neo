package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound registry. Ported from 1.12.2 {@code ModSounds} (6 sounds).
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, OtchimScience.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_GUN_FIRE = register("beam_gun_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_HIT_ENTITY = register("beam_hit_entity");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_HIT_BLOCK = register("beam_hit_block");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_MELT = register("beam_melt");
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPLODE = register("implode");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRAVITY_WELL = register("gravity_well");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, name)));
    }

    private ModSounds() {
    }
}
