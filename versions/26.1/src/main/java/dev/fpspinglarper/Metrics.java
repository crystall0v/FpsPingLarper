package dev.fpspinglarper;

/** Pure display arithmetic; every argument may come from hand-edited JSON. */
public final class Metrics {
    public static final double DEFAULT_MULTIPLIER = 2.0;
    public static final double MAX_MULTIPLIER = 1000.0;
    public static final int DEFAULT_SUBTRACT_MS = 30;
    public static final int MAX_SUBTRACT_MS = 60000;
    private Metrics() {}
    public static double multiplier(double n) {
        return Double.isFinite(n) ? Math.max(1.0, Math.min(MAX_MULTIPLIER, n)) : DEFAULT_MULTIPLIER;
    }
    public static int subtraction(int n) { return Math.max(0, Math.min(MAX_SUBTRACT_MS, n)); }
    public static int fps(int actual, double factor) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round((double) Math.max(0, actual) * multiplier(factor)));
    }
    /** -1 means not measured. A measured zero is not the same thing. */
    public static int ping(int actual, int subtract) {
        return actual < 0 ? -1 : Math.max(0, actual - subtraction(subtract));
    }
}
