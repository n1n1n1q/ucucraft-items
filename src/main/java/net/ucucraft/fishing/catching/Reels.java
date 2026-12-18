package net.ucucraft.fishing.catching;

import net.ucucraft.fishing.ActionBars;
import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.model.Rarity;
import net.ucucraft.fishing.model.TensionGame;
import org.bukkit.Input;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Running tension-bar fights, one per player. The hook stays in the water while the fight runs;
 * the bar is drawn on the action bar every few ticks and read from the held reel key.
 */
public final class Reels implements Listener {

    private static final String[] RARITY_COLOR = {"white", "green", "aqua", "light_purple", "gold"};

    private final class Reel {
        final Player player;
        final FishHook hook;
        final Outcome outcome;
        final TensionGame game;
        final long deadline;
        boolean holding;
        BukkitTask task;

        Reel(Player player, FishHook hook, Outcome outcome, TensionGame game, long deadline) {
            this.player = player;
            this.hook = hook;
            this.outcome = outcome;
            this.game = game;
            this.deadline = deadline;
        }
    }

    private final FishingPlugin plugin;
    private final Map<UUID, Reel> reels = new HashMap<>();

    public Reels(FishingPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean active(Player player) {
        return reels.containsKey(player.getUniqueId());
    }

    /** Starts a fight. {@code hook} may be null for an admin test. */
    public void start(Player player, FishHook hook, Outcome outcome) {
        stop(player);
        var m = plugin.settings().minigame();
        var b = m.base();
        var params = new TensionGame.Params(outcome.rod().zone(), b.lift(), b.gravity(), b.fishSpeed(), b.jump(), b.gain(), b.loss(), b.start())
                .forFish(outcome.kind().difficulty(), outcome.overmatch(), outcome.rod().reel(), m.overmatchZone(), m.overmatchLoss());
        var game = new TensionGame(params, outcome.kind().behaviour(), ThreadLocalRandom.current());
        Reel reel = new Reel(player, hook, outcome, game, System.currentTimeMillis() + m.timeoutSeconds() * 1000L);
        reel.holding = held(player.getCurrentInput());
        if (hook != null) hook.setWaitTime(20 * 600, 20 * 600);
        reels.put(player.getUniqueId(), reel);
        double dt = m.periodTicks() / 20.0;
        reel.task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> tick(reel, dt), 1, m.periodTicks());
        plugin.lang().send(player, plugin.settings().minigame().input().equals("sneak") ? "reel.start-sneak" : "reel.start-jump");
    }

    private boolean held(Input input) {
        return plugin.settings().minigame().input().equals("sneak") ? input.isSneak() : input.isJump();
    }

    private void tick(Reel reel, double dt) {
        Player p = reel.player;
        boolean hookGone = reel.hook != null && (!reel.hook.isValid() || !reel.hook.getWorld().equals(p.getWorld())
                || reel.hook.getLocation().distanceSquared(p.getLocation()) > 48 * 48);
        if (!p.isOnline() || p.isDead() || hookGone || System.currentTimeMillis() > reel.deadline) {
            end(reel);
            plugin.catches().escaped(p, reel.outcome, plugin.settings().minigame().loseBaitOnEscape());
            return;
        }
        TensionGame.State state = reel.game.step(dt, reel.holding);
        if (state == TensionGame.State.WON) {
            end(reel);
            var stack = plugin.catches().land(p, reel.outcome);
            plugin.catches().deliver(p, reel.hook == null ? null : reel.hook.getLocation(), stack, plugin.catches().xp(reel.outcome.kind()));
            p.damageItemStack(reel.outcome.hand(), 1);
            plugin.catches().sound(p, plugin.settings().minigame().winSound());
        } else if (state == TensionGame.State.LOST) {
            end(reel);
            plugin.catches().escaped(p, reel.outcome, plugin.settings().minigame().loseBaitOnEscape());
        } else {
            ActionBars.send(plugin, p, render(reel), 600);
        }
    }

    private net.kyori.adventure.text.Component render(Reel reel) {
        int cells = plugin.settings().minigame().cells();
        TensionGame g = reel.game;
        int fishCell = Math.min(cells - 1, (int) (g.fish() * cells));
        Rarity rarity = reel.outcome.kind().rarity();
        String fishColor = g.inside() ? "green" : RARITY_COLOR[rarity.ordinal()];
        StringBuilder track = new StringBuilder();
        for (int i = 0; i < cells; i++) {
            double pos = (i + 0.5) / cells;
            boolean zone = Math.abs(pos - g.zoneCenter()) <= g.zoneWidth() / 2;
            if (i == fishCell) track.append('<').append(fishColor).append("><b>◆</b></").append(fishColor).append('>');
            else if (zone) track.append("<green>▮</green>");
            else track.append("<dark_gray>▬</dark_gray>");
        }
        int filled = (int) Math.round(g.progress() * 10);
        String meterColor = g.progress() < 0.3 ? "red" : g.progress() < 0.7 ? "yellow" : "green";
        String meter = "<" + meterColor + ">" + "▰".repeat(filled) + "</" + meterColor + "><dark_gray>" + "▱".repeat(10 - filled) + "</dark_gray>";
        return plugin.lang().parsed("reel.bar", "track", track.toString(), "meter", meter);
    }

    private void end(Reel reel) {
        reels.remove(reel.player.getUniqueId());
        if (reel.task != null) reel.task.cancel();
        if (reel.hook != null && reel.hook.isValid()) reel.hook.remove();
        ActionBars.clear(plugin, reel.player);
    }

    /** The player gave up (reeled in early): the fish escapes. */
    public void giveUp(Player player) {
        Reel reel = reels.get(player.getUniqueId());
        if (reel == null) return;
        end(reel);
        plugin.catches().escaped(player, reel.outcome, plugin.settings().minigame().loseBaitOnEscape());
    }

    /** Ends silently, without consequences. */
    public void stop(Player player) {
        Reel reel = reels.get(player.getUniqueId());
        if (reel != null) end(reel);
    }

    public void cancelAll() {
        for (Reel reel : reels.values().toArray(Reel[]::new)) end(reel);
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        Reel reel = reels.get(event.getPlayer().getUniqueId());
        if (reel != null) reel.holding = held(event.getInput());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer());
    }
}
