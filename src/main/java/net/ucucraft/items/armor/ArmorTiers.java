package net.ucucraft.items.armor;

import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads armor tiers from config and resolves the tier/slot of any armor item. */
public final class ArmorTiers {

    private final Plugin plugin;
    private final ItemFactory items;

    private final Map<String, ArmorTier> byId = new LinkedHashMap<>();
    private final Map<String, String> prefixToTier = new LinkedHashMap<>();
    private final Map<String, String> itemIdToTier = new LinkedHashMap<>();

    public ArmorTiers(Plugin plugin, ItemFactory items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void load(ConfigurationSection tiers) {
        byId.clear();
        prefixToTier.clear();
        itemIdToTier.clear();
        if (tiers == null) {
            return;
        }
        for (String id : tiers.getKeys(false)) {
            ConfigurationSection s = tiers.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Map<EquipmentSlot, PieceStats> pieces = new EnumMap<>(EquipmentSlot.class);
            ConfigurationSection ps = s.getConfigurationSection("pieces");
            if (ps != null) {
                putPiece(pieces, EquipmentSlot.HEAD, ps.getConfigurationSection("helmet"));
                putPiece(pieces, EquipmentSlot.CHEST, ps.getConfigurationSection("chestplate"));
                putPiece(pieces, EquipmentSlot.LEGS, ps.getConfigurationSection("leggings"));
                putPiece(pieces, EquipmentSlot.FEET, ps.getConfigurationSection("boots"));
            }
            byId.put(id, new ArmorTier(id, pieces, readEffects(s)));

            String prefix = s.getString("match-prefix");
            if (prefix != null && !prefix.isBlank()) {
                prefixToTier.put(prefix.toUpperCase(Locale.ROOT), id);
            }
            for (String itemId : s.getStringList("match-items")) {
                itemIdToTier.put(itemId, id);
            }
        }
    }

    private void putPiece(Map<EquipmentSlot, PieceStats> map, EquipmentSlot slot, ConfigurationSection s) {
        if (s == null) {
            return;
        }
        map.put(slot, new PieceStats(
                s.getDouble("armor", 0),
                s.getDouble("toughness", 0),
                s.getDouble("knockback", 0)
        ));
    }

    private List<SetEffect> readEffects(ConfigurationSection s) {
        List<SetEffect> effects = new ArrayList<>();
        for (Map<?, ?> raw : s.getMapList("set-effects")) {
            Object typeName = raw.get("type");
            if (typeName == null) {
                continue;
            }
            PotionEffectType type = PotionEffectType.getByKey(
                    NamespacedKey.minecraft(typeName.toString().toLowerCase(Locale.ROOT)));
            if (type == null) {
                plugin.getLogger().warning("Unknown potion effect: " + typeName);
                continue;
            }
            int amplifier = raw.get("amplifier") instanceof Number n ? n.intValue() : 0;
            effects.add(new SetEffect(type, amplifier));
        }
        return effects;
    }

    public ArmorTier tierOf(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        String id = items.idOf(item);
        if (id != null && itemIdToTier.containsKey(id)) {
            return byId.get(itemIdToTier.get(id));
        }
        if (slotOf(item.getType()) == null) {
            return null;
        }
        String name = item.getType().name();
        for (Map.Entry<String, String> e : prefixToTier.entrySet()) {
            if (name.startsWith(e.getKey())) {
                return byId.get(e.getValue());
            }
        }
        return null;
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
