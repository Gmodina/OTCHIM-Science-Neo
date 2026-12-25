package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.entity.EntityFluidTankItem;
import com.OTCHIM.otchim_science.entity.EntityGravitoniumFallingBlock;
import com.OTCHIM.otchim_science.entity.EntityGravitoniumItem;
import com.OTCHIM.otchim_science.entity.EntityGravityPendantItem;
import com.OTCHIM.otchim_science.entity.EntityHotItem;
import com.OTCHIM.otchim_science.entity.EntityLuminiumItem;
import com.OTCHIM.otchim_science.entity.EntityScatteredBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Entity type registry. Port of 1.12.2 {@code ModEntity}
 * (tracking range / update frequency preserved).
 * {@code fluid_tank_item} (HBM integration) is deferred to Stage 9.
 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, OtchimScience.MODID);

    /** 1.12.2: tracking 64, update 20. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityGravitoniumItem>> GRAVITONIUM_ITEM =
            ENTITY_TYPES.register("gravitonium_item", () -> EntityType.Builder
                    .<EntityGravitoniumItem>of(EntityGravitoniumItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("gravitonium_item"));

    /** 1.12.2: tracking 64, update 10. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityLuminiumItem>> LUMINIUM_ITEM =
            ENTITY_TYPES.register("luminium_item", () -> EntityType.Builder
                    .<EntityLuminiumItem>of(EntityLuminiumItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build("luminium_item"));

    /** 1.12.2: tracking 64, update 20. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityHotItem>> HOT_ITEM =
            ENTITY_TYPES.register("hot_item", () -> EntityType.Builder
                    .<EntityHotItem>of(EntityHotItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("hot_item"));

    /** 1.12.2: tracking 64, update 1. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityGravityPendantItem>> GRAVITY_PENDANT_ITEM =
            ENTITY_TYPES.register("gravity_pendant_item", () -> EntityType.Builder
                    .<EntityGravityPendantItem>of(EntityGravityPendantItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("gravity_pendant_item"));

    /** 1.12.2: tracking 160, update 20. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityGravitoniumFallingBlock>> GRAVITONIUM_FALLING_BLOCK =
            ENTITY_TYPES.register("gravitonium_falling_block", () -> EntityType.Builder
                    .<EntityGravitoniumFallingBlock>of(EntityGravitoniumFallingBlock::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(160)
                    .updateInterval(20)
                    .build("gravitonium_falling_block"));

    /** Block launched by the Gravitonium Boots landing shockwave (vanilla falling block size/tracking). */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityScatteredBlock>> SCATTERED_BLOCK =
            ENTITY_TYPES.register("scattered_block", () -> EntityType.Builder
                    .<EntityScatteredBlock>of(EntityScatteredBlock::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(160)
                    .updateInterval(20)
                    .build("scattered_block"));

    /** HBM fluid tank item entity (1.12.2: tracking 64, update 20); only spawned when HBM is installed. */
    public static final DeferredHolder<EntityType<?>, EntityType<EntityFluidTankItem>> FLUID_TANK_ITEM =
            ENTITY_TYPES.register("fluid_tank_item", () -> EntityType.Builder
                    .<EntityFluidTankItem>of(EntityFluidTankItem::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("fluid_tank_item"));

    private ModEntities() {
    }
}
