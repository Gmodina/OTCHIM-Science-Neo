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
    public static final ResourceKey<DamageType> CHRONO_DECAY = create("chrono_decay");

    /**
     * Port of 1.12.2 {@code ItemBeamGun.MELTDOWN}: beam gun overheat execution.
     * Bypasses armor, potion effects, enchantments and invulnerability (see the tag JSONs).
     */
    public static final ResourceKey<DamageType> BEAMGUN_MELTDOWN = create("beamgun_meltdown");

    /**
     * Port of 1.12.2 {@code EntityLuminiumItem.IMPLOSION}: damage dealt by a
     * luminium implosion. Bypasses armor, potion effects, enchantments and invulnerability.
     */
    public static final ResourceKey<DamageType> LUMINIUM_IMPLOSION = create("luminium_implosion");

    private static ResourceKey<DamageType> create(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE,
                ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, name));
    }

    private ModDamageTypes() {
    }
}
