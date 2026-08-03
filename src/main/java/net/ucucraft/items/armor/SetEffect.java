package net.ucucraft.items.armor;

import org.bukkit.potion.PotionEffectType;

/** A potion effect granted while a full armor set is worn. */
public record SetEffect(PotionEffectType type, int amplifier) {
}
