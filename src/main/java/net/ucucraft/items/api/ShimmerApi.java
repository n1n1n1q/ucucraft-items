package net.ucucraft.items.api;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;

/**
 * Public API for the shimmer liquid block: a block that levitates any player
 * who steps (or jumps) into it.
 *
 * <p>Obtain an instance from the Bukkit services manager:
 * <pre>{@code
 * ShimmerApi shimmer = Bukkit.getServicesManager().load(ShimmerApi.class);
 * }</pre>
 */
public interface ShimmerApi {

    /**
     * Marks the block at the given location as shimmer, turning it into the
     * configured shimmer liquid.
     *
     * @return {@code true} if the block was newly registered as shimmer
     */
    boolean addShimmer(Location location);

    /**
     * Removes the shimmer marking at the given location and clears the block.
     *
     * @return {@code true} if a shimmer block was present and removed
     */
    boolean removeShimmer(Location location);

    /** Returns whether the block at the given location is a shimmer block. */
    boolean isShimmer(Location location);

    /** Returns an immutable snapshot of every registered shimmer block location. */
    Collection<Location> shimmerBlocks();

    /** Applies the configured levitation effect to the player. */
    void applyLevitation(Player player);
}
