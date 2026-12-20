package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;

/**
 * Damage type keys. The actual types are data-driven JSON files under
 * {@code data/otchim_science/damage_type/}.
 */
public final class ModDamageTypes {
    /** Port of 1.12.2 {@code ItemChaosium.CHRONO_DECAY} (bypasses armor via the vanilla tag). */
    public static final ResourceKey<DamageType> CHRONO_DECAY = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "chrono_decay"));

    private ModDamageTypes() {
    }
}
