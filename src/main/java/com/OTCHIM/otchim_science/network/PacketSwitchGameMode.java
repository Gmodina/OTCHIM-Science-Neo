package com.OTCHIM.otchim_science.network;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of 1.12.2 {@code network/PacketSwitchGameMode} (client -> server):
 * the game mode switcher key was pressed. The server verifies operator
 * permissions (like /gamemode) before changing the game mode.
 */
public record PacketSwitchGameMode(int modeIndex) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PacketSwitchGameMode> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "switch_gamemode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PacketSwitchGameMode> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PacketSwitchGameMode::modeIndex,
            PacketSwitchGameMode::new);

    /** Order must match the client-side game mode switcher (old GameModeSwitcher.MODES). */
    private static final GameType[] MODES = {
            GameType.ADVENTURE, GameType.CREATIVE, GameType.SURVIVAL, GameType.SPECTATOR
    };

    public static void sendToServer(int modeIndex) {
        PacketDistributor.sendToServer(new PacketSwitchGameMode(modeIndex));
    }

    public static void handle(PacketSwitchGameMode payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                MinecraftServer server = player.getServer();
                // Same permission check as the /gamemode command
                if (server != null && server.getPlayerList().isOp(player.getGameProfile())
                        && payload.modeIndex() >= 0 && payload.modeIndex() < MODES.length) {
                    player.setGameMode(MODES[payload.modeIndex()]);
                }
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<PacketSwitchGameMode> type() {
        return TYPE;
    }
}
