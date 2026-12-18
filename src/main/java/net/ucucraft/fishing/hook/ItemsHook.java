package net.ucucraft.fishing.hook;

import net.ucucraft.items.api.CustomItems;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

/** Items owns every fish, rod and bait ID. Required: the plugin depends on UcucraftItems. */
public final class ItemsHook {

    private CustomItems api() {
        return Bukkit.getServicesManager().load(CustomItems.class);
    }

    public boolean available() {
        return api() != null;
    }

    /** A fresh stack, or null when Items has no such ID. */
    public ItemStack create(String id) {
        CustomItems api = api();
        return api == null || id == null ? null : api.create(id);
    }

    public String idOf(ItemStack item) {
        CustomItems api = api();
        return api == null ? null : api.idOf(item);
    }

    public boolean exists(String id) {
        CustomItems api = api();
        return api != null && api.ids().contains(id);
    }
}
