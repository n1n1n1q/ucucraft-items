package net.ucucraft.fishing.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** The heaviest catch of every sized kind on the server. */
public final class Records {

    public record Entry(UUID player, String name, double kg, String region, long when) {
    }

    private static final String FILE = "records.yml";
    private final Plugin plugin;
    private final Map<String, Entry> byKind = new LinkedHashMap<>();
    private boolean dirty;

    public Records(Plugin plugin) {
        this.plugin = plugin;
    }

    public Entry get(String kind) {
        return byKind.get(kind);
    }

    public boolean beats(String kind, double kg) {
        Entry current = byKind.get(kind);
        return current == null || kg > current.kg();
    }

    public void set(String kind, Entry entry) {
        byKind.put(kind, entry);
        dirty = true;
    }

    public void load() {
        byKind.clear();
        YamlConfiguration yaml = YamlFile.load(plugin, FILE);
        for (String kind : yaml.getKeys(false)) {
            ConfigurationSection s = yaml.getConfigurationSection(kind);
            if (s == null) continue;
            try {
                byKind.put(kind, new Entry(UUID.fromString(s.getString("player", "")), s.getString("name", "?"),
                        s.getDouble("kg"), s.getString("region"), s.getLong("when")));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping record " + kind + ": bad player id");
            }
        }
    }

    public void save() {
        if (!dirty) return;
        YamlConfiguration yaml = new YamlConfiguration();
        byKind.forEach((kind, e) -> {
            yaml.set(kind + ".player", e.player().toString());
            yaml.set(kind + ".name", e.name());
            yaml.set(kind + ".kg", e.kg());
            yaml.set(kind + ".region", e.region());
            yaml.set(kind + ".when", e.when());
        });
        YamlFile.save(plugin, yaml, FILE);
        dirty = false;
    }
}
