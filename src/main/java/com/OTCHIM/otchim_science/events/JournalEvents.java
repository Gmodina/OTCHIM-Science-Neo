package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.api.JournalAPI;
import com.OTCHIM.otchim_science.journal.JournalBuiltinEntries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;

/**
 * Research Journal (2.5.0): keeps the per-player journal data on respawn and
 * unlocks the introductory entry on the player's first login.
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class JournalEvents {

    private JournalEvents() {
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        JournalAPI.copyData(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (!JournalAPI.isInitialized(player)) {
                JournalAPI.setInitialized(player);
                JournalAPI.unlockEntry(player, JournalBuiltinEntries.WELCOME);
            } else {
                JournalAPI.sync(player);
            }
        }
    }
}
