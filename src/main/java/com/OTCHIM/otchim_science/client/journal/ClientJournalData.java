package com.OTCHIM.otchim_science.client.journal;

import com.OTCHIM.otchim_science.api.JournalEntry;

import java.util.List;

/**
 * Client-side cache of the current player's unlocked journal entries, filled by
 * {@code PacketSyncJournal}.
 */
public final class ClientJournalData {
    private static volatile List<JournalEntry> entries = List.of();

    private ClientJournalData() {
    }

    public static void setEntries(List<JournalEntry> list) {
        entries = list == null ? List.of() : List.copyOf(list);
    }

    public static List<JournalEntry> getEntries() {
        return entries;
    }
}
