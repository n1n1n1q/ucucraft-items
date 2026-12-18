package net.ucucraft.fishing.data;

import net.ucucraft.fishing.model.Stock;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;

/** Fish stock per map cell, keyed {@code world:cellX:cellZ}. Full cells are not stored. */
public final class StockStore {

    private static final String FILE = "stocks.yml";
    private final Plugin plugin;
    private final Map<String, Stock> cells = new HashMap<>();
    private boolean dirty;

    public StockStore(Plugin plugin) {
        this.plugin = plugin;
    }

    public static String key(Location at, int cellSize) {
        return at.getWorld().getName() + ":" + Math.floorDiv(at.getBlockX(), cellSize) + ":" + Math.floorDiv(at.getBlockZ(), cellSize);
    }

    /** The current stock after regrowth. */
    public Stock get(String key, double perHour, double season) {
        long now = System.currentTimeMillis();
        Stock stored = cells.get(key);
        return stored == null ? Stock.full(now) : stored.at(now, perHour, season);
    }

    public void put(String key, Stock stock) {
        if (stock.level() >= 0.999) cells.remove(key);
        else cells.put(key, stock);
        dirty = true;
    }

    public void load() {
        cells.clear();
        YamlConfiguration yaml = YamlFile.load(plugin, FILE);
        for (String key : yaml.getKeys(false)) {
            cells.put(key, new Stock(yaml.getDouble(key + ".level", 1), yaml.getLong(key + ".updated", System.currentTimeMillis())));
        }
    }

    public void save() {
        if (!dirty) return;
        YamlConfiguration yaml = new YamlConfiguration();
        cells.forEach((key, stock) -> {
            yaml.set(key + ".level", Math.round(stock.level() * 1000) / 1000.0);
            yaml.set(key + ".updated", stock.updatedMillis());
        });
        YamlFile.save(plugin, yaml, FILE);
        dirty = false;
    }
}
