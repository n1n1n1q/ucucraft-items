package net.ucucraft.items.recipe;

import net.ucucraft.items.api.BlacksmithAccess;
import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;

public final class HammerCrafting implements Listener {
    private final ItemFactory items;

    public HammerCrafting(ItemFactory items) {
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void preview(PrepareItemCraftEvent event) {
        if (isHammer(event.getInventory().getResult()) && !allowed(event.getView().getPlayer())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void craft(CraftItemEvent event) {
        if (isHammer(event.getRecipe().getResult()) && !allowed(event.getWhoClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void automate(CrafterCraftEvent event) {
        if (isHammer(event.getResult())) {
            event.setCancelled(true);
        }
    }

    private boolean isHammer(ItemStack item) {
        return "blacksmith_hammer".equals(items.idOf(item));
    }

    private boolean allowed(HumanEntity crafter) {
        BlacksmithAccess access = Bukkit.getServicesManager().load(BlacksmithAccess.class);
        return access != null && crafter instanceof Player player && access.canForge(player);
    }
}
