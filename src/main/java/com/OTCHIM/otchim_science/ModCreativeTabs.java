package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mod creative tab. Replaces the 1.12.2 {@code ModCreativeTabs.SCIENCE_TAB}.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OtchimScience.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SCIENCE_TAB =
            CREATIVE_MODE_TABS.register("otchim_science", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.otchim_science"))
                    .icon(() -> new ItemStack(ModItems.ARCANIUM_INGOT.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ARCANIUM_INGOT.get());
                        output.accept(ModItems.MANA_ORE.get());
                        output.accept(ModItems.GRAVITONIUM_BLOCK.get());
                        output.accept(ModItems.GRAVITONIUM_ROD.get());
                        output.accept(ModItems.CHARCOAL_TAR_BUCKET.get());
                        output.accept(ModItems.LIQUID_ANTHRACENE_BUCKET.get());
                        output.accept(ModItems.SYLVARIUM_WIRE.get());
                        output.accept(ModItems.COOLER.get());
                        output.accept(ModItems.MANA_INFUSER.get());
                        output.accept(ModItems.MANA_TEMPERER.get());
                        output.accept(ModItems.LIVING_STEEL.get());
                        output.accept(ModItems.SYLVARIUM_TUBES.get());
                        output.accept(ModItems.EXTRACTOR_CORE.get());
                        output.accept(ModItems.CHAOS_NODE.get());
                        output.accept(ModItems.CHAOSIUM_SHARD.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
