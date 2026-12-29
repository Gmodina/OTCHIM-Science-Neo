package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Network registration (1.21.1 replacement for the 1.12.2
 * {@code SimpleNetworkWrapper} messages registered in the main class).
 *
 * <p>Directions follow the 1.12.2 registration:
 * <ul>
 *   <li>to server: SyncPower, InfuserSettings, ActivateGravityWell, SwitchGameMode</li>
 *   <li>to client: ScreenShake, SyncUnknownItems</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ModNetwork {
    public static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // Client -> server
        registrar.playToServer(PacketSyncPower.TYPE, PacketSyncPower.STREAM_CODEC, PacketSyncPower::handle);
        registrar.playToServer(PacketInfuserSettings.TYPE, PacketInfuserSettings.STREAM_CODEC, PacketInfuserSettings::handle);
        registrar.playToServer(PacketActivateGravityWell.TYPE, PacketActivateGravityWell.STREAM_CODEC, PacketActivateGravityWell::handle);
        registrar.playToServer(PacketSwitchGameMode.TYPE, PacketSwitchGameMode.STREAM_CODEC, PacketSwitchGameMode::handle);
        registrar.playToServer(PacketRequestJournal.TYPE, PacketRequestJournal.STREAM_CODEC, PacketRequestJournal::handle);

        // Server -> client
        registrar.playToClient(PacketScreenShake.TYPE, PacketScreenShake.STREAM_CODEC, PacketScreenShake::handle);
        registrar.playToClient(PacketSyncUnknownItems.TYPE, PacketSyncUnknownItems.STREAM_CODEC, PacketSyncUnknownItems::handle);
        registrar.playToClient(PacketSyncJournal.TYPE, PacketSyncJournal.STREAM_CODEC, PacketSyncJournal::handle);
        registrar.playToClient(PacketJournalToast.TYPE, PacketJournalToast.STREAM_CODEC, PacketJournalToast::handle);
    }
}
