package com.OTCHIM.otchim_science.client.journal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * Client-side Research Journal toast (2.6.0): vanilla system toast in the top-right
 * corner ("Новая запись в журнале" + entry title) with the cartographer map-recording
 * sound ({@code entity.villager.work_cartographer}).
 */
public final class ClientJournalToasts {
    private static final SystemToast.SystemToastId JOURNAL_ENTRY = new SystemToast.SystemToastId(5000L);

    private ClientJournalToasts() {
    }

    public static void show(String entryTitle) {
        Minecraft mc = Minecraft.getInstance();
        SystemToast.add(mc.getToasts(), JOURNAL_ENTRY,
                Component.literal("Новая запись в журнале"),
                Component.literal(entryTitle == null ? "" : entryTitle));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.0F, 1.0F));
    }
}
