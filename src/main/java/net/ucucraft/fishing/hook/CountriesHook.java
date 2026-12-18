package net.ucucraft.fishing.hook;

import com.ucucraft.countries.api.ChunkPos;
import com.ucucraft.countries.api.CountriesAPI;
import com.ucucraft.countries.api.CountriesProvider;
import com.ucucraft.countries.api.CountryView;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The only class that names Countries types. Every call is guarded: without the Countries jar
 * touching one of its classes throws {@link NoClassDefFoundError}.
 */
public final class CountriesHook {

    private CountriesAPI api() {
        try {
            return Bukkit.getPluginManager().isPluginEnabled("Countries") ? CountriesProvider.get() : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Whether the player's country has reached the era, true when Countries is absent or the era
     * id is unknown. A player without a country counts as the first era.
     */
    public boolean reached(Player player, String eraId) {
        if (eraId == null) return true;
        try {
            CountriesAPI api = api();
            if (api == null) return true;
            int needed = api.eraIndexOf(eraId);
            if (needed < 0) return true;
            int has = api.getCountryOf(player.getUniqueId()).map(CountryView::eraIndex).orElse(0);
            return has >= needed;
        } catch (Throwable t) {
            return true;
        }
    }

    public boolean claimed(Location location) {
        try {
            CountriesAPI api = api();
            return api != null && api.isClaimed(ChunkPos.of(location));
        } catch (Throwable t) {
            return false;
        }
    }
}
