package com.OTCHIM.otchim_science.client;

/**
 * Server-safe key binding names/state. The actual {@code KeyMapping} objects
 * live in the client-only {@link ClientKeyMappings} class, so item tooltips
 * can query the gravity well key name on a dedicated server as well.
 */
public final class KeyBindings {
    public static final String CATEGORY = "key.categories.otchim_science";
    public static final String KEY_GRAVITY_WELL = "key.otchim_science.gravitywell";
    public static final String KEY_OPEN_GUI = "key.otchim_science.opengui";

    /** Display name of the gravity well key (default: Y, as in 1.12.2). */
    private static volatile String gravityWellKeyName = "Y";

    private KeyBindings() {
    }

    /** Display name of the gravity well ability key (old: GRAVITY_WELL_KEY.getDisplayName()). */
    public static String getGravityWellKeyName() {
        return gravityWellKeyName;
    }

    public static void setGravityWellKeyName(String name) {
        if (name != null && !name.isEmpty()) {
            gravityWellKeyName = name;
        }
    }
}
