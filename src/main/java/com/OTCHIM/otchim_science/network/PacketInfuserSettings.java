package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.tile.TileManaInfuser;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of 1.12.2 {@code network/PacketInfuserSettings} (client -> server):
 * updates the Mana Infuser settings entered in the GUI text fields.
 * {@code fieldId} 0 = manaFlow (minimum 0.1), 1 = fluxPerIngot (minimum 0).
 */
public record PacketInfuserSettings(BlockPos pos, int fieldId, float value) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketInfuserSettings> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "infuser_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketInfuserSettings> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketInfuserSettings::pos,
            ByteBufCodecs.VAR_INT, PacketInfuserSettings::fieldId,
            ByteBufCodecs.FLOAT, PacketInfuserSettings::value,
            PacketInfuserSettings::new);

    public static void sendToServer(BlockPos pos, int fieldId, float value) {
        PacketDistributor.sendToServer(new PacketInfuserSettings(pos, fieldId, value));
    }

    public static void handle(PacketInfuserSettings payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getBlockEntity(payload.pos()) instanceof TileManaInfuser infuser) {
                if (payload.fieldId() == 0) {
                    infuser.manaFlow = Math.max(0.1f, payload.value());
                } else if (payload.fieldId() == 1) {
                    infuser.fluxPerIngot = Math.max(0f, payload.value());
                }
                infuser.setChanged();
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<PacketInfuserSettings> type() {
        return TYPE;
    }
}
