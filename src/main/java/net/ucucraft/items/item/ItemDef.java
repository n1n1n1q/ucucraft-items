package net.ucucraft.items.item;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;

/** Immutable definition of a custom item loaded from config. */
public record ItemDef(
        String id,
        Material material,
        String name,
        NamespacedKey itemModel,
        NamespacedKey equippableModel,
        Integer maxStackSize
) {
}
