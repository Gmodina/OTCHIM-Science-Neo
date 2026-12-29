package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.api.JournalEntry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: full list of the player's unlocked Research Journal entries
 * (2.5.0). Stored in {@code ClientJournalData} for the journal screen.
 */
public record PacketSyncJournal(List<JournalEntry> entries) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketSyncJournal> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "sync_journal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSyncJournal> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.entries().size());
                for (JournalEntry entry : payload.entries()) {
                    buf.writeResourceLocation(entry.id());
                    buf.writeUtf(entry.title(), 2048);
                    buf.writeUtf(entry.body(), 262144);
                }
            },
            buf -> {
                int size = buf.readVarInt();
                List<JournalEntry> list = new ArrayList<>(Math.min(Math.max(size, 0), 4096));
                for (int i = 0; i < size; i++) {
                    list.add(new JournalEntry(buf.readResourceLocation(), buf.readUtf(2048), buf.readUtf(262144)));
                }
                return new PacketSyncJournal(list);
            });

    public static void sendToPlayer(ServerPlayer player, List<JournalEntry> entries) {
        PacketDistributor.sendToPlayer(player, new PacketSyncJournal(List.copyOf(entries)));
    }

    public static void handle(PacketSyncJournal payload, IPayloadContext context) {
        context.enqueueWork(() -> com.OTCHIM.otchim_science.client.journal.ClientJournalData
                .setEntries(payload.entries()));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
