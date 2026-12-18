package net.ucucraft.fishing.world;

import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.data.StockStore;
import net.ucucraft.fishing.hook.ClimateHook;
import net.ucucraft.fishing.model.Bait;
import net.ucucraft.fishing.model.CatchContext;
import net.ucucraft.fishing.model.Habitat;
import net.ucucraft.fishing.model.Rod;
import net.ucucraft.fishing.model.Stock;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Reads the water around a bobber into a {@link CatchContext}. Never loads chunks. */
public final class WaterReader {

    private final FishingPlugin plugin;

    public WaterReader(FishingPlugin plugin) {
        this.plugin = plugin;
    }

    public CatchContext read(Location at, Player player, ItemStack rodStack, Rod rod, Bait bait) {
        World world = at.getWorld();
        ClimateHook.Column column = plugin.climate().column(world, at.getBlockX(), at.getBlockZ());
        Block block = at.getBlock();
        String belt = column != null ? column.belt() : beltFromBiome(block);
        Habitat habitat = habitat(block, column, belt);
        String time = time(world);
        Set<String> conditions = conditions(at, time);
        double luck = luck(player, rodStack, rod, bait);
        return new CatchContext(habitat, depth(block), column == null ? null : column.region(), belt,
                plugin.weather().season(world), time, conditions, Set.copyOf(plugin.weather().events(at)),
                stock(at).level(), luck, bait);
    }

    public String stockKey(Location at) {
        return StockStore.key(at, plugin.settings().stocks().cellSize());
    }

    /** The current stock at a location; always full when stocks are off. */
    public Stock stock(Location at) {
        var s = plugin.settings().stocks();
        if (!s.enabled()) return Stock.full(System.currentTimeMillis());
        return plugin.stocks().get(stockKey(at), s.perHour(), s.season(plugin.weather().season(at.getWorld())));
    }

    public Habitat habitat(Block block, ClimateHook.Column column, String belt) {
        if (block.getLightFromSky() <= 3 && block.getY() < block.getWorld().getHighestBlockYAt(block.getX(), block.getZ()) - 4) {
            return Habitat.CAVE;
        }
        String biome = block.getBiome().getKey().getKey();
        if (biome.contains("river")) return Habitat.RIVER;
        if (biome.contains("swamp") || biome.contains("mangrove")) return Habitat.SWAMP;
        if (biome.contains("ocean") || biome.contains("beach") || biome.contains("shore")) {
            boolean warmBelt = "subtropical".equals(belt) || "tropical".equals(belt);
            if (biome.equals("warm_ocean") || (biome.contains("lukewarm") && warmBelt)) return Habitat.REEF;
            boolean open = column != null ? column.region() == null : biome.startsWith("deep_");
            return open ? Habitat.SEA : Habitat.COAST;
        }
        return Habitat.LAKE;
    }

    /** Water blocks below the bobber, up to 48. */
    public int depth(Block block) {
        int depth = 0;
        Block b = block;
        while (depth < 48 && b.getY() > b.getWorld().getMinHeight() && (b.getType() == Material.WATER || isWaterPlant(b.getType()))) {
            depth++;
            b = b.getRelative(0, -1, 0);
        }
        return depth;
    }

    private static boolean isWaterPlant(Material m) {
        return m == Material.KELP || m == Material.KELP_PLANT || m == Material.SEAGRASS || m == Material.TALL_SEAGRASS;
    }

    public static String time(World world) {
        long t = world.getTime() % 24000;
        if (t >= 23000 || t < 1000) return "dawn";
        if (t < 12000) return "day";
        if (t < 13500) return "dusk";
        return "night";
    }

    private Set<String> conditions(Location at, String time) {
        Set<String> fromWeather = plugin.weather().conditions(at);
        Set<String> out = new HashSet<>();
        if (fromWeather != null) {
            out.addAll(fromWeather);
        } else {
            World w = at.getWorld();
            if (w.hasStorm()) out.add("rain");
            if (w.isThundering()) out.add("storm");
            if (!w.hasStorm()) out.add("clear");
            out.add(time.equals("night") ? "night" : "day");
        }
        return out;
    }

    private static double luck(Player player, ItemStack rodStack, Rod rod, Bait bait) {
        AttributeInstance attribute = player.getAttribute(Attribute.LUCK);
        double luck = attribute == null ? 0 : attribute.getValue();
        if (rodStack != null) luck += rodStack.getEnchantmentLevel(Enchantment.LUCK_OF_THE_SEA);
        if (rod != null) luck += rod.luck();
        if (bait != null) luck += bait.luck();
        return luck;
    }

    /** Belt from vanilla biome temperature when Natural Resources is absent. */
    private static String beltFromBiome(Block block) {
        double t = block.getTemperature();
        List<String> belts = List.of("polar", "subarctic", "boreal", "cool_temperate", "temperate", "warm_temperate", "subtropical", "tropical");
        double[] upper = {0.0, 0.2, 0.35, 0.55, 0.75, 0.9, 1.5};
        for (int i = 0; i < upper.length; i++) if (t < upper[i]) return belts.get(i);
        return belts.getLast();
    }

    public static String title(String key) {
        if (key == null || key.isEmpty()) return "";
        String spaced = key.replace('_', ' ');
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1).toLowerCase(Locale.ROOT);
    }
}
