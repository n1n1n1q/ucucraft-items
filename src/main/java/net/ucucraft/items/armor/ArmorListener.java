package net.ucucraft.items.armor;

import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Stamps rebalanced armor values the moment gear is equipped. */
public final class ArmorListener implements Listener {

    private final ArmorService service;

    public ArmorListener(ArmorService service) {
        this.service = service;
    }

    @EventHandler
    public void onEquipmentChanged(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof Player player) {
            service.stampWorn(player);
            service.refreshSetEffects(player);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        service.stampWorn(event.getPlayer());
    }
}
