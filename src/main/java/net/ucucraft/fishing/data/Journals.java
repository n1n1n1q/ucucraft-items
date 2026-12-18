package net.ucucraft.fishing.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Each player's field journal: kinds caught, how many and the best weight, plus claimed milestones. */
public final class Journals {

    public static final class Journal {
        public record Entry(int count, double best, long first) {
        }

        private final Map<String, Entry> entries = new LinkedHashMap<>();
        private final Set<Integer> claimed = new TreeSet<>();
        private boolean dirty;

        public Entry entry(String kind) {
            return entries.get(kind);
        }

        public int discovered() {
            return entries.size();
        }

        /** Records a catch; true when it is the first of its kind. {@code kg} is NaN for unsized kinds. */
        public boolean record(String kind, double kg) {
            Entry old = entries.get(kind);
            double best = old == null ? kg : Double.isNaN(kg) ? old.best() : Double.isNaN(old.best()) ? kg : Math.max(old.best(), kg);
            entries.put(kind, new Entry(old == null ? 1 : old.count() + 1, best, old == null ? System.currentTimeMillis() : old.first()));
            dirty = true;
            return old == null;
        }

        public boolean claim(int milestone) {
            dirty = true;
            return claimed.add(milestone);
        }
    }

    private final Plugin plugin;
    private final Map<UUID, Journal> cache = new HashMap<>();

    public Journals(Plugin plugin) {
        this.plugin = plugin;
    }

    private static String file(UUID id) {
        return "journal/" + id + ".yml";
    }

    public Journal get(UUID id) {
        return cache.computeIfAbsent(id, this::read);
    }

    private Journal read(UUID id) {
        Journal j = new Journal();
        YamlConfiguration yaml = YamlFile.load(plugin, file(id));
        ConfigurationSection kinds = yaml.getConfigurationSection("kinds");
        if (kinds != null) {
            for (String kind : kinds.getKeys(false)) {
                j.entries.put(kind, new Journal.Entry(kinds.getInt(kind + ".count"),
                        kinds.getDouble(kind + ".best", Double.NaN), kinds.getLong(kind + ".first")));
            }
        }
        j.claimed.addAll(yaml.getIntegerList("milestones"));
        return j;
    }

    public void save(UUID id) {
        Journal j = cache.get(id);
        if (j == null || !j.dirty) return;
        YamlConfiguration yaml = new YamlConfiguration();
        j.entries.forEach((kind, e) -> {
            yaml.set("kinds." + kind + ".count", e.count());
            if (!Double.isNaN(e.best())) yaml.set("kinds." + kind + ".best", e.best());
            yaml.set("kinds." + kind + ".first", e.first());
        });
        yaml.set("milestones", j.claimed.stream().toList());
        YamlFile.save(plugin, yaml, file(id));
        j.dirty = false;
    }

    public void unload(UUID id) {
        save(id);
        cache.remove(id);
    }

    public void saveAll() {
        cache.keySet().forEach(this::save);
    }
}
