package com.OTCHIM.otchim_science.api;

import com.OTCHIM.otchim_science.network.PacketJournalToast;
import com.OTCHIM.otchim_science.network.PacketSyncJournal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Public API of the Research Journal (2.5.0).
 *
 * <p>The journal belongs to the player (one per player, not tied to a specific item;
 * the {@code research_journal} item only opens the UI). Entry definitions are
 * registered globally, while the unlocked entry ids are stored per player in the
 * player's persistent data.</p>
 *
 * <p>Usage examples:
 * <pre>{@code
 * // register an entry (e.g. during mod setup)
 * JournalAPI.registerEntry("mymod:first_steps", "Первые шаги", "# Заголовок\n\nТекст...");
 *
 * // unlock the entry for a player (auto-syncs to the client)
 * JournalAPI.unlockEntry(serverPlayer, ResourceLocation.parse("mymod:first_steps"));
 *
 * // check whether the player has an entry and react to it
 * if (JournalAPI.hasEntry(serverPlayer, "XXXXX")) {
 *     serverPlayer.addItem(new ItemStack(Items.DIRT, 3));
 * }
 * for (JournalEntry e : JournalAPI.getUnlockedEntries(serverPlayer)) {
 *     // ...
 * }
 * }</pre>
 */
public final class JournalAPI {
    private static final Map<ResourceLocation, JournalEntry> ENTRIES = new LinkedHashMap<>();
    private static final String TAG_ENTRIES = "OtchimJournalEntries";
    private static final String TAG_INITIALIZED = "OtchimJournalInitialized";

    private JournalAPI() {
    }

    // ------------------------------------------------------------------ entry registry

    /** Registers (or replaces) a journal entry definition. Returns the stored entry. */
    public static synchronized JournalEntry registerEntry(ResourceLocation id, String title, String body) {
        JournalEntry entry = new JournalEntry(id, title == null ? "" : title, body == null ? "" : body);
        ENTRIES.put(id, entry);
        return entry;
    }

    /** Convenience overload accepting a string id, e.g. {@code "otchim_science:first_page"}. */
    public static JournalEntry registerEntry(String id, String title, String body) {
        return registerEntry(ResourceLocation.parse(id), title, body);
    }

    /** Returns the registered entry definition or {@code null}. */
    public static synchronized JournalEntry getEntry(ResourceLocation id) {
        return ENTRIES.get(id);
    }

    /** All registered entry definitions (unlocked or not), in registration order. */
    public static synchronized Collection<JournalEntry> getAllEntries() {
        return Collections.unmodifiableCollection(new ArrayList<>(ENTRIES.values()));
    }

    // ------------------------------------------------------------------ per-player journal

    /** Unlocked entry ids of the player, in unlock order. Works on both server and client. */
    public static List<ResourceLocation> getUnlockedEntryIds(Player player) {
        List<ResourceLocation> ids = new ArrayList<>();
        if (player == null) {
            return ids;
        }
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(TAG_ENTRIES, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id != null && !ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    /**
     * All entries unlocked by the player (full entries with title and body), in unlock order.
     * Ids without a registered definition are skipped.
     */
    public static List<JournalEntry> getUnlockedEntries(Player player) {
        List<JournalEntry> result = new ArrayList<>();
        for (ResourceLocation id : getUnlockedEntryIds(player)) {
            JournalEntry entry = getEntry(id);
            if (entry != null) {
                result.add(entry);
            }
        }
        return result;
    }

    /** Alias for {@link #getUnlockedEntries(Player)} — the list of all entries in the player's journal. */
    public static List<JournalEntry> getEntries(Player player) {
        return getUnlockedEntries(player);
    }

    /** Whether the player has unlocked the entry with the given id. */
    public static boolean hasEntry(Player player, ResourceLocation id) {
        return id != null && getUnlockedEntryIds(player).contains(id);
    }

    public static boolean hasEntry(Player player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && hasEntry(player, rl);
    }

    /** Whether the player has any unlocked entry with the exact given title. */
    public static boolean hasEntryWithTitle(Player player, String title) {
        if (title == null) {
            return false;
        }
        for (JournalEntry entry : getUnlockedEntries(player)) {
            if (title.equals(entry.title())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Unlocks an entry for the player. If the entry was not yet unlocked, it is appended
     * to the player's journal and, for a {@link ServerPlayer}, the client is re-synced.
     *
     * @return true if the entry was newly added, false if it was already present
     */
    public static boolean unlockEntry(ServerPlayer player, ResourceLocation id) {
        if (player == null || id == null) {
            return false;
        }
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(TAG_ENTRIES, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (id.toString().equals(list.getString(i))) {
                return false;
            }
        }
        list.add(StringTag.valueOf(id.toString()));
        data.put(TAG_ENTRIES, list);
        sync(player);
        // 2.6.0: notify the player about the new journal entry (toast + cartographer sound)
        JournalEntry entry = getEntry(id);
        PacketJournalToast.sendToPlayer(player, entry != null ? entry.title() : id.toString());
        return true;
    }

    public static boolean unlockEntry(ServerPlayer player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && unlockEntry(player, rl);
    }

    /** Removes an entry from the player's journal. Returns true if it was present. */
    public static boolean lockEntry(ServerPlayer player, ResourceLocation id) {
        if (player == null || id == null) {
            return false;
        }
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(TAG_ENTRIES, Tag.TAG_STRING);
        ListTag updated = new ListTag();
        boolean removed = false;
        for (int i = 0; i < list.size(); i++) {
            if (id.toString().equals(list.getString(i))) {
                removed = true;
            } else {
                updated.add(list.get(i).copy());
            }
        }
        if (removed) {
            data.put(TAG_ENTRIES, updated);
            sync(player);
        }
        return removed;
    }

    /** Removes all entries from the player's journal and re-syncs the client. */
    public static void clearEntries(ServerPlayer player) {
        if (player == null) {
            return;
        }
        player.getPersistentData().put(TAG_ENTRIES, new ListTag());
        sync(player);
    }

    /** Sends the full list of the player's unlocked entries to their client. */
    public static void sync(ServerPlayer player) {
        if (player != null) {
            PacketSyncJournal.sendToPlayer(player, getUnlockedEntries(player));
        }
    }

    /** Copies journal persistent data on respawn (called from PlayerEvent.Clone). */
    public static void copyData(Player original, Player clone) {
        if (original == null || clone == null) {
            return;
        }
        CompoundTag oldData = original.getPersistentData();
        CompoundTag newData = clone.getPersistentData();
        if (oldData.contains(TAG_ENTRIES)) {
            newData.put(TAG_ENTRIES, oldData.get(TAG_ENTRIES).copy());
        }
        if (oldData.contains(TAG_INITIALIZED)) {
            newData.putBoolean(TAG_INITIALIZED, oldData.getBoolean(TAG_INITIALIZED));
        }
    }

    public static boolean isInitialized(Player player) {
        return player != null && player.getPersistentData().getBoolean(TAG_INITIALIZED);
    }

    public static void setInitialized(Player player) {
        if (player != null) {
            player.getPersistentData().putBoolean(TAG_INITIALIZED, true);
        }
    }
}
