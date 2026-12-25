package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.util.ItemIdentityManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Port of 1.12.2 {@code network/PacketSyncUnknownItems} (server -> client):
 * the full list of hidden item types ("modid:item_name").
 */
public record PacketSyncUnknownItems(List<String> hiddenItems) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketSyncUnknownItems> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "sync_unknown_items"));

    public static final StreamCodec<ByteBuf, List<String>> LIST_CODEC =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());

    public static final StreamCodec<ByteBuf, PacketSyncUnknownItems> STREAM_CODEC = StreamCodec.composite(
            LIST_CODEC, PacketSyncUnknownItems::hiddenItems,
            PacketSyncUnknownItems::new);

    public PacketSyncUnknownItems {
        hiddenItems = List.copyOf(hiddenItems);
    }

    public static void sendToPlayer(ServerPlayer player, Collection<String> items) {
        PacketDistributor.sendToPlayer(player, new PacketSyncUnknownItems(new ArrayList<>(items)));
    }

    public static void sendToAll(Collection<String> items) {
        PacketDistributor.sendToAllPlayers(new PacketSyncUnknownItems(new ArrayList<>(items)));
    }

    public static void handle(PacketSyncUnknownItems payload, IPayloadContext context) {
        context.enqueueWork(() -> ItemIdentityManager.setHiddenTypes(payload.hiddenItems()));
    }

    @Override
    public CustomPacketPayload.Type<PacketSyncUnknownItems> type() {
        return TYPE;
    }
}
