package net.ucucraft.fishing.model;

/**
 * Stats of a fishing rod, keyed by its Items ID ({@code vanilla} for the plain rod).
 *
 * @param era       minimum country era id to cast it, or null for none
 * @param line      strongest fish it can hold without being outmatched
 * @param zone      width of the hook zone on the tension bar, 0..1
 * @param reel      how fast holding the reel lifts the zone, as a multiplier
 * @param lure      bite wait multiplier; below 1 is faster
 * @param luck      added to luck for treasure and rarity
 * @param sizeBonus pushes the size roll toward the top of a fish's range
 */
public record Rod(String id, String era, int line, double zone, double reel, double lure, double luck, double sizeBonus) {

    public static final Rod PLAIN = new Rod("vanilla", null, 2, 0.24, 1.0, 1.0, 0, 0);
}
