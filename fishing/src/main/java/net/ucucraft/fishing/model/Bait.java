package net.ucucraft.fishing.model;

import java.util.Map;

/**
 * Bait held in the other hand. One is used per fish that bites.
 *
 * @param item      Items ID, or null
 * @param fish      fish kind used as live bait, or null
 * @param material  vanilla material, or null
 * @param attracts  multiplier per fish tag or kind id
 * @param stockCost multiplier on what a catch takes from the local stock
 */
public record Bait(String id, String item, String fish, String material, double lure, double luck,
                   double stockCost, Map<String, Double> attracts) {

    public double multiplier(FishKind kind) {
        double m = attracts.getOrDefault(kind.id(), 1.0);
        for (String tag : kind.tags()) {
            m *= attracts.getOrDefault(tag, 1.0);
        }
        return m;
    }
}
