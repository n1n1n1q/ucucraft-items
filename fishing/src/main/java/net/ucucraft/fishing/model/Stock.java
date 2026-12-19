package net.ucucraft.fishing.model;

/**
 * The fish left in one map cell, 0 (fished out) to 1 (full). It regrows linearly with wall-clock
 * time and is only stored while below full.
 */
public record Stock(double level, long updatedMillis) {

    public static Stock full(long now) {
        return new Stock(1, now);
    }

    /** The level after regrowing from {@code updatedMillis} to {@code now}. */
    public Stock at(long now, double perHour, double seasonFactor) {
        double hours = Math.max(0, now - updatedMillis) / 3_600_000.0;
        return new Stock(Math.min(1, level + hours * perHour * seasonFactor), now);
    }

    /** Removes {@code catches} out of a cell that holds {@code capacity} catches when full. */
    public Stock take(double catches, double capacity, long now) {
        return new Stock(Math.max(0, level - catches / Math.max(1, capacity)), now);
    }

    /** Bite wait multiplier: 1 at full stock, {@code 1 + penalty} when empty. */
    public double waitFactor(double penalty) {
        return 1 + (1 - level) * penalty;
    }
}
