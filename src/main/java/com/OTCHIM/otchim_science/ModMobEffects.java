package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mob effect registry scaffold. Chaos Vision effect is ported in Stage 6.
 */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, OtchimScience.MODID);

    private ModMobEffects() {
    }
}