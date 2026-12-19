package net.ucucraft.fishing.model;

import java.util.Set;

/**
 * Everything about a bite that decides what is on the hook.
 *
 * @param region     map region key, or null over open sea or without Natural Resources
 * @param belt       climate belt key, or null when unknown
 * @param season     season key, or null without Weather
 * @param time       dawn, day, dusk or night
 * @param conditions weather condition keys at the hook (rain, storm, fog, …)
 * @param events     Weather event keys affecting the hook
 * @param stock      local fish stock, 0..1
 * @param luck       Luck of the Sea, Luck attribute, rod and bait combined
 * @param bait       bait in the other hand, or null
 */
public record CatchContext(Habitat habitat, int depth, String region, String belt, String season, String time,
                           Set<String> conditions, Set<String> events, double stock, double luck, Bait bait) {

    /** True when {@code key} names this context's habitat, region, belt, season, time, a condition or an event. */
    public boolean has(String key) {
        return key.equals(habitat.key()) || key.equals(region) || key.equals(belt) || key.equals(season)
                || key.equals(time) || conditions.contains(key) || events.contains(key);
    }
}
