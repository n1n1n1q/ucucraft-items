package net.ucucraft.items.item;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Immutable definition of a custom item loaded from config.
 * slot: where it is worn when it has no equipment model of its own (a hat drawn by its item model), or null.
 */
public record ItemDef(
        String id,
        Material material,
        String name,
        NamespacedKey itemModel,
        NamespacedKey equippableModel,
        Integer maxStackSize,
        EquipmentSlot slot,
        List<String> lore
) {
}
