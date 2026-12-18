package net.ucucraft.fishing.catching;

import net.ucucraft.fishing.model.CatchContext;
import net.ucucraft.fishing.model.FishKind;
import net.ucucraft.fishing.model.Rod;
import org.bukkit.inventory.EquipmentSlot;

/** A fish on the hook, decided when the player reels at the bite. */
public record Outcome(FishKind kind, CatchContext context, Rod rod, EquipmentSlot hand, String stockKey) {

    /** Points of fish strength above the rod's line, 0 when the rod is strong enough. */
    public int overmatch() {
        return Math.max(0, kind.strength() - rod.line());
    }

    /** The place stored on the fish: region key, or "sea" over open sea. */
    public String place() {
        return context.region() != null ? context.region() : "sea";
    }
}
