package net.ucucraft.fishing.model;

import java.util.Locale;

/** How a hooked fish moves along the tension bar. */
public enum Behaviour {
    /** Wanders slowly around where it is. */
    STEADY,
    /** Holds still, then bolts to any point of the bar. */
    DARTER,
    /** Keeps pulling toward the slack end. */
    SINKER,
    /** Keeps rising toward the reel end. */
    FLOATER,
    /** Short, constant jerks in both directions. */
    THRASHER;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Behaviour of(String text) {
        return valueOf(text.trim().toUpperCase(Locale.ROOT));
    }
}
