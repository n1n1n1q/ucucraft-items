package net.ucucraft.fishing;

import net.ucucraft.fishing.model.Bait;
import net.ucucraft.fishing.model.Behaviour;
import net.ucucraft.fishing.model.CatchContext;
import net.ucucraft.fishing.model.CatchTable;
import net.ucucraft.fishing.model.FishKind;
import net.ucucraft.fishing.model.Habitat;
import net.ucucraft.fishing.model.Range;
import net.ucucraft.fishing.model.Rarity;
import net.ucucraft.fishing.model.Sizes;
import net.ucucraft.fishing.model.Stock;
import net.ucucraft.fishing.model.TensionGame;
import net.ucucraft.fishing.model.Weighted;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    private static final TensionGame.Params BASE = new TensionGame.Params(0.24, 3.0, 2.2, 0.35, 0.6, 0.18, 0.16, 0.35);

    private static FishKind kind(String id, Rarity rarity, Set<Habitat> habitats, Set<String> regions, Map<String, Double> boosts, Set<String> tags) {
        return new FishKind(id, null, "COD", rarity, tags, 10, new Range(1, 10), Behaviour.STEADY, 3, 2, null,
                habitats, regions, Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), 0, boosts, 1, null);
    }

    private static CatchContext context(Habitat habitat, String region, String season, double stock, double luck, Bait bait) {
        return new CatchContext(habitat, 5, region, "temperate", season, "day", Set.of("clear"), Set.of(), stock, luck, bait);
    }

    /** Win rate of a player who holds whenever the fish is right of the zone centre. */
    private static double trackingWinRate(Behaviour behaviour, int difficulty, int overmatch) {
        int wins = 0;
        for (int seed = 0; seed < 200; seed++) {
            RandomGenerator random = new SplittableRandom(seed);
            var game = new TensionGame(BASE.forFish(difficulty, overmatch, 1.0, 0.75, 0.5), behaviour, random);
            for (int i = 0; i < 20 * 60 && game.state() == TensionGame.State.PLAYING; i++) {
                game.step(0.1, game.fish() > game.zoneCenter());
            }
            if (game.state() == TensionGame.State.WON) wins++;
        }
        return wins / 200.0;
    }

    private static double idleWinRate(Behaviour behaviour, int difficulty) {
        int wins = 0;
        for (int seed = 0; seed < 200; seed++) {
            var game = new TensionGame(BASE.forFish(difficulty, 0, 1.0, 0.75, 0.5), behaviour, new SplittableRandom(seed));
            for (int i = 0; i < 20 * 60 && game.state() == TensionGame.State.PLAYING; i++) game.step(0.1, false);
            if (game.state() == TensionGame.State.WON) wins++;
        }
        return wins / 200.0;
    }

    @Test
    void attentivePlayerLandsAnEasyFish() {
        assertTrue(trackingWinRate(Behaviour.STEADY, 3, 0) > 0.85, "steady difficulty 3");
        assertTrue(trackingWinRate(Behaviour.DARTER, 4, 0) > 0.6, "darter difficulty 4");
    }

    @Test
    void doingNothingLosesTheFish() {
        for (Behaviour b : Behaviour.values()) assertTrue(idleWinRate(b, 5) < 0.25, b + " idle");
    }

    @Test
    void hardFishAndWeakLineAreHarder() {
        assertTrue(trackingWinRate(Behaviour.THRASHER, 9, 0) < trackingWinRate(Behaviour.THRASHER, 3, 0));
        assertTrue(trackingWinRate(Behaviour.STEADY, 5, 1) < trackingWinRate(Behaviour.STEADY, 5, 0));
    }

    @Test
    void gameEnds() {
        var game = new TensionGame(BASE, Behaviour.SINKER, new SplittableRandom(1));
        for (int i = 0; i < 100_000 && game.state() == TensionGame.State.PLAYING; i++) game.step(0.1, i % 7 < 3);
        assertNotEquals(TensionGame.State.PLAYING, game.state());
        assertEquals(game.state(), game.step(0.1, true), "finished games stay finished");
    }

    @Test
    void filtersBindOnlyWhenKnown() {
        var river = kind("trout", Rarity.COMMON, Set.of(Habitat.RIVER), Set.of(), Map.of(), Set.of());
        var regional = kind("carp", Rarity.COMMON, Set.of(), Set.of("aurum"), Map.of(), Set.of());
        assertTrue(river.matches(context(Habitat.RIVER, null, null, 1, 0, null)));
        assertFalse(river.matches(context(Habitat.COAST, null, null, 1, 0, null)));
        assertTrue(regional.matches(context(Habitat.LAKE, "aurum", null, 1, 0, null)));
        assertFalse(regional.matches(context(Habitat.LAKE, null, null, 1, 0, null)), "region-bound kinds need a known region");
        var winter = new FishKind("w", null, "COD", Rarity.COMMON, Set.of(), 1, null, Behaviour.STEADY, 1, 1, null,
                Set.of(), Set.of(), Set.of(), Set.of("winter"), Set.of(), Set.of(), Set.of(), 0, Map.of(), 1, null);
        assertTrue(winter.matches(context(Habitat.LAKE, null, null, 1, 0, null)), "unknown season does not filter");
        assertFalse(winter.matches(context(Habitat.LAKE, null, "summer", 1, 0, null)));
    }

    @Test
    void boostsBaitLuckAndStockShapeWeights() {
        var common = kind("c", Rarity.COMMON, Set.of(), Set.of(), Map.of(), Set.of());
        var legend = kind("l", Rarity.LEGENDARY, Set.of(), Set.of(), Map.of("winter", 3.0), Set.of("predator"));
        var table = new CatchTable(List.of(common, legend), 0.15, 0.6);
        double plain = table.weightOf(legend, context(Habitat.SEA, null, "summer", 1, 0, null));
        assertEquals(10, plain, 1e-9);
        assertEquals(30, table.weightOf(legend, context(Habitat.SEA, null, "winter", 1, 0, null)), 1e-9);
        var bait = new Bait("sprat", null, "sprat", null, 1, 0, 1, Map.of("predator", 2.0));
        assertEquals(20, table.weightOf(legend, context(Habitat.SEA, null, "summer", 1, 0, bait)), 1e-9);
        assertTrue(table.weightOf(legend, context(Habitat.SEA, null, "summer", 1, 3, null)) > plain, "luck lifts rare tiers");
        assertEquals(10, table.weightOf(common, context(Habitat.SEA, null, "summer", 0.2, 3, null)), 1e-9, "common is untouched by luck and stock");
        assertTrue(table.weightOf(legend, context(Habitat.SEA, null, "summer", 0.2, 0, null)) < plain * 0.1, "a low stock hides rare fish");
    }

    @Test
    void weightedPickAndRange() {
        var entries = List.of(new Weighted.Entry<>("a", 1.0), new Weighted.Entry<>("b", 0.0), new Weighted.Entry<>("c", 3.0));
        assertEquals("a", Weighted.pick(entries, 0.0));
        assertEquals("c", Weighted.pick(entries, 0.3));
        assertEquals("c", Weighted.pick(entries, 0.999));
        assertNull(Weighted.pick(List.of(new Weighted.Entry<>("x", 0.0)), 0.5));
        assertEquals(new Range(1, 3), Range.parse("1-3"));
        assertEquals(new Range(0.2, 1.5), Range.parse("0.2-1.5"));
        assertEquals(new Range(4, 4), Range.parse("4"));
    }

    @Test
    void sizesSkewLightAndStarTheTop() {
        Range range = new Range(10, 110);
        assertEquals(10, Sizes.roll(range, 0, 2.4, 0));
        assertEquals(110, Sizes.roll(range, 1, 2.4, 0));
        assertTrue(Sizes.roll(range, 0.5, 2.4, 0) < 60, "median sits in the light half");
        assertTrue(Sizes.roll(range, 0.5, 2.4, 1) > Sizes.roll(range, 0.5, 2.4, 0), "size bonus helps");
        assertEquals(1, Sizes.stars(range, 20));
        assertEquals(2, Sizes.stars(range, 70));
        assertEquals(3, Sizes.stars(range, 100));
        assertEquals(4, Sizes.stars(range, 109));
        var cook = new FishKind.Cook("COOKED_COD", 2, 5);
        assertEquals(1, cook.portions(0.3));
        assertEquals(3, cook.portions(5));
        assertEquals(5, cook.portions(400));
        assertEquals(1, cook.portions(Double.NaN));
    }

    @Test
    void stockDrainsAndRegrows() {
        long t0 = 1_000_000;
        Stock s = Stock.full(t0).take(10, 40, t0);
        assertEquals(0.75, s.level(), 1e-9);
        assertEquals(0.75 + 0.08 * 2 * 1.5, s.at(t0 + 2 * 3_600_000L, 0.08, 1.5).level(), 1e-9);
        assertEquals(1, s.at(t0 + 100 * 3_600_000L, 0.08, 1).level(), 1e-9);
        assertEquals(0, s.take(1000, 40, t0).level(), 1e-9);
        assertEquals(3, new Stock(0, t0).waitFactor(2), 1e-9);
    }
}
