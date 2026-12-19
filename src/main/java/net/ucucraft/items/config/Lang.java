package net.ucucraft.items.config;

import net.kyori.adventure.text.Component;
import net.ucucraft.items.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Loads lang/&lt;code&gt;.yml and renders prefixed messages. Keys missing from the file fall back to
 * the bundled copy and are written into it, so a stock file picks up new messages.
 */
public final class Lang {

    private final Plugin plugin;
    private FileConfiguration messages;
    private String prefix;

    public Lang(Plugin plugin) {
        this.plugin = plugin;
    }

    public void load(String code) {
        if (plugin.getResource("lang/" + code + ".yml") == null) code = "en";
        saveDefault(code);
        File file = new File(plugin.getDataFolder(), "lang/" + code + ".yml");
        this.messages = YamlConfiguration.loadConfiguration(file);
        YamlConfiguration bundled = bundled("lang/" + code + ".yml");
        YamlConfiguration english = bundled("lang/en.yml");
        bundled.setDefaults(english);
        messages.setDefaults(bundled);
        messages.options().copyDefaults(true);
        try {
            ((YamlConfiguration) messages).save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not update " + file + ": " + e.getMessage());
        }
        this.prefix = messages.getString("prefix", "");
    }

    private YamlConfiguration bundled(String resource) {
        var in = plugin.getResource(resource);
        if (in == null) return new YamlConfiguration();
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            return new YamlConfiguration();
        }
    }

    private void saveDefault(String code) {
        String resource = "lang/" + code + ".yml";
        File file = new File(plugin.getDataFolder(), resource);
        if (!file.exists() && plugin.getResource(resource) != null) {
            plugin.saveResource(resource, false);
        }
    }

    /** The text under a key, or null when neither this language nor English has it. */
    public String raw(String key) {
        return messages == null ? null : messages.getString(key);
    }

    public java.util.List<String> rawList(String key) {
        return messages == null ? java.util.List.of() : messages.getStringList(key);
    }

    /**
     * The text under a key, else the key itself. Plain getString(key) so a key added in an update
     * falls back to the bundled file; getString(key, def) would skip the defaults and show the key.
     */
    private String text(String key) {
        String raw = messages.getString(key);
        return raw != null ? raw : key;
    }

    public Component component(String key, Map<String, String> placeholders) {
        return Text.parse(prefix + text(key), placeholders);
    }

    public void send(CommandSender to, String key, Map<String, String> placeholders) {
        to.sendMessage(component(key, placeholders));
    }

    /** Sends a message without the prefix, for list lines under a header. */
    public void sendPlain(CommandSender to, String key) {
        to.sendMessage(Text.parse(text(key), Map.of()));
    }

    public void send(CommandSender to, String key) {
        send(to, key, Map.of());
    }
}
