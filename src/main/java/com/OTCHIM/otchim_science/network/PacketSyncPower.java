package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemBeamGun;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of 1.12.2 {@code network/PacketSyncPower} (client -> server): stores the
 * power set with the potentiometer dial into the beam gun's {@code Power} tag.
 */
public record PacketSyncPower(int power) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketSyncPower> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "sync_power"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSyncPower> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketSyncPower::power,
            PacketSyncPower::new);

    public static void sendToServer(int power) {
        PacketDistributor.sendToServer(new PacketSyncPower(power));
    }

    public static void handle(PacketSyncPower payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ItemStack stack = player.getMainHandItem();
                if (stack.getItem() instanceof ItemBeamGun) {
                    ItemBeamGun.setPower(stack, payload.power());
                }
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<PacketSyncPower> type() {
        return TYPE;
    }
}
