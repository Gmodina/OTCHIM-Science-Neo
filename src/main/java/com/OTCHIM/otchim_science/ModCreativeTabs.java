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
                        // Stage 1: stub icon item only. Real content is added in Stages 3-4.
                        output.accept(ModItems.ARCANIUM_INGOT.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}