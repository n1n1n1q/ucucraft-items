package net.ucucraft.items.glider;

import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import net.ucucraft.items.config.Lang;
import net.ucucraft.items.item.ItemDef;
import net.ucucraft.items.item.ItemFactory;
import net.ucucraft.items.util.Text;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * A glider declared with {@code firework-boost: false} (the hang glider) flies on elytra physics but takes no push
 * from a firework rocket: it can only trade height for distance, never climb. The rocket stays in hand.
 */
public final class GliderListener implements Listener {

    private final ItemFactory items;
    private final Lang lang;

    public GliderListener(ItemFactory items, Lang lang) {
        this.items = items;
        this.lang = lang;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void boost(PlayerElytraBoostEvent event) {
        ItemDef def = items.def(items.idOf(event.getPlayer().getInventory().getChestplate()));
        if (def == null || def.fireworkBoost()) return;
        event.setShouldConsume(false);
        event.setCancelled(true);
        String message = lang.raw("glider-no-boost");
        if (message != null) event.getPlayer().sendActionBar(Text.parse(message));
    }
}
