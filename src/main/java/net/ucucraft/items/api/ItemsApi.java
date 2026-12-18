package net.ucucraft.items.api;

import java.util.Set;

import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Create and recognise UCUCraft custom items from other plugins.
 *
 * <pre>{@code
 * ItemsApi items = Bukkit.getServicesManager().load(ItemsApi.class);
 * ItemStack hat = items.create("christmas_hat", 1);
 * }</pre>
 */
public interface ItemsApi {

    /** A fresh stack of the item, or null when no item has this id. */
    @Nullable ItemStack create(String id, int amount);

    /** The custom id of the stack, or null for vanilla and foreign items. */
    @Nullable String id(@Nullable ItemStack item);

    /** Every defined id, in config order. */
    Set<String> ids();
}
