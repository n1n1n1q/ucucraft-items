package net.ucucraft.fishing.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sunken coffers marked by sea charts. A coffer is only a mark until a chart holder arrives;
 * then it is placed as a chest and remembers whether the block it replaced was water.
 */
public final class Coffers {

    public static final class Coffer {
        public final String id;
        public final String world;
        public final int x;
        public final int z;
        public final long expires;
        public int y = Integer.MIN_VALUE;
        public boolean water;

        public Coffer(String id, String world, int x, int z, long expires) {
            this.id = id;
            this.world = world;
            this.x = x;
            this.z = z;
            this.expires = expires;
        }

        public boolean placed() {
            return y != Integer.MIN_VALUE;
        }
    }

    private static final String FILE = "coffers.yml";
    private final Plugin plugin;
    private final Map<String, Coffer> byId = new LinkedHashMap<>();

    public Coffers(Plugin plugin) {
        this.plugin = plugin;
    }

    public Coffer get(String id) {
        return id == null ? null : byId.get(id);
    }

    public Collection<Coffer> all() {
        return byId.values();
    }

    public void add(Coffer coffer) {
        byId.put(coffer.id, coffer);
        save();
    }

    public void remove(String id) {
        if (byId.remove(id) != null) save();
    }

    public void load() {
        byId.clear();
        YamlConfiguration yaml = YamlFile.load(plugin, FILE);
        for (String id : yaml.getKeys(false)) {
            ConfigurationSection s = yaml.getConfigurationSection(id);
            if (s == null) continue;
            Coffer c = new Coffer(id, s.getString("world", "world"), s.getInt("x"), s.getInt("z"), s.getLong("expires"));
            if (s.contains("y")) {
                c.y = s.getInt("y");
                c.water = s.getBoolean("water");
            }
            byId.put(id, c);
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Coffer c : byId.values()) {
            yaml.set(c.id + ".world", c.world);
            yaml.set(c.id + ".x", c.x);
            yaml.set(c.id + ".z", c.z);
            yaml.set(c.id + ".expires", c.expires);
            if (c.placed()) {
                yaml.set(c.id + ".y", c.y);
                yaml.set(c.id + ".water", c.water);
            }
        }
        YamlFile.save(plugin, yaml, FILE);
    }
}
