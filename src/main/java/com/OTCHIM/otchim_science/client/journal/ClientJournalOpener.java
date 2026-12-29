package com.OTCHIM.otchim_science.client.journal;

import net.minecraft.client.Minecraft;

/** Client-only entry point to open the journal screen. */
public final class ClientJournalOpener {
    private ClientJournalOpener() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new JournalScreen());
    }
}
