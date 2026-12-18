package net.ucucraft.items.recipe;

import net.ucucraft.items.armor.ArmorService;
import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/** Registers and removes the plugin's crafting and cooking recipes (furnace, smoker, blast_furnace, campfire) from config. */
public final class RecipeManager {

    private final Plugin plugin;
    private final ItemFactory items;
    private final ArmorService armor;
    private final List<NamespacedKey> registered = new ArrayList<>();

    public RecipeManager(Plugin plugin, ItemFactory items, ArmorService armor) {
        this.plugin = plugin;
        this.items = items;
        this.armor = armor;
    }

    public void register(ConfigurationSection section) {
        unregister();
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null || !s.getBoolean("enabled", true)) {
                continue;
            }
            try {
                Recipe recipe = build(new NamespacedKey(plugin, id), s);
                if (recipe != null && Bukkit.addRecipe(recipe)) {
                    registered.add(new NamespacedKey(plugin, id));
                }
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Failed to load recipe '" + id + "': " + e.getMessage());
            }
        }
    }

    public void unregister() {
        for (NamespacedKey key : registered) {
            Bukkit.removeRecipe(key);
        }
        registered.clear();
    }

    private Recipe build(NamespacedKey key, ConfigurationSection s) {
        ItemStack result = resolveItem(s.getConfigurationSection("result"), key.getKey());
        String type = s.getString("type", "shaped").toLowerCase();
        return switch (type) {
            case "shapeless" -> shapeless(key, result, s);
            case "furnace" -> furnace(key, result, s);
            case "smoker" -> new SmokingRecipe(key, result, choice(s.get("input")),
                    (float) s.getDouble("experience", 0.1), s.getInt("cooking-time", 100));
            case "blast_furnace" -> new BlastingRecipe(key, result, choice(s.get("input")),
                    (float) s.getDouble("experience", 0.1), s.getInt("cooking-time", 100));
            case "campfire" -> new CampfireRecipe(key, result, choice(s.get("input")),
                    (float) s.getDouble("experience", 0.1), s.getInt("cooking-time", 600));
            case "shaped" -> shaped(key, result, s);
            default -> throw new IllegalArgumentException("unknown recipe type: " + type);
        };
    }

    private Recipe shapeless(NamespacedKey key, ItemStack result, ConfigurationSection s) {
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        for (Object entry : s.getList("ingredients", List.of())) {
            recipe.addIngredient(choice(entry));
        }
        return recipe;
    }

    private Recipe shaped(NamespacedKey key, ItemStack result, ConfigurationSection s) {
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(s.getStringList("shape").toArray(new String[0]));
        ConfigurationSection ingredients = s.getConfigurationSection("ingredients");
        if (ingredients != null) {
            for (String symbol : ingredients.getKeys(false)) {
                recipe.setIngredient(symbol.charAt(0), choice(ingredients.get(symbol)));
            }
        }
        return recipe;
    }

    private Recipe furnace(NamespacedKey key, ItemStack result, ConfigurationSection s) {
        RecipeChoice input = choice(s.get("input"));
        float experience = (float) s.getDouble("experience", 0.1);
        int cookingTime = s.getInt("cooking-time", 200);
        return new FurnaceRecipe(key, result, input, experience, cookingTime);
    }

    /** Resolves an ingredient reference into a RecipeChoice. */
    @SuppressWarnings("unchecked")
    private RecipeChoice choice(Object raw) {
        if (raw instanceof String materialName) {
            return new RecipeChoice.MaterialChoice(material(materialName));
        }
        if (raw instanceof ConfigurationSection cs) {
            return choiceFromMap(cs.getString("item"), cs.getString("material"));
        }
        if (raw instanceof java.util.Map<?, ?> map) {
            Object item = map.get("item");
            Object mat = map.get("material");
            return choiceFromMap(item == null ? null : item.toString(),
                    mat == null ? null : mat.toString());
        }
        throw new IllegalArgumentException("invalid ingredient: " + raw);
    }

    private RecipeChoice choiceFromMap(String itemId, String materialName) {
        if (itemId != null) {
            ItemStack template = items.build(itemId);
            if (template == null) {
                throw new IllegalArgumentException("unknown item id: " + itemId);
            }
            return new RecipeChoice.ExactChoice(template);
        }
        return new RecipeChoice.MaterialChoice(material(materialName));
    }

    /** Resolves a result reference into an ItemStack (defaults to the recipe id). */
    private ItemStack resolveItem(ConfigurationSection s, String defaultItemId) {
        String itemId = defaultItemId;
        String materialName = null;
        int amount = 1;
        if (s != null) {
            itemId = s.getString("item", s.contains("material") ? null : defaultItemId);
            materialName = s.getString("material");
            amount = s.getInt("amount", 1);
        }
        ItemStack result;
        if (materialName != null) {
            result = new ItemStack(material(materialName));
        } else {
            result = items.build(itemId);
            if (result == null) {
                throw new IllegalArgumentException("unknown result item id: " + itemId);
            }
            armor.stamp(result);
        }
        result.setAmount(amount);
        return result;
    }

    private Material material(String name) {
        Material material = Material.matchMaterial(name == null ? "" : name);
        if (material == null) {
            throw new IllegalArgumentException("unknown material: " + name);
        }
        return material;
    }
}
