package com.OTCHIM.otchim_science.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Port of 1.12.2 {@code util/ItemIdentityManager}: global state of hidden item
 * types (synced from the server via {@code PacketSyncUnknownItems}). Items in
 * this set are displayed as "Unknown Item".
 */
public final class ItemIdentityManager {

    public static final String UNKNOWN_NAME = "§d§oНеизвестный предмет";

    /** Hidden type ids in the form "modid:item_name". */
    private static final Set<String> HIDDEN_TYPES = Collections.synchronizedSet(new HashSet<>());

    private ItemIdentityManager() {
    }

    /** Replaces the whole set (called on sync from the server). */
    public static void setHiddenTypes(Collection<String> types) {
        synchronized (HIDDEN_TYPES) {
            HIDDEN_TYPES.clear();
            HIDDEN_TYPES.addAll(types);
        }
    }

    /** Whether the item type is globally hidden. */
    public static boolean isUnknownType(Item item) {
        if (HIDDEN_TYPES.isEmpty() || item == null) {
            return false;
        }
        ResourceLocation rl = BuiltInRegistries.ITEM.getKey(item);
        return rl != null && HIDDEN_TYPES.contains(rl.toString());
    }

    public static boolean isUnknownType(ResourceLocation rl) {
        return rl != null && !HIDDEN_TYPES.isEmpty() && HIDDEN_TYPES.contains(rl.toString());
    }
}
