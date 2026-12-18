package net.ucucraft.items.shimmer;

import net.ucucraft.items.UcucraftItemsPlugin;
import net.ucucraft.items.api.ShimmerApi;
import net.ucucraft.items.api.ShimmerDissolveEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;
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
 * step into them. Backs {@link ShimmerApi}. Runs a background task that takes
 * thrown items apart (firing {@link ShimmerDissolveEvent}) and floats the rest to the surface.
 */
public final class ShimmerService implements ShimmerApi {

    private final UcucraftItemsPlugin plugin;
    private final File storageFile;
    private final Set<Location> blocks = ConcurrentHashMap.newKeySet();
    private final NamespacedKey settledKey;

    private Material material = Material.WATER;
    private int levitationDuration = 100;
    private int levitationAmplifier = 0;
    private BukkitTask tickTask;

    public ShimmerService(UcucraftItemsPlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "shimmer.yml");
        this.settledKey = new NamespacedKey(plugin, "shimmered");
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
                if (!itemEntity.isValid() || itemEntity.isDead() || !isShimmer(itemEntity.getLocation())) {
                    continue;
                }
                if (!settled(itemEntity) && dissolve(itemEntity)) {
                    continue;
                }
                Vector vel = itemEntity.getVelocity();
                vel.setY(0.3);
                itemEntity.setVelocity(vel);
            }
        }
    }

    /**
     * Takes the item apart: crafted items into their ingredients (scaled by durability), items
     * without a recipe are washed of enchantments and trim. Returns false if shimmer has nothing
     * to do with it.
     */
    private boolean dissolve(Item itemEntity) {
        ItemStack stack = itemEntity.getItemStack();
        Uncraft uncraft = uncraft(stack);
        boolean magic = hasMagic(stack);
        if (uncraft == null && !magic) {
            return false;
        }
        double durability = durabilityRatio(stack);
        List<ItemStack> drops = new ArrayList<>();
        ItemStack remainder;
        if (uncraft != null) {
            for (ItemStack ing : uncraft.ingredients()) {
                int amount = (int) Math.floor(durability * ing.getAmount() * uncraft.crafts());
                if (amount > 0) {
                    drops.add(ing.asQuantity(amount));
                }
            }
            int left = stack.getAmount() - uncraft.crafts() * uncraft.resultAmount();
            remainder = left > 0 ? stack.asQuantity(left) : null;
        } else {
            remainder = strip(stack);
        }
        ShimmerDissolveEvent event = new ShimmerDissolveEvent(itemEntity, stack.clone(), drops, remainder, durability);
        Bukkit.getPluginManager().callEvent(event);

        Location top = findTopOfShimmerColumn(itemEntity.getLocation()).toCenterLocation();
        World world = itemEntity.getWorld();
        for (ItemStack drop : event.getDrops()) {
            if (drop != null && !drop.getType().isAir() && drop.getAmount() > 0) {
                settle(world.dropItem(top, drop));
            }
        }
        if (event.getRemainder() != null && !event.getRemainder().getType().isAir()) {
            settle(world.dropItem(top, event.getRemainder()));
        }
        itemEntity.remove();
        return true;
    }

    /** Whatever shimmer has already handled floats instead of coming apart again. */
    private void settle(Item item) {
        item.getPersistentDataContainer().set(settledKey, PersistentDataType.BYTE, (byte) 1);
    }

    private boolean settled(Item item) {
        return item.getPersistentDataContainer().has(settledKey, PersistentDataType.BYTE);
    }

    private static double durabilityRatio(ItemStack stack) {
        if (!(stack.getItemMeta() instanceof Damageable damageable)) {
            return 1.0;
        }
        int max = damageable.hasMaxDamage() ? damageable.getMaxDamage() : stack.getType().getMaxDurability();
        return max > 0 ? Math.clamp((double) (max - damageable.getDamage()) / max, 0.0, 1.0) : 1.0;
    }

    /** Enchantments other than curses, stored enchantments or an armor trim. */
    private static boolean hasMagic(ItemStack stack) {
        if (!stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta.getEnchants().keySet().stream().anyMatch(e -> !e.isCursed())) {
            return true;
        }
        if (meta instanceof EnchantmentStorageMeta stored
                && stored.getStoredEnchants().keySet().stream().anyMatch(e -> !e.isCursed())) {
            return true;
        }
        return meta instanceof ArmorMeta armor && armor.hasTrim();
    }

    /** A copy without its enchantments and trim. Curses cling. A washed-out enchanted book is a book again. */
    private static ItemStack strip(ItemStack stack) {
        ItemStack copy = stack.clone();
        ItemMeta meta = copy.getItemMeta();
        for (Enchantment enchantment : List.copyOf(meta.getEnchants().keySet())) {
            if (!enchantment.isCursed()) {
                meta.removeEnchant(enchantment);
            }
        }
        if (meta instanceof EnchantmentStorageMeta stored) {
            for (Enchantment enchantment : List.copyOf(stored.getStoredEnchants().keySet())) {
                if (!enchantment.isCursed()) {
                    stored.removeStoredEnchant(enchantment);
                }
            }
            if (!stored.hasStoredEnchants() && copy.getType() == Material.ENCHANTED_BOOK) {
                return new ItemStack(Material.BOOK, copy.getAmount());
            }
        }
        if (meta instanceof ArmorMeta armor) {
            armor.setTrim(null);
        }
        copy.setItemMeta(meta);
        return copy;
    }

    private record Uncraft(List<ItemStack> ingredients, int resultAmount, int crafts) {
    }

    /**
     * The recipe shimmer reverses: crafting recipes before smelting and stonecutting, and only one
     * whose output fits in the stack. A recipe that makes 9 ingots from a block needs 9 ingots to
     * give the block back, so no recipe pair turns one item into more.
     */
    private Uncraft uncraft(ItemStack item) {
        List<Recipe> recipes = new ArrayList<>(Bukkit.getRecipesFor(item));
        recipes.sort(java.util.Comparator.comparingInt(r -> isCrafting(r) ? 0 : 1));
        for (Recipe recipe : recipes) {
            int resultAmount = Math.max(1, recipe.getResult().getAmount());
            if (resultAmount > item.getAmount()) {
                continue;
            }
            List<ItemStack> ingredients = getIngredients(recipe);
            if (ingredients == null) {
                continue;
            }
            Map<String, ItemStack> grouped = new java.util.LinkedHashMap<>();
            for (ItemStack ing : ingredients) {
                grouped.merge(getIngredientKey(ing), ing.clone(),
                        (a, b) -> a.asQuantity(a.getAmount() + b.getAmount()));
            }
            return new Uncraft(List.copyOf(grouped.values()), resultAmount, item.getAmount() / resultAmount);
        }
        return null;
    }

    private static boolean isCrafting(Recipe recipe) {
        return recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe
                || recipe instanceof org.bukkit.inventory.SmithingTransformRecipe;
    }

    private List<ItemStack> getIngredients(Recipe recipe) {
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
        } else if (recipe instanceof org.bukkit.inventory.SmithingTransformRecipe transform) {
            for (RecipeChoice choice : new RecipeChoice[] {transform.getTemplate(), transform.getBase(), transform.getAddition()}) {
                ItemStack choiceItem = choice == null ? null : getChoiceItem(choice);
                if (choiceItem != null) {
                    ingredients.add(choiceItem);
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
