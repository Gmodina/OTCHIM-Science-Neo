package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.items.ItemManaCrystal;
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
                        // ---- Stage 4: items ----
                        output.accept(ModItems.BEAM_GUN.get());
                        output.accept(ModItems.ARCANIUM_INGOT.get());
                        output.accept(ModItems.ETHEROMETER.get());
                        output.accept(ModItems.ANTHRACENE.get());
                        output.accept(ModItems.AETHER_CARBON.get());
                        output.accept(ModItems.GRAVITONIUM_INGOT.get());
                        output.accept(ModItems.GRAVITONIUM_BOOTS.get());
                        output.accept(ModItems.LIVING_STEEL_INGOT.get());
                        output.accept(ModItems.SYLVARIUM_INGOT.get());
                        output.accept(ModItems.CHAOSIUM_SHARD.get());
                        output.accept(ModItems.BEAM_AMMO.get());
                        output.accept(ModItems.LUMINIUM_BULLET.get());
                        output.accept(ModItems.LUMINIUM.get());
                        output.accept(ModItems.PENDANT_CASE.get());
                        output.accept(ModItems.GRAVITY_PENDANT.get());
                        output.accept(ModItems.GRAVITY_WELL_AMULET.get());
                        output.accept(ModItems.SMALL_MANA_BATTERY.get());
                        output.accept(ModItems.MEDIUM_MANA_BATTERY.get());
                        output.accept(ModItems.LARGE_MANA_BATTERY.get());
                        output.accept(ModItems.LEAD_CASE.get());
                        output.accept(ModItems.RESEARCH_JOURNAL.get());
                        // Mana crystals: three variants (min / mid / max flux)
                        output.accept(ItemManaCrystal.createCrystal(ItemManaCrystal.MIN_FLUX));
                        output.accept(ItemManaCrystal.createCrystal((ItemManaCrystal.MIN_FLUX + ItemManaCrystal.MAX_FLUX) / 2));
                        output.accept(ItemManaCrystal.createCrystal(ItemManaCrystal.MAX_FLUX));

                        // ---- Stage 3: blocks ----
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
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
