package net.ucucraft.fishing.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.data.Journals;
import net.ucucraft.fishing.data.Records;
import net.ucucraft.fishing.item.FishItems;
import net.ucucraft.fishing.model.FishKind;
import net.ucucraft.fishing.model.Habitat;
import net.ucucraft.fishing.world.WaterReader;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The field journal: one slot per kind in fish.yml order. Caught kinds show the fish with the
 * player's count and best weight and the server record; unknown kinds show where to look.
 */
public final class JournalMenu implements Listener {

    private static final int PAGE = 45;

    private record Holder(int page) implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private final FishingPlugin plugin;

    public JournalMenu(FishingPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, int page) {
        List<FishKind> kinds = plugin.table().kinds();
        int pages = Math.max(1, (kinds.size() + PAGE - 1) / PAGE);
        page = Math.clamp(page, 0, pages - 1);
        Journals.Journal journal = plugin.journals().get(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(new Holder(page), 54,
                plugin.lang().plain("journal.title", "found", String.valueOf(journal.discovered()), "total", String.valueOf(kinds.size())));
        for (int i = 0; i < PAGE && page * PAGE + i < kinds.size(); i++) {
            FishKind kind = kinds.get(page * PAGE + i);
            Journals.Journal.Entry entry = journal.entry(kind.id());
            inv.setItem(i, entry == null ? unknown(kind) : known(kind, entry));
        }
        inv.setItem(49, summary(journal, kinds.size()));
        if (page > 0) inv.setItem(45, button(Material.ARROW, "journal.previous"));
        if (page < pages - 1) inv.setItem(53, button(Material.ARROW, "journal.next"));
        player.openInventory(inv);
    }

    private ItemStack known(FishKind kind, Journals.Journal.Entry entry) {
        ItemStack stack = plugin.fishItems().base(kind);
        var lang = plugin.lang();
        List<Component> lore = new ArrayList<>();
        lore.add(lang.parsed("item.rarity", "rarity", lang.raw("rarity." + kind.rarity().key())));
        lore.add(lang.plain("journal.count", "count", String.valueOf(entry.count())));
        if (!Double.isNaN(entry.best())) lore.add(lang.plain("journal.best", "kg", FishItems.format(entry.best())));
        Records.Entry record = plugin.records().get(kind.id());
        if (record != null) lore.add(lang.plain("journal.record", "kg", FishItems.format(record.kg()), "player", record.name()));
        lore.addAll(hints(kind));
        stack.editMeta(meta -> meta.lore(plain(lore)));
        stack.setAmount(1);
        return stack;
    }

    private ItemStack unknown(FishKind kind) {
        ItemStack stack = new ItemStack(Material.GRAY_DYE);
        var lang = plugin.lang();
        List<Component> lore = new ArrayList<>();
        lore.add(lang.parsed("item.rarity", "rarity", lang.raw("rarity." + kind.rarity().key())));
        lore.addAll(hints(kind));
        stack.editMeta(meta -> {
            meta.displayName(lang.plain("journal.unknown").decoration(TextDecoration.ITALIC, false));
            meta.lore(plain(lore));
        });
        return stack;
    }

    /** Where and when the kind bites, as far as the journal tells. */
    private List<Component> hints(FishKind kind) {
        var lang = plugin.lang();
        List<Component> out = new ArrayList<>();
        if (!kind.habitats().isEmpty()) {
            out.add(lang.plain("journal.waters", "list", kind.habitats().stream()
                    .map(h -> lang.raw("habitat." + h.key())).collect(Collectors.joining(", "))));
        }
        if (!kind.regions().isEmpty()) out.add(lang.plain("journal.regions", "list", titles(kind.regions())));
        if (!kind.seasons().isEmpty()) out.add(lang.plain("journal.seasons", "list", kind.seasons().stream()
                .map(s -> lang.raw("season." + s)).collect(Collectors.joining(", "))));
        if (!kind.times().isEmpty()) out.add(lang.plain("journal.times", "list", kind.times().stream()
                .map(t -> lang.raw("time." + t)).collect(Collectors.joining(", "))));
        if (!kind.conditions().isEmpty() || !kind.events().isEmpty()) out.add(lang.plain("journal.special"));
        if (kind.minDepth() >= plugin.settings().catching().deepDepth() || kind.habitats().equals(java.util.Set.of(Habitat.SEA))) {
            out.add(lang.plain("journal.deep"));
        }
        out.add(lang.plain("journal.strength", "strength", String.valueOf(kind.strength())));
        return out;
    }

    private ItemStack summary(Journals.Journal journal, int total) {
        ItemStack stack = new ItemStack(Material.BOOK);
        var lang = plugin.lang();
        Integer next = plugin.settings().milestones().higherKey(journal.discovered());
        stack.editMeta(meta -> {
            meta.displayName(lang.plain("journal.summary", "found", String.valueOf(journal.discovered()), "total", String.valueOf(total))
                    .decoration(TextDecoration.ITALIC, false));
            if (next != null) {
                meta.lore(plain(List.of(lang.plain("journal.next-milestone", "count", String.valueOf(next),
                        "rolls", String.valueOf(plugin.settings().milestones().get(next))))));
            }
        });
        return stack;
    }

    private ItemStack button(Material material, String key) {
        ItemStack stack = new ItemStack(material);
        stack.editMeta(meta -> meta.displayName(plugin.lang().plain(key).decoration(TextDecoration.ITALIC, false)));
        return stack;
    }

    private static String titles(java.util.Collection<String> keys) {
        return keys.stream().map(WaterReader::title).collect(Collectors.joining(", "));
    }

    private static List<Component> plain(List<Component> lines) {
        return lines.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getWhoClicked() instanceof Player player) {
            if (event.getRawSlot() == 45 && event.getCurrentItem() != null) open(player, holder.page() - 1);
            if (event.getRawSlot() == 53 && event.getCurrentItem() != null) open(player, holder.page() + 1);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) event.setCancelled(true);
    }
}
