package net.ucucraft.fishing.model;

import java.util.Locale;

/** How rare a fish is. Luck lifts the upper tiers and a fished-out cell suppresses them. */
public enum Rarity {
    COMMON, UNCOMMON, RARE, EPIC, LEGENDARY;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Rarity of(String text) {
        return valueOf(text.trim().toUpperCase(Locale.ROOT));
    }
}
