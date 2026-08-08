package net.ucucraft.items.util;

import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;

/** Maps an armor material to the slot it is worn in. */
public final class ArmorSlots {

    private ArmorSlots() {
    }

    public static EquipmentSlot slotOf(Material material) {
        String name = material.name();
        if (name.endsWith("_HELMET")) {
            return EquipmentSlot.HEAD;
        }
        if (name.endsWith("_CHESTPLATE")) {
            return EquipmentSlot.CHEST;
        }
        if (name.endsWith("_LEGGINGS")) {
            return EquipmentSlot.LEGS;
        }
        if (name.endsWith("_BOOTS")) {
            return EquipmentSlot.FEET;
        }
        return null;
    }
}
