package net.ucucraft.fishing.command;

import net.ucucraft.fishing.FishingPlugin;
import net.ucucraft.fishing.catching.Outcome;
import net.ucucraft.fishing.data.Records;
import net.ucucraft.fishing.item.FishItems;
import net.ucucraft.fishing.model.Bait;
import net.ucucraft.fishing.model.CatchContext;
import net.ucucraft.fishing.model.FishKind;
import net.ucucraft.fishing.model.Habitat;
import net.ucucraft.fishing.model.Rod;
import net.ucucraft.fishing.model.Stock;
import net.ucucraft.fishing.world.WaterReader;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** {@code /fish}: the journal by default, plus help, here, records and the admin tools. */
public final class FishCommand implements TabExecutor {

    private static final List<String> PLAYER = List.of("help", "journal", "here", "records");
    private static final List<String> ADMIN = List.of("give", "stock", "test", "reload");
    private final FishingPlugin plugin;

    public FishCommand(FishingPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "journal" : args[0].toLowerCase(Locale.ROOT);
        if (ADMIN.contains(sub) && !sender.hasPermission("ucucraft.fishing.admin." + sub)) {
            plugin.lang().send(sender, "no-permission");
            return true;
        }
        switch (sub) {
            case "help" -> help(sender);
            case "journal" -> {
                if (sender instanceof Player p) plugin.journalMenu().open(p, 0);
                else help(sender);
            }
            case "here" -> here(sender);
            case "records" -> records(sender);
            case "give" -> give(sender, args);
            case "stock" -> stock(sender, args);
            case "test" -> test(sender, args);
            case "reload" -> plugin.lang().send(sender, "reloaded", "kinds", String.valueOf(plugin.reload()));
            default -> plugin.lang().send(sender, "usage");
        }
        return true;
    }

    private void help(CommandSender sender) {
        plugin.lang().send(sender, "help-header");
        for (String sub : PLAYER) plugin.lang().line(sender, "help-" + sub);
        for (String sub : ADMIN) if (sender.hasPermission("ucucraft.fishing.admin." + sub)) plugin.lang().line(sender, "help-" + sub);
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player p) return p;
        plugin.lang().send(sender, "players-only");
        return null;
    }

    private void here(CommandSender sender) {
        Player p = player(sender);
        if (p == null) return;
        var lang = plugin.lang();
        ItemStack rodStack = p.getInventory().getItemInMainHand();
        Rod rod = plugin.rodOf(rodStack);
        Bait bait = plugin.baitOf(p.getInventory().getItemInOffHand());
        var at = p.getTargetBlockExact(32, org.bukkit.FluidCollisionMode.ALWAYS);
        var location = at != null && at.getType() == org.bukkit.Material.WATER ? at.getLocation() : p.getLocation();
        CatchContext c = plugin.water().read(location, p, rodStack, rod == null ? Rod.PLAIN : rod, bait);
        Stock stock = plugin.water().stock(location);
        lang.send(p, "here.header");
        lang.line(p, "here.water", "habitat", lang.raw("habitat." + c.habitat().key()), "depth", String.valueOf(c.depth()));
        lang.line(p, "here.place", "place", plugin.fishItems().placeName(c.region() != null ? c.region() : c.habitat() == Habitat.SEA ? "sea" : null),
                "belt", c.belt() == null ? "?" : WaterReader.title(c.belt()));
        lang.line(p, "here.time", "season", c.season() == null ? "?" : lang.raw("season." + c.season()), "time", lang.raw("time." + c.time()));
        lang.line(p, "here.stock", "percent", String.valueOf((int) Math.round(stock.level() * 100)));
        if (rod != null) lang.line(p, "here.rod", "line", String.valueOf(rod.line()), "luck", String.format(Locale.ROOT, "%.1f", c.luck()));
        else lang.line(p, "here.no-rod");
        lang.line(p, "here.bait", "bait", bait == null ? lang.raw("here.none") : WaterReader.title(bait.id()));
        long kinds = plugin.table().candidates(c).size();
        lang.line(p, "here.kinds", "count", String.valueOf(kinds));
    }

    private void records(CommandSender sender) {
        plugin.lang().send(sender, "records.header");
        boolean any = false;
        for (FishKind kind : plugin.table().kinds()) {
            Records.Entry e = plugin.records().get(kind.id());
            if (e == null) continue;
            any = true;
            sender.sendMessage(plugin.lang().parsed("records.line", "fish", plugin.fishItems().nameOf(kind),
                    "kg", FishItems.format(e.kg()), "player", e.name(), "place", plugin.fishItems().placeName(e.region())));
        }
        if (!any) plugin.lang().line(sender, "records.none");
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.lang().send(sender, "usage-give");
            return;
        }
        FishKind kind = plugin.kind(args[1].toLowerCase(Locale.ROOT));
        if (kind == null) {
            plugin.lang().send(sender, "unknown-kind", "kind", args[1]);
            return;
        }
        Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : sender instanceof Player p ? p : null;
        if (target == null) {
            plugin.lang().send(sender, "unknown-player");
            return;
        }
        double kg = Double.NaN;
        if (kind.sized()) {
            try {
                kg = args.length >= 4 ? Double.parseDouble(args[3]) : kind.size().max();
            } catch (NumberFormatException e) {
                plugin.lang().send(sender, "usage-give");
                return;
            }
        }
        plugin.catches().give(target, plugin.fishItems().build(kind, kg, target.getName(), null, false));
        plugin.lang().send(sender, "given", "kind", kind.id(), "player", target.getName());
    }

    private void stock(CommandSender sender, String[] args) {
        Player p = player(sender);
        if (p == null) return;
        String key = plugin.water().stockKey(p.getLocation());
        if (args.length >= 3 && args[1].equalsIgnoreCase("set")) {
            try {
                double level = Math.clamp(Double.parseDouble(args[2]) / 100.0, 0, 1);
                plugin.stocks().put(key, new Stock(level, System.currentTimeMillis()));
            } catch (NumberFormatException e) {
                plugin.lang().send(sender, "usage-stock");
                return;
            }
        }
        plugin.lang().send(p, "stock.admin", "cell", key, "percent", String.valueOf((int) Math.round(plugin.water().stock(p.getLocation()).level() * 100)));
    }

    private void test(CommandSender sender, String[] args) {
        Player p = player(sender);
        if (p == null) return;
        FishKind kind = args.length >= 2 ? plugin.kind(args[1].toLowerCase(Locale.ROOT)) : null;
        if (kind == null) {
            plugin.lang().send(sender, "usage-test");
            return;
        }
        Rod rod = plugin.rodOf(p.getInventory().getItemInMainHand());
        CatchContext c = plugin.water().read(p.getLocation(), p, p.getInventory().getItemInMainHand(), rod == null ? Rod.PLAIN : rod, null);
        plugin.reels().start(p, null, new Outcome(kind, c, rod == null ? Rod.PLAIN : rod, EquipmentSlot.HAND, plugin.water().stockKey(p.getLocation())));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(PLAYER);
            for (String sub : ADMIN) if (sender.hasPermission("ucucraft.fishing.admin." + sub)) subs.add(sub);
            return filter(subs, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!ADMIN.contains(sub) || !sender.hasPermission("ucucraft.fishing.admin." + sub)) return List.of();
        if (args.length == 2 && (sub.equals("give") || sub.equals("test"))) {
            return filter(plugin.table().kinds().stream().map(FishKind::id).toList(), args[1]);
        }
        if (args.length == 2 && sub.equals("stock")) return filter(List.of("set"), args[1]);
        if (args.length == 3 && sub.equals("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).collect(Collectors.toList());
    }
}
