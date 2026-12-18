package net.ucucraft.items.recipe;

import io.papermc.paper.event.player.PlayerPurchaseEvent;
import net.ucucraft.items.item.ItemDef;
import net.ucucraft.items.item.ItemFactory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.plugin.Plugin;

import java.util.Locale;

/**
 * The machine side of {@link IngredientGuard}. A custom item rides on a vanilla material, so a furnace would smelt
 * a newt hide as paper, burn a thermometer as a stick, a brewing stand would take a feather-based plume, and a
 * fletcher would buy it as a feather. Only this plugin's cooking recipes may take a custom item, and only items
 * with {@code fuel-ticks} burn, for exactly that long. An item with {@code vanilla-uses: true} (the fish, which
 * Fishing cooks as cod and salmon) is left alone.
 */
public final class MachineGuard implements Listener {

    private final String namespace;
    private final ItemFactory items;

    public MachineGuard(Plugin plugin, ItemFactory items) {
        this.namespace = plugin.getName().toLowerCase(Locale.ROOT);
        this.items = items;
    }

    /** A custom item the guard applies to, or null for vanilla items and those with vanilla-uses. */
    private ItemDef guarded(org.bukkit.inventory.ItemStack stack) {
        ItemDef def = items.def(items.idOf(stack));
        return def == null || def.vanillaUses() ? null : def;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void burn(FurnaceBurnEvent event) {
        ItemDef def = guarded(event.getFuel());
        if (def == null) return;
        if (def.fuelTicks() == null || def.fuelTicks() <= 0) {
            event.setCancelled(true);
            return;
        }
        event.setBurnTime(def.fuelTicks());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void smelt(FurnaceSmeltEvent event) {
        if (guarded(event.getSource()) == null) return;
        if (event.getRecipe() == null || !event.getRecipe().getKey().getNamespace().equals(namespace)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void brew(BrewEvent event) {
        if (guarded(event.getContents().getIngredient()) != null) event.setCancelled(true);
    }

    /** Most materials ride on paper, which a cartography table would take to extend a map. */
    @EventHandler(priority = EventPriority.HIGH)
    public void chart(com.destroystokyo.paper.event.inventory.PrepareResultEvent event) {
        if (!(event.getInventory() instanceof org.bukkit.inventory.CartographyInventory table)) return;
        for (org.bukkit.inventory.ItemStack stack : table.getContents()) {
            if (guarded(stack) != null) {
                event.setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void trade(PlayerPurchaseEvent event) {
        if (!(event.getPlayer().getOpenInventory().getTopInventory() instanceof MerchantInventory merchant)) return;
        if (guarded(merchant.getItem(0)) != null || guarded(merchant.getItem(1)) != null) {
            event.setCancelled(true);
        }
    }
}
