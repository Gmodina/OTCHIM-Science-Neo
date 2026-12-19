package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound registry scaffold. Actual sounds are added in Stage 3.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, OtchimScience.MODID);

    private ModSounds() {
    }
}