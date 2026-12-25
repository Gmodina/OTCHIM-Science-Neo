package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.util.GravityWellHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of 1.12.2 {@code network/PacketActivateGravityWell} (client -> server):
 * the gravity well ability key was pressed, try to activate the worn pendant.
 */
public record PacketActivateGravityWell() implements CustomPacketPayload {
    public static final PacketActivateGravityWell INSTANCE = new PacketActivateGravityWell();

    public static final CustomPacketPayload.Type<PacketActivateGravityWell> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "activate_gravity_well"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketActivateGravityWell> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    public static void sendToServer() {
        PacketDistributor.sendToServer(INSTANCE);
    }

    public static void handle(PacketActivateGravityWell payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                GravityWellHelper.tryActivate(player);
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<PacketActivateGravityWell> type() {
        return TYPE;
    }
}
