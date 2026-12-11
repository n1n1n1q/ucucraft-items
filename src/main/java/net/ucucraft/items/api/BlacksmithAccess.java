package net.ucucraft.items.api;

import org.bukkit.entity.Player;

/** Skills supplies the current character's eligibility to craft and use a hammer. */
@FunctionalInterface
public interface BlacksmithAccess {
    boolean canForge(Player player);
}
