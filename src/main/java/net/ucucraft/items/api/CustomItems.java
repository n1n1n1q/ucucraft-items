package net.ucucraft.items.api;

import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Builds and identifies the custom items defined in the Items config. Other plugins own the
 * behavior of an item (Fishing for fish, rods and bait) while Items owns its ID, base material,
 * name and model. Registered with Bukkit's ServicesManager:
 * {@code Bukkit.getServicesManager().load(CustomItems.class)}.
 */
public interface CustomItems {

    /** A fresh stack of one, or null when no item has this ID. */
    @Nullable ItemStack create(String id);

    /** The {@code ucucraftitems:item_id} tag of the stack, or null for any other item. */
    @Nullable String idOf(@Nullable ItemStack item);

    /** Every loaded item ID. */
    Set<String> ids();
}
