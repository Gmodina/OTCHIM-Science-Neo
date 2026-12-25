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
 * Port of 1.12.2 {@code network/PacketScreenShake} (server -> client).
 *
 * <p>Semantics of {@code durationTicks} (same as 1.12.2):
 * {@code 0} = stop, {@code < 0} = endless shake, {@code > 0} = timed shake.</p>
 */
public record PacketScreenShake(int level, int durationTicks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketScreenShake> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "screen_shake"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketScreenShake> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketScreenShake::level,
            ByteBufCodecs.VAR_INT, PacketScreenShake::durationTicks,
            PacketScreenShake::new);

    public static void sendToPlayer(ServerPlayer player, int level, int durationTicks) {
        PacketDistributor.sendToPlayer(player, new PacketScreenShake(level, durationTicks));
    }

    /**
     * Runs on the client only. {@code ClientPacketHandlers} is a client-only
     * class, so the reference is resolved lazily and never loaded on a
     * dedicated server.
     */
    public static void handle(PacketScreenShake payload, IPayloadContext context) {
        context.enqueueWork(() -> com.OTCHIM.otchim_science.client.ClientPacketHandlers
                .handleScreenShake(payload.level(), payload.durationTicks()));
    }

    @Override
    public CustomPacketPayload.Type<PacketScreenShake> type() {
        return TYPE;
    }
}
