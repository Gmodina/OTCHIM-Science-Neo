package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.network.PacketSyncUnknownItems;
import com.OTCHIM.otchim_science.util.ItemIdentityManager;
import com.OTCHIM.otchim_science.util.UnknownItemsSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Port of 1.12.2 {@code events/ItemIdentityHandler}:
 * <ul>
 *   <li>on login the server sends the current hidden item list to the player;</li>
 *   <li>hidden item types show only the "Unknown Item" name and no tooltip lines.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ItemIdentityHandler {

    private ItemIdentityHandler() {
    }

    /** Sends the current hidden item list to the player who just logged in. */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UnknownItemsSavedData data = UnknownItemsSavedData.get(player.server);
            PacketSyncUnknownItems.sendToPlayer(player, data.getAll());
        }
    }

    /** Replaces the name and clears the description for hidden item types (client tooltip). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (!ItemIdentityManager.isUnknownType(event.getItemStack().getItem())) {
            return;
        }
        event.getToolTip().clear();
        event.getToolTip().add(Component.literal(ItemIdentityManager.UNKNOWN_NAME));
        event.getToolTip().add(Component.literal("§8Предмет не опознан"));
    }
}
