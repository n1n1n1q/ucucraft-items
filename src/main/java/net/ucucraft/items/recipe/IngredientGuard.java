package net.ucucraft.items.recipe;

import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Keyed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Custom items ride on vanilla materials (a straw hat is a leather helmet, a thermometer a stick).
 * Only this plugin's recipes may take them: a vanilla recipe would treat a thermometer as a stick.
 */
public final class IngredientGuard implements Listener {

    private final Plugin plugin;
    private final ItemFactory items;

    public IngredientGuard(Plugin plugin, ItemFactory items) {
        this.plugin = plugin;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void preview(PrepareItemCraftEvent event) {
        if (event.getRecipe() instanceof Keyed keyed && keyed.getKey().getNamespace().equals(plugin.getName().toLowerCase(java.util.Locale.ROOT))) return;
        for (ItemStack stack : event.getInventory().getMatrix()) {
            if (items.idOf(stack) != null) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }
}
