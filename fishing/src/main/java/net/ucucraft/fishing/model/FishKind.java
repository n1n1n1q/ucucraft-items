package net.ucucraft.fishing.model;

import java.util.Map;
import java.util.Set;

/**
 * One kind of fish from fish.yml. Empty filter sets match everything. Region, season and belt
 * filters only bind when the context knows them, so the plugin still works without Natural
 * Resources or Weather, except that region-bound kinds then never bite.
 *
 * @param item       Items ID of the caught stack, or null for {@code material}
 * @param material   vanilla material for kinds that stay vanilla (cod, salmon)
 * @param weight     base weight in the catch table
 * @param size       weight range in kg, or null for an unsized kind that stacks
 * @param difficulty 1..10, speed and jumpiness on the tension bar
 * @param strength   1..6, compared with the rod's line
 * @param minigame   whether this kind is fought on the tension bar, or null for the global default
 * @param conditions every one must be present
 * @param events     at least one must be running at the hook
 * @param boosts     weight multiplier per context key (season, time, condition, event, region, belt, habitat)
 * @param stockCost  how many catches of the local stock one fish takes
 * @param cook       what cooking it gives, or null
 */
public record FishKind(String id, String item, String material, Rarity rarity, Set<String> tags, double weight,
                       Range size, Behaviour behaviour, int difficulty, int strength, Boolean minigame,
                       Set<Habitat> habitats, Set<String> regions, Set<String> belts, Set<String> seasons,
                       Set<String> times, Set<String> conditions, Set<String> events, int minDepth,
                       Map<String, Double> boosts, double stockCost, Cook cook) {

    /** Cooking yields {@code ceil(kg / kgPerPortion)} of {@code result}, at least one and at most {@code max}. */
    public record Cook(String result, double kgPerPortion, int max) {
        public int portions(double kg) {
            if (Double.isNaN(kg) || kgPerPortion <= 0) return 1;
            return (int) Math.max(1, Math.min(max, Math.ceil(kg / kgPerPortion)));
        }
    }

    public boolean sized() {
        return size != null;
    }

    public boolean matches(CatchContext c) {
        if (!habitats.isEmpty() && !habitats.contains(c.habitat())) return false;
        if (!regions.isEmpty() && (c.region() == null || !regions.contains(c.region()))) return false;
        if (!belts.isEmpty() && c.belt() != null && !belts.contains(c.belt())) return false;
        if (!seasons.isEmpty() && c.season() != null && !seasons.contains(c.season())) return false;
        if (!times.isEmpty() && !times.contains(c.time())) return false;
        if (!c.conditions().containsAll(conditions)) return false;
        if (!events.isEmpty() && events.stream().noneMatch(c.events()::contains)) return false;
        return c.depth() >= minDepth;
    }
}
