package dev.fpspinglarper;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen {
    private SettingsScreen() {}
    private static Component t(String suffix) { return Component.translatable("fpspinglarper." + suffix); }
    public static Screen make(Screen parent) {
        var holder = AutoConfig.getConfigHolder(Options.class);
        var c = holder.getConfig();
        var builder = ConfigBuilder.create().setParentScreen(parent).setTitle(t("title"));
        var cat = builder.getOrCreateCategory(t("category"));
        var e = builder.entryBuilder();
        cat.addEntry(e.startTextDescription(t("notice")).build());
        cat.addEntry(e.startBooleanToggle(t("enabled"), c.enabled).setDefaultValue(true)
                .setSaveConsumer(v -> c.enabled = v).build());
        cat.addEntry(e.startBooleanToggle(t("showhud"), c.showHud).setDefaultValue(true)
                .setSaveConsumer(v -> c.showHud = v).build());
        cat.addEntry(e.startDoubleField(t("multiplier"), c.fpsMultiplier).setMin(1.0).setMax(Metrics.MAX_MULTIPLIER)
                .setDefaultValue(Metrics.DEFAULT_MULTIPLIER).setSaveConsumer(v -> c.fpsMultiplier = Metrics.multiplier(v)).build());
        cat.addEntry(e.startIntField(t("subtraction"), c.pingSubtractMs).setMin(0).setMax(Metrics.MAX_SUBTRACT_MS)
                .setDefaultValue(Metrics.DEFAULT_SUBTRACT_MS).setSaveConsumer(v -> c.pingSubtractMs = Metrics.subtraction(v)).build());
        cat.addEntry(e.startBooleanToggle(t("right"), c.rightAligned).setDefaultValue(false)
                .setSaveConsumer(v -> c.rightAligned = v).build());
        cat.addEntry(e.startBooleanToggle(t("background"), c.background).setDefaultValue(true)
                .setSaveConsumer(v -> c.background = v).build());
        return builder.setSavingRunnable(() -> { c.validatePostLoad(); holder.save(); }).build();
    }
}
