package com.OTCHIM.otchim_science.world;

import com.OTCHIM.otchim_science.ModMobEffects;
import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Delayed task scheduler used by the Time Freeze mechanic (plan §2.1.5 / §2.1.6).
 * Tasks are executed after {@code delayTicks} game ticks of their level and are
 * cleared when the server stops.
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class TimeFreezeManager {
    public static final double RADIUS = 10.0;
    public static final int DELAY_TICKS = 10;
    public static final int DURATION_TICKS = 110;

    private record Task(ServerLevel level, long executeAt, Runnable action) {
    }

    private static final List<Task> PENDING = new ArrayList<>();

    private TimeFreezeManager() {
    }

    /** Schedules an arbitrary action to run after {@code delayTicks} ticks of the given level. */
    public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
        if (level == null || action == null) {
            return;
        }
        PENDING.add(new Task(level, level.getGameTime() + Math.max(0, delayTicks), action));
    }

    /**
     * Schedules the Time Freeze effect for all players within {@code radius} blocks of
     * {@code center}, except the player with id {@code excludedPlayer} (may be null).
     */
    public static void scheduleFreeze(ServerLevel level, Vec3 center, double radius,
                                      int delayTicks, int durationTicks, UUID excludedPlayer) {
        if (level == null || center == null || durationTicks <= 0) {
            return;
        }
        schedule(level, delayTicks, () -> applyFreeze(level, center, radius, durationTicks, excludedPlayer));
    }

    /** Default shatter parameters (radius 10, delay 10, duration 110). */
    public static void scheduleFreeze(ServerLevel level, Vec3 center) {
        scheduleFreeze(level, center, RADIUS, DELAY_TICKS, DURATION_TICKS, null);
    }

    /** Immediately applies the Time Freeze effect to eligible players. */
    public static void applyFreeze(ServerLevel level, Vec3 center, double radius, int durationTicks, UUID excludedPlayer) {
        if (level == null || center == null || durationTicks <= 0) {
            return;
        }
        double radiusSq = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (excludedPlayer != null && player.getUUID().equals(excludedPlayer)) {
                continue;
            }
            if (player.position().distanceToSqr(center) <= radiusSq) {
                player.addEffect(new MobEffectInstance(ModMobEffects.TIME_FREEZE, durationTicks, 0, false, false, true));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        Iterator<Task> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            ServerLevel level = task.level();
            if (level.getServer() == null) {
                iterator.remove();
                continue;
            }
            if (level.getGameTime() >= task.executeAt()) {
                iterator.remove();
                try {
                    task.action().run();
                } catch (Exception e) {
                    OtchimScience.LOGGER.error("Time freeze task failed", e);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }
}
