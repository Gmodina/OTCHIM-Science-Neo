package com.OTCHIM.otchim_science.client;

/**
 * Client-only packet handlers. Only referenced from lambdas inside the
 * payload handlers, so this class is never loaded on a dedicated server.
 */
public final class ClientPacketHandlers {

    private ClientPacketHandlers() {
    }

    /** {@code PacketScreenShake}: 0 = stop, negative = endless, positive = timed. */
    public static void handleScreenShake(int level, int durationTicks) {
        if (durationTicks == 0) {
            ClientScreenShake.stop();
        } else if (durationTicks < 0) {
            ClientScreenShake.start(level);
        } else {
            ClientScreenShake.startFor(level, durationTicks);
        }
    }
}
