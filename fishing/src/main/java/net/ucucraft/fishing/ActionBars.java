package net.ucucraft.fishing;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.Plugin;

/**
 * Sends action bar messages under the UCUCraft sharing rule: the player metadata key
 * {@value #KEY} holds the epoch millisecond until which this message should stay, and the
 * Weather season line waits while any plugin's value is in the future.
 */
public final class ActionBars {
    public static final String KEY = "ucucraft-actionbar";

    private ActionBars() {
    }

    public static void send(Plugin plugin, Player player, Component text) {
        send(plugin, player, text, 3000);
    }

    public static void send(Plugin plugin, Player player, Component text, long holdMillis) {
        player.setMetadata(KEY, new FixedMetadataValue(plugin, System.currentTimeMillis() + holdMillis));
        player.sendActionBar(text);
    }

    /** Gives the action bar back at once. */
    public static void clear(Plugin plugin, Player player) {
        player.removeMetadata(KEY, plugin);
        player.sendActionBar(Component.empty());
    }
}
