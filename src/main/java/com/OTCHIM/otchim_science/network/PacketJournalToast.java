package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> client (2.6.0): show a standard vanilla toast about a new Research Journal entry
 * and play the cartographer map-recording sound.
 */
public record PacketJournalToast(String title) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketJournalToast> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "journal_toast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketJournalToast> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PacketJournalToast::title,
            PacketJournalToast::new);

    public static void sendToPlayer(ServerPlayer player, String title) {
        PacketDistributor.sendToPlayer(player, new PacketJournalToast(title == null ? "" : title));
    }

    public static void handle(PacketJournalToast payload, IPayloadContext context) {
        context.enqueueWork(() -> com.OTCHIM.otchim_science.client.journal.ClientJournalToasts.show(payload.title()));
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
