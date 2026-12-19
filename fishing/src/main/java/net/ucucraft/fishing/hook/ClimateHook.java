package net.ucucraft.fishing.hook;

import net.ucucraft.naturalresources.api.ClimateMap;
import org.bukkit.Bukkit;
import org.bukkit.World;

/** Region, belt and sea-floor height from Natural Resources, or null without it. */
public final class ClimateHook {

    /** @param region null over open sea */
    public record Column(String region, String belt, int surfaceY) {
    }

    public Column column(World world, int x, int z) {
        try {
            if (!Bukkit.getPluginManager().isPluginEnabled("UcucraftNaturalResources")) return null;
            ClimateMap map = Bukkit.getServicesManager().load(ClimateMap.class);
            if (map == null) return null;
            ClimateMap.Column c = map.column(world, x, z);
            return c == null ? null : new Column(c.region(), c.belt(), c.surfaceY());
        } catch (Throwable t) {
            return null;
        }
    }
}
