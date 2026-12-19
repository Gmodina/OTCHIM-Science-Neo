package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Entity type registry scaffold. Actual entity types are added in Stage 4.
 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, OtchimScience.MODID);

    private ModEntities() {
    }
}