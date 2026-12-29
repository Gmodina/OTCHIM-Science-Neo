package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.api.JournalAPI;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: request the player's Research Journal entries (sent when the journal item is used).
 */
public record PacketRequestJournal() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketRequestJournal> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "request_journal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketRequestJournal> STREAM_CODEC =
            StreamCodec.unit(new PacketRequestJournal());

    public static void sendToServer() {
        PacketDistributor.sendToServer(new PacketRequestJournal());
    }

    public static void handle(PacketRequestJournal payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                JournalAPI.sync(player);
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
