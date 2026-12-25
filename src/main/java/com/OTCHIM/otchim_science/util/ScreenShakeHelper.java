package com.OTCHIM.otchim_science.util;

import com.OTCHIM.otchim_science.network.PacketScreenShake;
import net.minecraft.server.level.ServerPlayer;

/**
 * Port of 1.12.2 {@code util/ScreenShakeHelper}: universal entry point for
 * camera shake. Server-side calls send {@link PacketScreenShake} to the player
 * (0 duration = stop, negative = endless, positive = ticks).
 */
public final class ScreenShakeHelper {

    private ScreenShakeHelper() {
    }

    /** Starts shaking until stopped manually. {@code level} is 1..20. */
    public static void startShake(ServerPlayer player, int level) {
        send(player, clamp(level), -1);
    }

    /** Stops shaking. {@code level} is kept for API compatibility. */
    public static void stopShake(ServerPlayer player, int level) {
        send(player, clamp(level), 0);
    }

    /** Shakes the player's camera for the given number of seconds. */
    public static void shakeFor(ServerPlayer player, int level, int seconds) {
        int ticks = Math.max(1, seconds * 20);
        send(player, clamp(level), ticks);
    }

    private static int clamp(int level) {
        return Math.max(1, Math.min(20, level));
    }

    private static void send(ServerPlayer player, int level, int durationTicks) {
        if (player != null) {
            PacketScreenShake.sendToPlayer(player, level, durationTicks);
        }
    }
}
