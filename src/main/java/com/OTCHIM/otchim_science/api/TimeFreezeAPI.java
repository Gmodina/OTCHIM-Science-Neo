package com.OTCHIM.otchim_science.api;

import com.OTCHIM.otchim_science.util.TimeStopCompat;
import com.OTCHIM.otchim_science.world.TimeFreezeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Public API of OTCHIM Science (plan §2.1.6). Allows other code / mods to trigger the
 * chaosium shatter effect: a Time Stop Clock timebox (when Time Stop Clock is installed)
 * followed by the Time Freeze effect on every player inside the radius except the
 * excluded entity.
 *
 * <p>Example:
 * <pre>{@code
 * TimeFreezeAPI.triggerChaosiumShatter(serverLevel, Vec3.atCenterOf(pos));
 * TimeFreezeAPI.triggerChaosiumShatter(serverLevel, center, 10.0, 0.9, 120, casterPlayer);
 * }</pre>
 */
public final class TimeFreezeAPI {
    /** Box / freeze radius around the shatter center (blocks). */
    public static final double DEFAULT_RADIUS = 10.0;
    /** Timebox expansion speed (blocks per tick). */
    public static final double DEFAULT_SPEED = 0.9;
    /** Timebox lifetime (ticks). */
    public static final int DEFAULT_TICKS = 120;
    /** Delay before the Time Freeze effect is applied (ticks) — lets the timebox expand. */
    public static final int FREEZE_DELAY_TICKS = 10;

    private TimeFreezeAPI() {
    }

    /**
     * Triggers the default chaosium shatter at the center of a block
     * (radius 10, speed 0.9, 120 ticks, nobody excluded).
     */
    public static boolean triggerChaosiumShatter(ServerLevel level, BlockPos pos) {
        return triggerChaosiumShatter(level, Vec3.atCenterOf(pos), DEFAULT_RADIUS, DEFAULT_SPEED, DEFAULT_TICKS, null);
    }

    /**
     * Triggers the chaosium shatter.
     *
     * @param level    server level
     * @param center   shatter center (timebox is built as center±radius on all axes)
     * @param radius   radius in blocks (box side = 2*radius; freeze checks distance <= radius)
     * @param speed    timebox expansion speed (changeSpeed passed to Time Stop Clock)
     * @param ticks    timebox lifetime in ticks; the freeze effect lasts ticks - delay
     * @param excluded entity excluded from the freeze (e.g. the command caller); may be null.
     *                 If it is a player, it is also temporarily added to the Time Stop Clock
     *                 whitelist for the duration of the timebox.
     * @return true if the shatter was scheduled
     */
    public static boolean triggerChaosiumShatter(ServerLevel level, Vec3 center, double radius,
                                                 double speed, int ticks, @Nullable Entity excluded) {
        if (level == null || center == null) {
            return false;
        }
        double safeRadius = Math.max(0.5, radius);
        int safeTicks = Math.max(1, ticks);

        // 1. Time box (only if Time Stop Clock is installed)
        TimeStopCompat.createTimeBox(level, center, safeRadius, speed, safeTicks);

        // 2. Keep the excluded player outside the Time Stop Clock freeze while the box exists
        MinecraftServer server = level.getServer();
        if (excluded instanceof ServerPlayer excludedPlayer && TimeStopCompat.isLoaded() && server != null) {
            TimeStopCompat.whitelistAdd(server, excludedPlayer);
            UUID excludedId = excludedPlayer.getUUID();
            TimeFreezeManager.schedule(level, safeTicks + 5, () -> TimeStopCompat.whitelistRemove(server, excludedId));
        }

        // 3. Delayed Time Freeze effect for everyone else in the radius
        int delay = Math.min(FREEZE_DELAY_TICKS, safeTicks);
        int duration = Math.max(1, safeTicks - delay);
        UUID excludedId = excluded != null ? excluded.getUUID() : null;
        TimeFreezeManager.scheduleFreeze(level, center, safeRadius, delay, duration, excludedId);
        return true;
    }

    /**
     * Applies the Time Freeze effect immediately (no timebox, no delay).
     *
     * @param durationTicks effect duration in ticks
     * @param excluded      entity excluded from the freeze; may be null
     */
    public static void applyTimeFreeze(ServerLevel level, Vec3 center, double radius,
                                       int durationTicks, @Nullable Entity excluded) {
        TimeFreezeManager.applyFreeze(level, center, radius, durationTicks,
                excluded != null ? excluded.getUUID() : null);
    }
}
