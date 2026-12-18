package net.ucucraft.items.recipe;

import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Keyed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Custom items ride on vanilla materials (a straw hat is a leather helmet, a thermometer a stick). A vanilla recipe
 * would treat a thermometer as a stick, and so would one of ours that asks for STICK by material. So a custom item
 * only crafts in this plugin's recipes, and only in a slot that names it by item id.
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
        Recipe recipe = event.getRecipe();
        boolean ours = recipe instanceof Keyed keyed
                && keyed.getKey().getNamespace().equals(plugin.getName().toLowerCase(java.util.Locale.ROOT));
        Set<String> named = ours ? named(recipe) : Set.of();
        for (ItemStack stack : event.getInventory().getMatrix()) {
            String id = items.idOf(stack);
            if (id != null && !named.contains(id)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    /** The custom ids a recipe asks for by item, rather than by material. */
    private Set<String> named(Recipe recipe) {
        Collection<RecipeChoice> choices = switch (recipe) {
            case ShapedRecipe shaped -> shaped.getChoiceMap().values();
            case ShapelessRecipe shapeless -> shapeless.getChoiceList();
            default -> java.util.List.of();
        };
        Set<String> ids = new HashSet<>();
        for (RecipeChoice choice : choices) {
            if (choice instanceof RecipeChoice.ExactChoice exact) {
                for (ItemStack option : exact.getChoices()) {
                    String id = items.idOf(option);
                    if (id != null) ids.add(id);
                }
            }
        }
        return ids;
    }
}
