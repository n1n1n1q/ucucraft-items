package net.ucucraft.fishing.data;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;

/** Loads and saves one data file in the plugin folder, logging instead of throwing. */
final class YamlFile {

    private YamlFile() {
    }

    static YamlConfiguration load(Plugin plugin, String name) {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), name));
    }

    static void save(Plugin plugin, YamlConfiguration yaml, String name) {
        File file = new File(plugin.getDataFolder(), name);
        try {
            file.getParentFile().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save " + file + ": " + e.getMessage());
        }
    }
}
