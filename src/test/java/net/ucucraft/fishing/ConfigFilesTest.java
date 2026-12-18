package net.ucucraft.fishing;

import net.ucucraft.fishing.config.Settings;
import net.ucucraft.fishing.model.FishKind;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The bundled files parse cleanly and agree with each other, with the Items item IDs and with
 * the map's region keys when those sibling checkouts are present.
 */
class ConfigFilesTest {

    private static final Set<String> BELTS = Set.of("polar", "subarctic", "boreal", "cool_temperate", "temperate",
            "warm_temperate", "subtropical", "tropical");
    private static final Set<String> SEASONS = Set.of("spring", "summer", "autumn", "winter");
    private static final Set<String> TIMES = Set.of("dawn", "day", "dusk", "night");

    private static YamlConfiguration load(String name) throws IOException {
        var in = ConfigFilesTest.class.getResourceAsStream("/" + name);
        assertNotNull(in, "missing " + name);
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static Settings settings(List<String> warnings) throws IOException {
        return Settings.parse(load("config.yml"), load("fish.yml"), load("gear.yml"), load("treasure.yml"), warnings::add);
    }

    @Test
    void bundledFilesParseWithoutWarnings() throws IOException {
        List<String> warnings = new ArrayList<>();
        Settings s = settings(warnings);
        assertEquals(List.of(), warnings);
        assertEquals(load("fish.yml").getKeys(false).size(), s.fish().size());
        assertTrue(s.rods().containsKey("vanilla"));
        assertFalse(s.milestones().isEmpty());
        assertTrue(s.milestones().lastKey() <= s.fish().size(), "the last milestone is reachable");
    }

    @Test
    void kindsUseKnownKeys() throws IOException {
        Settings s = settings(new ArrayList<>());
        Set<String> ids = new HashSet<>();
        for (FishKind k : s.fish()) {
            assertTrue(ids.add(k.id()));
            assertTrue(BELTS.containsAll(k.belts()), k.id() + " belts");
            assertTrue(SEASONS.containsAll(k.seasons()), k.id() + " seasons");
            assertTrue(TIMES.containsAll(k.times()), k.id() + " times");
            if (k.sized()) assertNotNull(k.cook(), k.id() + " is sized but has no cook entry");
            if (k.cook() != null) assertTrue(k.cook().result().startsWith("COOKED_"), k.id() + " cook result");
        }
        for (var bait : s.bait().values()) {
            if (bait.fish() != null) assertTrue(ids.contains(bait.fish()), "bait " + bait.id());
        }
    }

    @Test
    void regionsExistOnTheMap() throws IOException {
        Path meta = Path.of("../ucucraft-map/world_data_meta.json");
        if (!Files.exists(meta)) return;
        Set<String> regions = new HashSet<>();
        Matcher m = Pattern.compile("\"([a-z_]+)\"").matcher(Files.readString(meta));
        while (m.find()) regions.add(m.group(1));
        Settings s = settings(new ArrayList<>());
        Set<String> unknown = new TreeSet<>();
        for (FishKind k : s.fish()) {
            for (String r : k.regions()) if (!regions.contains(r)) unknown.add(k.id() + ":" + r);
            for (String b : k.boosts().keySet()) {
                boolean known = regions.contains(b) || BELTS.contains(b) || SEASONS.contains(b) || TIMES.contains(b)
                        || Set.of("sea", "coast", "reef", "river", "lake", "swamp", "cave", "clear", "cloudy", "rain", "snow",
                        "storm", "blizzard", "fog", "windy", "heat", "cold", "volcanic_eruption", "solar_eclipse", "blood_moon",
                        "aurora", "tsunami", "earthquake", "heat_wave", "cold_snap", "sandstorm", "meteor_shower").contains(b);
                if (!known) unknown.add(k.id() + " boost " + b);
            }
        }
        for (String r : s.treasure().suppliesByRegion().keySet()) if (!regions.contains(r)) unknown.add("supply " + r);
        for (String r : s.treasure().scrollsByRegion().keySet()) if (!regions.contains(r)) unknown.add("scroll " + r);
        assertEquals(Set.of(), unknown);
    }

    @Test
    void itemIdsExistInItems() throws IOException {
        Path items = Path.of("../ucucraft-items/src/main/resources/config.yml");
        if (!Files.exists(items)) return;
        var defined = YamlConfiguration.loadConfiguration(items.toFile()).getConfigurationSection("items").getKeys(false);
        Settings s = settings(new ArrayList<>());
        Set<String> missing = new TreeSet<>();
        for (FishKind k : s.fish()) if (k.item() != null && !defined.contains(k.item())) missing.add(k.item());
        for (String rod : s.rods().keySet()) if (!rod.equals("vanilla") && !defined.contains(rod)) missing.add(rod);
        for (var bait : s.bait().values()) if (bait.item() != null && !defined.contains(bait.item())) missing.add(bait.item());
        for (String id : List.of("message_bottle", "sea_chart")) if (!defined.contains(id)) missing.add(id);
        assertEquals(Set.of(), missing);
    }
}
