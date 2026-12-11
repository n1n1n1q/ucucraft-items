package net.ucucraft.items.api;

import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;

/** Adds the matching ore model to a native ore block; temporary event displays are owned by the caller. */
public interface EnderstoneOres {
    String DISPLAY_TAG = "ucucraft.enderstone_ore";

    ItemDisplay decorate(Block ore, boolean persistent);
}
