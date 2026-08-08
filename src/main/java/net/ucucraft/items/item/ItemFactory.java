package net.ucucraft.items.item;

import net.ucucraft.items.util.ArmorSlots;
import net.ucucraft.items.util.Keys;
import net.ucucraft.items.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Builds and identifies custom items from the "items" config section. */
public final class ItemFactory {

    private final Plugin plugin;
    private final Keys keys;
    private final Map<String, ItemDef> defs = new LinkedHashMap<>();

    public ItemFactory(Plugin plugin, Keys keys) {
        this.plugin = plugin;
        this.keys = keys;
    }

    public void load(ConfigurationSection section) {
        defs.clear();
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Material material = Material.matchMaterial(s.getString("material", ""));
            if (material == null) {
                plugin.getLogger().warning("Item '" + id + "' has an invalid material, skipping.");
                continue;
            }
            Integer maxStack = s.contains("max-stack-size") ? s.getInt("max-stack-size") : null;
            defs.put(id, new ItemDef(
                    id,
                    material,
                    s.getString("name"),
                    key(s.getString("item-model")),
                    key(s.getString("equippable-model")),
                    maxStack
            ));
        }
    }

    private NamespacedKey key(String value) {
        return value == null || value.isBlank() ? null : NamespacedKey.fromString(value);
    }

    public Set<String> ids() {
        return defs.keySet();
    }

    public boolean isKnown(String id) {
        return defs.containsKey(id);
    }

    /** Builds a fresh copy of the item; returns null for unknown ids. */
    public ItemStack build(String id) {
        ItemDef def = defs.get(id);
        if (def == null) {
            return null;
        }
        ItemStack item = new ItemStack(def.material());
        ItemMeta meta = item.getItemMeta();
        if (def.name() != null) {
            meta.itemName(Text.parse(def.name()));
        }
        if (def.itemModel() != null) {
            meta.setItemModel(def.itemModel());
        }
        if (def.maxStackSize() != null) {
            meta.setMaxStackSize(def.maxStackSize());
        }
        if (def.equippableModel() != null) {
            EquippableComponent equippable = meta.getEquippable();
            EquipmentSlot slot = ArmorSlots.slotOf(def.material());
            if (equippable != null && slot != null) {
                equippable.setSlot(slot);
                equippable.setModel(def.equippableModel());
                meta.setEquippable(equippable);
            }
        }
        meta.getPersistentDataContainer().set(keys.itemId, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    /** Returns the custom id stored on the item, or null if it is not one of ours. */
    public String idOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer()
                .get(keys.itemId, PersistentDataType.STRING);
    }
}
