package com.OTCHIM.otchim_science.util;

import net.minecraft.server.level.ServerPlayer;

/**
 * Port of 1.12.2 {@code util/ScreenShakeHelper}: server-side entry point for
 * camera shake. In 1.12.2 it sent {@code PacketScreenShake} to the player;
 * the network packet is ported in Stage 5, so for now this is a safe no-op.
 */
public final class ScreenShakeHelper {

    /**
     * Shakes the player's camera.
     *
     * @param player  target player
     * @param level   intensity 1..20
     * @param seconds duration in seconds
     */
    public static void shakeFor(ServerPlayer player, int level, int seconds) {
        // TODO Stage 5: send PacketScreenShake(clamp(level), seconds * 20) to the player
    }

    private ScreenShakeHelper() {
    }
}
