package net.ucucraft.fishing.item;

import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.model.FishKind;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Furnace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Item behavior that is not catching: cooking a sized fish gives several portions, fishing tools
 * on vanilla vehicles (clay ball, paper) never craft or smelt as their base material, and
 * digging soil with a shovel turns up worms.
 */
public final class ItemRules implements Listener {

    private final FishingPlugin plugin;

    public ItemRules(FishingPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCook(BlockCookEvent event) {
        ItemStack source = event.getSource();
        String id = plugin.items().idOf(source);
        if (id != null && plugin.guardedItems().contains(id)) {
            event.setCancelled(true);
            return;
        }
        FishKind kind = plugin.fishItems().kindOf(source);
        if (kind == null || kind.cook() == null) return;
        Material result = Material.matchMaterial(kind.cook().result());
        if (result == null) return;
        int portions = kind.cook().portions(plugin.fishItems().weightOf(source));
        if (event instanceof FurnaceSmeltEvent && event.getBlock().getState() instanceof Furnace furnace) {
            ItemStack output = furnace.getInventory().getResult();
            if (output != null && !output.getType().isAir()) {
                if (output.getType() != result) return;
                portions = Math.max(1, Math.min(portions, output.getMaxStackSize() - output.getAmount()));
            }
        }
        event.setResult(new ItemStack(result, portions));
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (result == null || plugin.items().idOf(result) != null) return;
        var guarded = plugin.guardedItems();
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            String id = plugin.items().idOf(ingredient);
            if (id != null && guarded.contains(id)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDig(BlockBreakEvent event) {
        var worms = plugin.settings().worms();
        Block block = event.getBlock();
        var player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || !worms.blocks().contains(block.getType().name())) return;
        if (worms.shovelOnly() && !player.getInventory().getItemInMainHand().getType().name().endsWith("_SHOVEL")) return;
        var conditions = plugin.weather().conditions(block.getLocation());
        boolean rain = conditions != null ? conditions.contains("rain") : block.getWorld().hasStorm();
        double chance = worms.chance() * (rain ? worms.rainMultiplier() : 1);
        if (ThreadLocalRandom.current().nextDouble() >= chance) return;
        ItemStack worm = plugin.items().create("worms");
        if (worm != null) block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), worm);
    }
}
