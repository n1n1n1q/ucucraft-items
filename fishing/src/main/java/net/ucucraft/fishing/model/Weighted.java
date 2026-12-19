package net.ucucraft.fishing.model;

import java.util.List;

/** Picks from weighted entries with one uniform roll. */
public final class Weighted {

    public record Entry<T>(T value, double weight) {
    }

    private Weighted() {
    }

    /** The chosen value, or null when no entry has a positive weight. {@code roll} is in [0, 1). */
    public static <T> T pick(List<Entry<T>> entries, double roll) {
        double total = 0;
        for (Entry<T> e : entries) {
            if (e.weight() > 0) total += e.weight();
        }
        if (total <= 0) return null;
        double target = roll * total;
        T last = null;
        for (Entry<T> e : entries) {
            if (e.weight() <= 0) continue;
            last = e.value();
            target -= e.weight();
            if (target < 0) return e.value();
        }
        return last;
    }
}
