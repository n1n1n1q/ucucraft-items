package net.ucucraft.items.config;

import net.kyori.adventure.text.Component;
import net.ucucraft.items.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.Map;

/** Loads a language file from lang/&lt;code&gt;.yml and renders prefixed messages. */
public final class Lang {

    private final Plugin plugin;
    private FileConfiguration messages;
    private String prefix;

    public Lang(Plugin plugin) {
        this.plugin = plugin;
    }

    public void load(String code, String prefixMiniMessage) {
        this.prefix = prefixMiniMessage == null ? "" : prefixMiniMessage;
        saveDefault(code);
        File file = new File(plugin.getDataFolder(), "lang/" + code + ".yml");
        this.messages = YamlConfiguration.loadConfiguration(file);
    }

    private void saveDefault(String code) {
        String resource = "lang/" + code + ".yml";
        File file = new File(plugin.getDataFolder(), resource);
        if (!file.exists() && plugin.getResource(resource) != null) {
            plugin.saveResource(resource, false);
        }
    }

    public Component component(String key, Map<String, String> placeholders) {
        String raw = messages.getString(key, key);
        return Text.parse(prefix + raw, placeholders);
    }

    public void send(CommandSender to, String key, Map<String, String> placeholders) {
        to.sendMessage(component(key, placeholders));
    }

    public void send(CommandSender to, String key) {
        send(to, key, Map.of());
    }
}
