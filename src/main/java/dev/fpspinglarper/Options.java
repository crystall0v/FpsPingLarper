package dev.fpspinglarper;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;

@Config(name = "fpspinglarper")
public final class Options implements ConfigData {
    public volatile boolean enabled = true;
    public volatile boolean showHud = true;
    public volatile double fpsMultiplier = Metrics.DEFAULT_MULTIPLIER;
    public volatile int pingSubtractMs = Metrics.DEFAULT_SUBTRACT_MS;
    public volatile boolean rightAligned = false;
    public volatile boolean background = true;
    @Override public void validatePostLoad() {
        fpsMultiplier = Metrics.multiplier(fpsMultiplier);
        pingSubtractMs = Metrics.subtraction(pingSubtractMs);
    }
}
