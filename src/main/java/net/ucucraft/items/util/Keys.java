package net.ucucraft.items.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/** Central holder for the plugin's persistent-data and namespaced keys. */
public final class Keys {

    public final NamespacedKey itemId;
    public final NamespacedKey armorStamp;
    private final Plugin plugin;

    public Keys(Plugin plugin) {
        this.plugin = plugin;
        this.itemId = new NamespacedKey(plugin, "item_id");
        this.armorStamp = new NamespacedKey(plugin, "armor_stamp");
    }

    public NamespacedKey of(String key) {
        return new NamespacedKey(plugin, key);
    }
}
