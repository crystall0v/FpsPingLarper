package dev.fpspinglarper;
public final class MetricsTest {
    private static int n;
    static void eq(int actual, int expected) {
        if (actual != expected) throw new AssertionError("Expected " + expected + ", got " + actual);
        n++;
    }
    public static void main(String[] args) {
        eq(Metrics.fps(144, 2), 288); eq(Metrics.fps(61, 1.5), 92); eq(Metrics.fps(-7, 3), 0);
        eq(Metrics.fps(42, Double.NaN), 84); eq(Metrics.fps(42, Double.POSITIVE_INFINITY), 84);
        eq(Metrics.fps(42, -7), 42); eq(Metrics.fps(42, 1001), 42000);
        eq(Metrics.fps(Integer.MAX_VALUE, 1000), Integer.MAX_VALUE);
        eq(Metrics.ping(85, 30), 55); eq(Metrics.ping(5, 30), 0); eq(Metrics.ping(0, 90), 0);
        eq(Metrics.ping(-1, 30), -1); eq(Metrics.ping(80,-1), 80); eq(Metrics.ping(65000, 90000), 5000);
        System.out.println("Passed " + n + " display arithmetic checks.");
    }
}
