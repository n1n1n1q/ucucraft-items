package net.ucucraft.items.shimmer;

import net.ucucraft.items.UcucraftItemsPlugin;
import net.ucucraft.items.api.ShimmerApi;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks shimmer liquid blocks, persists them, and levitates players who
 * step into them. Backs {@link ShimmerApi}. Runs a background task to uncraft
 * items thrown into shimmer and float entities to the surface.
 */
public final class ShimmerService implements ShimmerApi {

    private final UcucraftItemsPlugin plugin;
    private final File storageFile;
    private final Set<Location> blocks = ConcurrentHashMap.newKeySet();

    private Material material = Material.WATER;
    private int levitationDuration = 100;
    private int levitationAmplifier = 0;
    private BukkitTask tickTask;

    public ShimmerService(UcucraftItemsPlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "shimmer.yml");
        startTickTask();
    }

    public UcucraftItemsPlugin getPlugin() {
        return plugin;
    }

    public void configure(ConfigurationSection section) {
        if (section == null) {
            return;
        }
        Material configured = Material.matchMaterial(section.getString("material", "WATER"));
        this.material = configured != null ? configured : Material.WATER;
        this.levitationDuration = section.getInt("levitation-duration-ticks", 100);
        this.levitationAmplifier = section.getInt("levitation-amplifier", 0);
    }

    /** Loads persisted shimmer locations from disk. */
    public void load() {
        blocks.clear();
        if (!storageFile.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(storageFile);
        for (String raw : yaml.getStringList("blocks")) {
            Location location = deserialize(raw);
            if (location != null) {
                blocks.add(location);
            }
        }
    }

    /** Writes the current shimmer locations to disk. */
    public void save() {
        List<String> raw = new ArrayList<>(blocks.size());
        for (Location location : blocks) {
            raw.add(serialize(location));
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("blocks", raw);
        try {
            yaml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save shimmer blocks: " + e.getMessage());
        }
    }

    @Override
    public boolean addShimmer(Location location) {
        Location key = blockLocation(location);
        if (key == null) {
            return false;
        }
        key.getBlock().setType(material);
        if (blocks.add(key)) {
            save();
            return true;
        }
        return false;
    }

    @Override
    public boolean removeShimmer(Location location) {
        Location key = blockLocation(location);
        if (key == null || !blocks.remove(key)) {
            return false;
        }
        key.getBlock().setType(Material.AIR);
        save();
        return true;
    }

    @Override
    public boolean isShimmer(Location location) {
        Location key = blockLocation(location);
        return key != null && blocks.contains(key);
    }

    @Override
    public Collection<Location> shimmerBlocks() {
        List<Location> snapshot = new ArrayList<>(blocks.size());
        for (Location location : blocks) {
            snapshot.add(location.clone());
        }
        return List.copyOf(snapshot);
    }

    @Override
    public void applyLevitation(Player player) {
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.LEVITATION, levitationDuration, levitationAmplifier));
    }

    private void startTickTask() {
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
    }

    public void stop() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
    }

    private void tick() {
        if (blocks.isEmpty()) {
            return;
        }
        Set<World> worlds = new java.util.HashSet<>();
        for (Location loc : blocks) {
            if (loc.getWorld() != null) {
                worlds.add(loc.getWorld());
            }
        }
        for (World world : worlds) {
            for (Item itemEntity : world.getEntitiesByClass(Item.class)) {
                if (!itemEntity.isValid() || itemEntity.isDead()) {
                    continue;
                }
                Location loc = itemEntity.getLocation();
                if (isShimmer(loc)) {
                    ItemStack stack = itemEntity.getItemStack();
                    List<ItemStack> ingredients = getIngredients(stack);
                    if (ingredients != null) {
                        // Uncraft the item
                        double durabilityRatio = 1.0;
                        ItemMeta meta = stack.getItemMeta();
                        if (meta instanceof org.bukkit.inventory.meta.Damageable damageable) {
                            int maxDamage = stack.getType().getMaxDurability();
                            if (maxDamage > 0) {
                                int damage = damageable.getDamage();
                                int currentDurability = maxDamage - damage;
                                durabilityRatio = (double) currentDurability / maxDamage;
                            }
                        }

                        // Group ingredients to scale counts correctly
                        Map<String, ItemStack> grouped = new java.util.LinkedHashMap<>();
                        for (ItemStack ing : ingredients) {
                            String key = getIngredientKey(ing);
                            if (grouped.containsKey(key)) {
                                grouped.get(key).setAmount(grouped.get(key).getAmount() + ing.getAmount());
                            } else {
                                grouped.put(key, ing.clone());
                            }
                        }

                        Location topLoc = findTopOfShimmerColumn(loc);
                        // Spawn ingredients
                        for (ItemStack ing : grouped.values()) {
                            int totalRecipeAmount = ing.getAmount();
                            int finalAmount = (int) Math.floor(durabilityRatio * totalRecipeAmount * stack.getAmount());
                            if (finalAmount > 0) {
                                ItemStack resultStack = ing.clone();
                                resultStack.setAmount(finalAmount);
                                world.dropItem(topLoc, resultStack);
                            }
                        }
                        itemEntity.remove();
                    } else {
                        // Cannot be uncrafted, just push it to the top!
                        Vector vel = itemEntity.getVelocity();
                        vel.setY(0.3);
                        itemEntity.setVelocity(vel);
                    }
                }
            }
        }
    }

    private List<ItemStack> getIngredients(ItemStack item) {
        List<Recipe> recipes = Bukkit.getRecipesFor(item);
        if (recipes.isEmpty()) {
            return null;
        }
        Recipe recipe = recipes.get(0);
        List<ItemStack> ingredients = new ArrayList<>();

        if (recipe instanceof ShapedRecipe shaped) {
            Map<Character, RecipeChoice> choiceMap = shaped.getChoiceMap();
            for (String row : shaped.getShape()) {
                for (char c : row.toCharArray()) {
                    RecipeChoice choice = choiceMap.get(c);
                    if (choice != null) {
                        ItemStack choiceItem = getChoiceItem(choice);
                        if (choiceItem != null) {
                            ingredients.add(choiceItem);
                        }
                    }
                }
            }
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            for (RecipeChoice choice : shapeless.getChoiceList()) {
                ItemStack choiceItem = getChoiceItem(choice);
                if (choiceItem != null) {
                    ingredients.add(choiceItem);
                }
            }
        } else if (recipe instanceof CookingRecipe<?> cooking) {
            RecipeChoice choice = cooking.getInputChoice();
            if (choice != null) {
                ItemStack choiceItem = getChoiceItem(choice);
                if (choiceItem != null) {
                    ingredients.add(choiceItem);
                }
            }
        } else if (recipe instanceof StonecuttingRecipe stonecutting) {
            RecipeChoice choice = stonecutting.getInputChoice();
            if (choice != null) {
                ItemStack choiceItem = getChoiceItem(choice);
                if (choiceItem != null) {
                    ingredients.add(choiceItem);
                }
            }
        } else if (recipe instanceof org.bukkit.inventory.SmithingRecipe smithing) {
            if (recipe instanceof org.bukkit.inventory.SmithingTransformRecipe transform) {
                RecipeChoice template = transform.getTemplate();
                RecipeChoice base = transform.getBase();
                RecipeChoice addition = transform.getAddition();
                if (template != null) {
                    ItemStack choiceItem = getChoiceItem(template);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
                if (base != null) {
                    ItemStack choiceItem = getChoiceItem(base);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
                if (addition != null) {
                    ItemStack choiceItem = getChoiceItem(addition);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
            } else if (recipe instanceof org.bukkit.inventory.SmithingTrimRecipe trim) {
                RecipeChoice template = trim.getTemplate();
                RecipeChoice base = trim.getBase();
                RecipeChoice addition = trim.getAddition();
                if (template != null) {
                    ItemStack choiceItem = getChoiceItem(template);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
                if (base != null) {
                    ItemStack choiceItem = getChoiceItem(base);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
                if (addition != null) {
                    ItemStack choiceItem = getChoiceItem(addition);
                    if (choiceItem != null) ingredients.add(choiceItem);
                }
            }
        }

        return ingredients.isEmpty() ? null : ingredients;
    }

    private ItemStack getChoiceItem(RecipeChoice choice) {
        if (choice instanceof RecipeChoice.MaterialChoice mc) {
            if (!mc.getChoices().isEmpty()) {
                return new ItemStack(mc.getChoices().get(0));
            }
        } else if (choice instanceof RecipeChoice.ExactChoice ec) {
            if (!ec.getChoices().isEmpty()) {
                return ec.getChoices().get(0).clone();
            }
        }
        return null;
    }

    private String getIngredientKey(ItemStack item) {
        String id = plugin.items().idOf(item);
        if (id != null) {
            return "custom:" + id;
        }
        return "vanilla:" + item.getType().name();
    }

    private Location findTopOfShimmerColumn(Location start) {
        Location current = start.clone();
        World world = current.getWorld();
        if (world == null) {
            return current;
        }
        int maxHeight = world.getMaxHeight();
        while (isShimmer(current) && current.getY() < maxHeight) {
            current.add(0, 1, 0);
        }
        return current;
    }

    /** Normalizes a location to its integer block position (yaw/pitch cleared). */
    private static Location blockLocation(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return location.getBlock().getLocation();
    }

    private static String serialize(Location location) {
        return location.getWorld().getUID()
                + ";" + location.getBlockX()
                + ";" + location.getBlockY()
                + ";" + location.getBlockZ();
    }

    private static Location deserialize(String raw) {
        String[] parts = raw.split(";");
        if (parts.length != 4) {
            return null;
        }
        try {
            World world = Bukkit.getWorld(UUID.fromString(parts[0]));
            if (world == null) {
                return null;
            }
            return new Location(world,
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
