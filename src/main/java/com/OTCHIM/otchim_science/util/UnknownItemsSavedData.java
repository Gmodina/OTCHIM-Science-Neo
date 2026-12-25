package com.OTCHIM.otchim_science.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Port of 1.12.2 {@code util/UnknownItemsSavedData}: persistent storage of the
 * hidden item types (world saved data {@code otchim_unknown_items}).
 */
public class UnknownItemsSavedData extends SavedData {
    private static final String NAME = "otchim_unknown_items";
    private static final SavedData.Factory<UnknownItemsSavedData> FACTORY =
            new SavedData.Factory<>(UnknownItemsSavedData::new, UnknownItemsSavedData::load);

    private final Set<String> hiddenItems = new HashSet<>();

    public UnknownItemsSavedData() {
    }

    /** Gets (or creates) the data stored with the overworld's data storage. */
    public static UnknownItemsSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public static UnknownItemsSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        UnknownItemsSavedData data = new UnknownItemsSavedData();
        ListTag list = tag.getList("hidden", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            data.hiddenItems.add(list.getString(i));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (String s : hiddenItems) {
            list.add(StringTag.valueOf(s));
        }
        tag.put("hidden", list);
        return tag;
    }

    public boolean hide(String itemId) {
        if (hiddenItems.add(itemId)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean reveal(String itemId) {
        if (hiddenItems.remove(itemId)) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean isHidden(String itemId) {
        return hiddenItems.contains(itemId);
    }

    public Set<String> getAll() {
        return Collections.unmodifiableSet(new HashSet<>(hiddenItems));
    }
}
