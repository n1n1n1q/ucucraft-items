package net.ucucraft.items.armor;

import org.bukkit.inventory.EquipmentSlot;

import java.util.List;
import java.util.Map;

/** A configured armor tier: per-slot stats plus the full-set effects. */
public record ArmorTier(
        String id,
        Map<EquipmentSlot, PieceStats> pieces,
        List<SetEffect> setEffects
) {
}
