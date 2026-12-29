package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mob effect registry. Port of 1.12.2 {@code potions/PotionChaosVision}
 * (registry id {@code chaos_vision}, purple 0x8A2BE2, beneficial).
 */
public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, OtchimScience.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> CHAOS_VISION = MOB_EFFECTS.register(
            "chaos_vision", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x8A2BE2) {});

    /** New mechanic (2.2.0): Time Freeze — fully immobilizes the player while active. */
    public static final DeferredHolder<MobEffect, MobEffect> TIME_FREEZE = MOB_EFFECTS.register(
            "time_freeze", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x66D9FF) {});

    private ModMobEffects() {
    }
}