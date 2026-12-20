package com.OTCHIM.otchim_science.client;

/**
 * Server-safe key binding stub. In Stage 7 this is replaced with a real
 * {@code KeyMapping} ({@code key.otchim_science.gravitywell}, default key Y)
 * and a network packet that calls {@code GravityWellHelper.tryActivate}.
 *
 * <p>Kept free of client-only imports so that item tooltips can query the key
 * name on a dedicated server.</p>
 */
public final class KeyBindings {
    private KeyBindings() {
    }

    /** Display name of the gravity well ability key (default: Y, as in 1.12.2). */
    public static String getGravityWellKeyName() {
        return "Y";
    }
}
