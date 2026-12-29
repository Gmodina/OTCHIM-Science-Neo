package com.OTCHIM.otchim_science.util;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.util.Locale;
import java.util.UUID;

/**
 * Optional Time Stop Clock mod integration helper (commands only, no API).
 */
public final class TimeStopCompat {
    public static final String TIMECLOCK_MODID = "timeclock";
    public static final int TIMEBOX_COLOR = 16777215;
    public static final float TIMEBOX_ALPHA = 0.5F;

    private TimeStopCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(TIMECLOCK_MODID);
    }

    /**
     * Creates a time box centered on {@code center} with the given radius (box spans
     * center-radius .. center+radius on all axes), expansion speed and duration.
     *
     * @return true if the command was sent (Time Stop Clock is loaded)
     */
    public static boolean createTimeBox(ServerLevel level, Vec3 center, double radius, double speed, int ticks) {
        if (!isLoaded()) {
            return false;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return false;
        }
        CommandSourceStack source = server.createCommandSourceStack()
                .withPosition(center)
                .withLevel(level)
                .withPermission(4);

        // Syntax: /timeclock timebox add <id> <min> <max> <expandAfterCreation> <changeSpeed> <color> <alpha> <tick>
        // min/max are absolute start/end coordinates (Vec3).
        String boxId = "otchim_shatter_" + Long.toHexString(System.nanoTime() & 0x7fffffffffffffffL);
        String cmd = String.format(Locale.ROOT,
                "timeclock timebox add %s %.3f %.3f %.3f %.3f %.3f %.3f false %.3f %d %.3f %d",
                boxId,
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius,
                speed, TIMEBOX_COLOR, TIMEBOX_ALPHA, ticks);
        server.getCommands().performPrefixedCommand(source, cmd);
        return true;
    }

    /** Convenience overload for the default block-centered shatter (radius 10, speed 0.9, 120 ticks). */
    public static boolean createTimeBox(ServerLevel level, BlockPos pos) {
        return createTimeBox(level, Vec3.atCenterOf(pos), 10.0, 0.9, 120);
    }

    /** Adds a player to the Time Stop Clock whitelist (the entity is not frozen by time boxes). */
    public static void whitelistAdd(MinecraftServer server, ServerPlayer player) {
        if (!isLoaded() || server == null || player == null) {
            return;
        }
        CommandSourceStack source = server.createCommandSourceStack()
                .withPosition(player.position())
                .withLevel(player.serverLevel())
                .withPermission(4);
        server.getCommands().performPrefixedCommand(source, "timeclock whitelist add " + player.getScoreboardName());
    }

    /** Removes a player from the Time Stop Clock whitelist by UUID. */
    public static void whitelistRemove(MinecraftServer server, UUID uuid) {
        if (!isLoaded() || server == null || uuid == null) {
            return;
        }
        CommandSourceStack source = server.createCommandSourceStack().withPermission(4);
        server.getCommands().performPrefixedCommand(source, "timeclock whitelist remove uuid " + uuid);
    }
}
