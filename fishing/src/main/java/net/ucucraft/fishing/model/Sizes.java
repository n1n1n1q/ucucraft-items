package net.ucucraft.fishing.model;

/**
 * Weight rolls skew toward the light end, so a trophy is rare: {@code u^(skew / (1 + bonus))}
 * places the fish in its range. Stars mark the share of the range it reached.
 */
public final class Sizes {

    private Sizes() {
    }

    public static double roll(Range range, double u, double skew, double bonus) {
        double exponent = skew / (1 + Math.max(0, bonus));
        return round(range.at(Math.pow(Math.clamp(u, 0, 1), exponent)));
    }

    /** 1 below half the range, 2 below 85%, 3 below 97%, 4 (trophy) above. */
    public static int stars(Range range, double kg) {
        double span = range.max() - range.min();
        double share = span <= 0 ? 1 : (kg - range.min()) / span;
        if (share >= 0.97) return 4;
        if (share >= 0.85) return 3;
        if (share >= 0.5) return 2;
        return 1;
    }

    /** Body length in centimetres for a fish of this weight. */
    public static int lengthCm(double kg) {
        return (int) Math.round(46 * Math.cbrt(Math.max(0.001, kg)));
    }

    public static double round(double kg) {
        return kg < 10 ? Math.round(kg * 100) / 100.0 : Math.round(kg * 10) / 10.0;
    }
}
