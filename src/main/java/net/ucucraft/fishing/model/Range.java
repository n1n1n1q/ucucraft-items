package net.ucucraft.fishing.model;

/** A closed numeric interval, parsed from {@code "1-3"}, {@code "0.2-1.5"} or a single number. */
public record Range(double min, double max) {

    public Range {
        if (max < min) {
            double swap = min;
            min = max;
            max = swap;
        }
    }

    public static Range parse(String text) {
        String t = text.trim();
        int dash = t.indexOf('-', 1);
        if (dash < 0) {
            double v = Double.parseDouble(t);
            return new Range(v, v);
        }
        return new Range(Double.parseDouble(t.substring(0, dash).trim()), Double.parseDouble(t.substring(dash + 1).trim()));
    }

    /** Linear position of {@code u} in [0, 1] across the range. */
    public double at(double u) {
        return min + (max - min) * u;
    }
}
