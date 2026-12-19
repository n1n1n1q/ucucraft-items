package net.ucucraft.fishing.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Chooses the fish on the hook. A kind's chance is its base weight times its matching boosts,
 * the bait's pull and a rarity factor: luck raises each tier above common by
 * {@code luckPerTier × tier}, and a depleted stock lowers it by {@code stock^(stockExponent × tier)}.
 */
public final class CatchTable {

    private final List<FishKind> kinds;
    private final double luckPerTier;
    private final double stockExponent;

    public CatchTable(List<FishKind> kinds, double luckPerTier, double stockExponent) {
        this.kinds = List.copyOf(kinds);
        this.luckPerTier = luckPerTier;
        this.stockExponent = stockExponent;
    }

    public List<FishKind> kinds() {
        return kinds;
    }

    public double weightOf(FishKind kind, CatchContext c) {
        if (!kind.matches(c)) return 0;
        double w = kind.weight();
        for (var boost : kind.boosts().entrySet()) {
            if (c.has(boost.getKey())) w *= boost.getValue();
        }
        if (c.bait() != null) w *= c.bait().multiplier(kind);
        int tier = kind.rarity().ordinal();
        w *= Math.max(0.05, 1 + c.luck() * luckPerTier * tier);
        w *= Math.pow(Math.clamp(c.stock(), 0.05, 1.0), stockExponent * tier);
        return w;
    }

    /** Every kind that can bite here with its weight, for menus and tests. */
    public List<Weighted.Entry<FishKind>> candidates(CatchContext c) {
        List<Weighted.Entry<FishKind>> out = new ArrayList<>();
        for (FishKind k : kinds) {
            double w = weightOf(k, c);
            if (w > 0) out.add(new Weighted.Entry<>(k, w));
        }
        return out;
    }

    /** The fish on the hook, or null when nothing lives here. {@code roll} is in [0, 1). */
    public FishKind pick(CatchContext c, double roll) {
        return Weighted.pick(candidates(c), roll);
    }
}
