package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Fluids of the mod. 1.12.2 {@code FluidTar} / {@code FluidAnthracene} are
 * ported as NeoForge {@link FluidType} + {@link BaseFlowingFluid}.
 *
 * <p>IDs preserved from 1.12.2: {@code charcoal_tar} (source) + {@code flowing_charcoal_tar},
 * {@code liquid_anthracene} (source) + {@code flowing_liquid_anthracene}.</p>
 */
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, OtchimScience.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, OtchimScience.MODID);

    // ---- FluidTypes (1.12.2: FluidTar / FluidAnthracene properties) ----

    /** 1.12.2 FluidTar: density 1200, viscosity 10000, temperature 2000, luminosity 0. */
    public static final DeferredHolder<FluidType, FluidType> CHARCOAL_TAR_TYPE =
            FLUID_TYPES.register("charcoal_tar", () -> new FluidType(FluidType.Properties.create()
                    .density(1200)
                    .viscosity(10000)
                    .temperature(2000)
                    .lightLevel(0)
                    .canConvertToSource(true)));

    /** 1.12.2 FluidAnthracene: density 800, viscosity 100, temperature 300, luminosity 0. */
    public static final DeferredHolder<FluidType, FluidType> LIQUID_ANTHRACENE_TYPE =
            FLUID_TYPES.register("liquid_anthracene", () -> new FluidType(FluidType.Properties.create()
                    .density(800)
                    .viscosity(100)
                    .temperature(300)
                    .lightLevel(0)
                    .canConvertToSource(true)));

    // ---- Fluids (source + flowing) ----

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CHARCOAL_TAR =
            FLUIDS.register("charcoal_tar", () -> new BaseFlowingFluid.Source(charcoalTarProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CHARCOAL_TAR =
            FLUIDS.register("flowing_charcoal_tar", () -> new BaseFlowingFluid.Flowing(charcoalTarProperties()));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIQUID_ANTHRACENE =
            FLUIDS.register("liquid_anthracene", () -> new BaseFlowingFluid.Source(liquidAnthraceneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIQUID_ANTHRACENE =
            FLUIDS.register("flowing_liquid_anthracene", () -> new BaseFlowingFluid.Flowing(liquidAnthraceneProperties()));

    private static BaseFlowingFluid.Properties charcoalTarProperties() {
        return new BaseFlowingFluid.Properties(CHARCOAL_TAR_TYPE, CHARCOAL_TAR, FLOWING_CHARCOAL_TAR)
                .bucket(ModItems.CHARCOAL_TAR_BUCKET)
                .block(ModBlocks.CHARCOAL_TAR)
                // 1.12.2 BlockTar#tickRate = 40 (viscous, slow spreading)
                .tickRate(40)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties liquidAnthraceneProperties() {
        return new BaseFlowingFluid.Properties(LIQUID_ANTHRACENE_TYPE, LIQUID_ANTHRACENE, FLOWING_LIQUID_ANTHRACENE)
                .bucket(ModItems.LIQUID_ANTHRACENE_BUCKET)
                .block(ModBlocks.LIQUID_ANTHRACENE)
                // 1.12.2 BlockAnthracene#tickRate = 2 (very fast spreading)
                .tickRate(2)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .explosionResistance(100.0F);
    }

    private ModFluids() {
    }
}
