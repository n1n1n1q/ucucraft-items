package net.ucucraft.fishing.hook;

import net.ucucraft.weather.api.WeatherApi;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Season, local conditions and events from Weather. Each method answers null without it. */
public final class WeatherHook {

    private WeatherApi api() {
        try {
            return Bukkit.getPluginManager().isPluginEnabled("UcucraftWeather")
                    ? Bukkit.getServicesManager().load(WeatherApi.class) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public String season(World world) {
        try {
            WeatherApi api = api();
            return api == null ? null : api.season(world);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Condition keys at the location, or null without Weather. */
    public Set<String> conditions(Location location) {
        try {
            WeatherApi api = api();
            if (api == null) return null;
            WeatherApi.Local local = api.weather(location);
            return local == null ? null : new HashSet<>(local.conditions());
        } catch (Throwable t) {
            return null;
        }
    }

    public List<String> events(Location location) {
        try {
            WeatherApi api = api();
            return api == null ? List.of() : api.eventsAt(location);
        } catch (Throwable t) {
            return List.of();
        }
    }
}
