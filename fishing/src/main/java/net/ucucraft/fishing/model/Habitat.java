package net.ucucraft.fishing.model;

import java.util.Locale;

/** The kind of water the bobber floats on. */
public enum Habitat {
    /** Open sea, more than about 16 blocks from land. Usually reached by boat. */
    SEA,
    COAST,
    /** Warm ocean. */
    REEF,
    RIVER,
    LAKE,
    SWAMP,
    /** Water with no sky above it. */
    CAVE;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Habitat of(String text) {
        return valueOf(text.trim().toUpperCase(Locale.ROOT));
    }
}
