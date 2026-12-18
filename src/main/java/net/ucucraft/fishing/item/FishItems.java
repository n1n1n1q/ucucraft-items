package net.ucucraft.fishing.item;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.model.FishKind;
import net.ucucraft.fishing.model.Sizes;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds caught fish. Unsized kinds stay exactly as Items creates them, so they stack and match
 * Items recipes (chum). Sized fish carry their weight, catcher and place as tags and lore.
 */
public final class FishItems {

    private final FishingPlugin plugin;
    private final NamespacedKey weightKey;
    private final NamespacedKey catcherKey;
    private final NamespacedKey placeKey;

    public FishItems(FishingPlugin plugin) {
        this.plugin = plugin;
        this.weightKey = new NamespacedKey(plugin, "weight");
        this.catcherKey = new NamespacedKey(plugin, "caught_by");
        this.placeKey = new NamespacedKey(plugin, "place");
    }

    /** A bare stack of the kind, without size. */
    public ItemStack base(FishKind kind) {
        if (kind.item() != null) {
            ItemStack stack = plugin.items().create(kind.item());
            if (stack != null) return stack;
        }
        Material m = kind.material() == null ? null : Material.matchMaterial(kind.material());
        return new ItemStack(m == null ? Material.COD : m);
    }

    /**
     * @param kg     NaN for unsized kinds
     * @param place  region key, "sea" or null
     */
    public ItemStack build(FishKind kind, double kg, String catcher, String place, boolean record) {
        ItemStack stack = base(kind);
        if (!kind.sized() || Double.isNaN(kg)) return stack;
        var lang = plugin.lang();
        List<Component> lore = new ArrayList<>();
        lore.add(lang.parsed("item.rarity", "rarity", lang.raw("rarity." + kind.rarity().key())));
        lore.add(lang.plain("item.size", "kg", format(kg), "cm", String.valueOf(Sizes.lengthCm(kg))));
        lore.add(lang.parsed("item.stars", "stars", stars(Sizes.stars(kind.size(), kg))));
        lore.add(lang.plain("item.caught", "player", catcher, "place", placeName(place)));
        if (record) lore.add(lang.plain("item.record"));
        stack.editMeta(meta -> {
            meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
            var pdc = meta.getPersistentDataContainer();
            pdc.set(weightKey, PersistentDataType.DOUBLE, kg);
            pdc.set(catcherKey, PersistentDataType.STRING, catcher);
            if (place != null) pdc.set(placeKey, PersistentDataType.STRING, place);
            if (Sizes.stars(kind.size(), kg) >= 4 || record) meta.setEnchantmentGlintOverride(true);
        });
        return stack;
    }

    /** The kind this stack is, or null. Plain vanilla fish count as their vanilla kind. */
    public FishKind kindOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return null;
        String id = plugin.items().idOf(stack);
        if (id != null) return plugin.kindByItem(id);
        return plugin.kindByMaterial(stack.getType());
    }

    /** The weight tag in kg, or NaN. */
    public double weightOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return Double.NaN;
        Double kg = stack.getItemMeta().getPersistentDataContainer().get(weightKey, PersistentDataType.DOUBLE);
        return kg == null ? Double.NaN : kg;
    }

    /** The kind's display name as MiniMessage, for chat placeholders. */
    public String nameOf(FishKind kind) {
        ItemStack stack = base(kind);
        if (stack.hasItemMeta() && stack.getItemMeta().hasItemName()) {
            return MiniMessage.miniMessage().serialize(stack.getItemMeta().itemName());
        }
        return "<white><lang:" + stack.getType().getItemTranslationKey() + "></white>";
    }

    public String placeName(String place) {
        if (place == null) return plugin.lang().raw("place.unknown");
        if (place.equals("sea")) return plugin.lang().raw("place.open-sea");
        return net.ucucraft.fishing.world.WaterReader.title(place);
    }

    public static String format(double kg) {
        return kg < 10 ? String.format(Locale.ROOT, "%.2f", kg) : String.format(Locale.ROOT, "%.1f", kg);
    }

    public String stars(int count) {
        String full = plugin.lang().raw("item.star-full");
        String empty = plugin.lang().raw("item.star-empty");
        return full.repeat(count) + empty.repeat(4 - count);
    }
}
