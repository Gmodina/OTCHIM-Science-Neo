package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.OtchimScience;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.Random;

/**
 * Port of 1.12.2 {@code client/ClientScreenShake}: camera shake driven by
 * {@code PacketScreenShake}. 1.12.2 {@code EntityViewRenderEvent.CameraSetup}
 * is {@link ViewportEvent.ComputeCameraAngles} in 1.21.1.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ClientScreenShake {

    private static int currentLevel = 0;
    private static int remainingTicks = 0;
    private static boolean active = false;
    private static final Random RANDOM = new Random();

    private ClientScreenShake() {
    }

    /** Endless shake until {@link #stop()} is called. */
    public static void start(int level) {
        currentLevel = clamp(level);
        remainingTicks = -1;
        active = true;
    }

    /** Timed shake for the given number of ticks. */
    public static void startFor(int level, int ticks) {
        currentLevel = clamp(level);
        remainingTicks = ticks;
        active = true;
    }

    public static void stop() {
        active = false;
        currentLevel = 0;
        remainingTicks = 0;
    }

    private static int clamp(int level) {
        return Math.max(1, Math.min(20, level));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!active) {
            return;
        }
        if (remainingTicks > 0) {
            remainingTicks--;
            if (remainingTicks <= 0) {
                stop();
            }
        }
    }

    @SubscribeEvent
    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        if (!active || currentLevel <= 0) {
            return;
        }

        // Amplitude in degrees: level 1 -> ~0.15 deg, level 20 -> ~3 deg
        float amplitude = (currentLevel / 20.0f) * 3.0f;

        // Fast sine + random noise for a "living" tremor
        long time = System.currentTimeMillis();
        double speed = 0.03 + (currentLevel / 20.0) * 0.05;
        double phase = time * speed;

        float shakeYaw = (float) (Math.sin(phase) * amplitude)
                + (RANDOM.nextFloat() - 0.5f) * amplitude * 0.4f;
        float shakePitch = (float) (Math.cos(phase * 1.3) * amplitude)
                + (RANDOM.nextFloat() - 0.5f) * amplitude * 0.4f;
        float shakeRoll = (float) (Math.sin(phase * 0.7) * amplitude * 0.6f);

        event.setYaw(event.getYaw() + shakeYaw);
        event.setPitch(event.getPitch() + shakePitch);
        event.setRoll(event.getRoll() + shakeRoll);
    }
}
