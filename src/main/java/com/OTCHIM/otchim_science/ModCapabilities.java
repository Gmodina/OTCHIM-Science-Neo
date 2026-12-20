package com.OTCHIM.otchim_science;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Block entity capabilities (NeoForge 1.21.1): energy and item handlers.
 */
public final class ModCapabilities {

    public static void register(RegisterCapabilitiesEvent event) {
        // Cooler: energy input + item handler proxied to the adjacent infuser
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.COOLER.get(),
                (be, side) -> be.getEnergyStorage(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.COOLER.get(),
                (be, side) -> be.getItemHandler(side));

        // Mana Infuser: side-aware item handler (input from top/sides, output from bottom)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MANA_INFUSER.get(),
                (be, side) -> be.getItemHandler(side));

        // Mana Temperer: receive-only energy + inventory
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.MANA_TEMPERER.get(),
                (be, side) -> be.getEnergyStorage(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.MANA_TEMPERER.get(),
                (be, side) -> be.getInventory());

        // Extractor core: insert-only TNT fuel handler (extraction forbidden)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.EXTRACTOR_CORE.get(),
                (be, side) -> be.getFuelInputHandler());
        // Extractor casing/tubes: proxy the core's fuel handler while the structure is valid
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.EXTRACTOR_PORT.get(),
                (be, side) -> be.getItemHandler(side));

        // Lead Case: single-slot chaosium shard container stored in a data component
        event.registerItem(Capabilities.ItemHandler.ITEM,
                (stack, ctx) -> com.OTCHIM.otchim_science.items.ItemLeadCase.getHandler(stack),
                ModItems.LEAD_CASE.get());
    }

    private ModCapabilities() {
    }
}