package net.ucucraft.items.ore;

import net.ucucraft.items.api.EnderstoneOres;
import net.ucucraft.items.item.ItemFactory;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class OreBlocks implements EnderstoneOres, Listener {
    public static final List<String> MINERALS = List.of("diamond", "gold", "iron", "redstone", "coal");
    private static final Set<Material> ORES = Set.of(Material.DIAMOND_ORE, Material.GOLD_ORE, Material.IRON_ORE,
            Material.REDSTONE_ORE, Material.COAL_ORE);
    private final ItemFactory items;
    private final Plugin plugin;

    public OreBlocks(Plugin plugin, ItemFactory items) {
        this.items = items;
        this.plugin = plugin;
    }

    private String id(Material material) {
        return "enderstone_" + material.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public ItemDisplay decorate(Block block, boolean persistent) {
        ItemStack model = items.build(id(block.getType()));
        if (model == null) return null;
        return block.getWorld().spawn(block.getLocation().add(0.5, 0.5, 0.5), ItemDisplay.class, display -> {
            display.addScoreboardTag(DISPLAY_TAG);
            display.setPersistent(persistent);
            display.setItemStack(model);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setTransformationMatrix(new Matrix4f().scaling(1.004f));
            display.setBrightness(light(block));
        });
    }

    /** Lights ore displays spawned before they were given a brightness of their own. */
    @EventHandler
    public void relight(org.bukkit.event.world.EntitiesLoadEvent event) {
        relight(event.getEntities());
    }

    /** The same for chunks loaded before the plugin started listening. */
    public void relightLoaded() {
        for (var world : plugin.getServer().getWorlds()) {
            relight(world.getEntitiesByClass(ItemDisplay.class));
        }
    }

    private void relight(java.util.Collection<? extends org.bukkit.entity.Entity> entities) {
        for (var entity : entities) {
            if (entity instanceof ItemDisplay display && display.getScoreboardTags().contains(DISPLAY_TAG)
                    && display.getBrightness() == null) {
                display.setBrightness(light(display.getLocation().getBlock()));
            }
        }
    }

    /**
     * The display sits inside a solid block, where the light is zero, and would be drawn black.
     * It takes the brightest light reaching any of the block's faces instead.
     */
    private static org.bukkit.entity.Display.Brightness light(Block block) {
        int blockLight = 0, skyLight = 0;
        for (org.bukkit.block.BlockFace face : new org.bukkit.block.BlockFace[]{org.bukkit.block.BlockFace.UP,
                org.bukkit.block.BlockFace.DOWN, org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.SOUTH,
                org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.WEST}) {
            Block side = block.getRelative(face);
            blockLight = Math.max(blockLight, side.getLightFromBlocks());
            skyLight = Math.max(skyLight, side.getLightFromSky());
        }
        return new org.bukkit.entity.Display.Brightness(blockLight, skyLight);
    }

    private List<ItemDisplay> markers(Block block) {
        return List.copyOf(block.getWorld().getNearbyEntitiesByType(ItemDisplay.class,
                block.getLocation().add(0.5, 0.5, 0.5), 0.1, d -> d.getScoreboardTags().contains(DISPLAY_TAG)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void place(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (ORES.contains(block.getType()) && id(block.getType()).equals(items.idOf(event.getItemInHand()))) {
            decorate(block, true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void breakOre(BlockBreakEvent event) {
        if (!ORES.contains(event.getBlock().getType())) return;
        // Capture now, remove after the drop event (also covers creative and suppressed drops).
        for (ItemDisplay display : markers(event.getBlock())) {
            plugin.getServer().getScheduler().runTask(plugin, display::remove);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void silkDrop(BlockDropItemEvent event) {
        Material ore = event.getBlockState().getType();
        if (!ORES.contains(ore) || markers(event.getBlock()).isEmpty()) return;
        for (var drop : event.getItems()) {
            if (drop.getItemStack().getType() == ore) {
                var sample = items.build(id(ore));
                if (sample != null) {
                    sample.setAmount(drop.getItemStack().getAmount());
                    drop.setItemStack(sample);
                }
            }
        }
    }

    private void clearDestroyed(List<Block> blocks) {
        for (Block block : blocks) {
            if (ORES.contains(block.getType())) markers(block).forEach(ItemDisplay::remove);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(EntityExplodeEvent event) { clearDestroyed(event.blockList()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(BlockExplodeEvent event) { clearDestroyed(event.blockList()); }

    private boolean movesOre(List<Block> blocks) {
        return blocks.stream().anyMatch(b -> ORES.contains(b.getType()) && !markers(b).isEmpty());
    }

    @EventHandler(ignoreCancelled = true)
    public void extend(BlockPistonExtendEvent event) {
        if (movesOre(event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void retract(BlockPistonRetractEvent event) {
        if (movesOre(event.getBlocks())) event.setCancelled(true);
    }
}
