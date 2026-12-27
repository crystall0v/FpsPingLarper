package dev.fpspinglarper;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class FpsPingLarper implements ClientModInitializer {
    private static boolean openRequested;
    // Getters can be called before Fabric initializes the client: return their original answer then.
    private static volatile Options active;
    public static int displayedFps(int real) {
        Options c = active;
        return c != null && c.enabled ? Metrics.fps(real, c.fpsMultiplier) : real;
    }
    /** Preserve the cached debug string and all options; only adjust the leading FPS count for F3. */
    public static String displayedDebugString(String raw) {
        Options c = active;
        if (raw == null || c == null || !c.enabled) return raw;
        int end = raw.indexOf(" fps");
        if (end <= 0 || end > 10) return raw;
        for (int i = 0; i < end; i++) if (raw.charAt(i) < '0' || raw.charAt(i) > '9') return raw;
        try { return displayedFps(Integer.parseInt(raw.substring(0, end))) + raw.substring(end); }
        catch (NumberFormatException invalid) { return raw; }
    }
    public static int displayedLatency(PlayerListEntry entry, int real) {
        Options c = active;
        if (c == null || !c.enabled || real < 0) return real;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.isInSingleplayer()) return real;
        var player = mc.player;
        var network = mc.getNetworkHandler();
        if (player == null || network == null) return real;
        // Compare by exact local player-list entry identity; never change teammates/opponents.
        return network.getPlayerListEntry(player.getUuid()) == entry
                ? Metrics.ping(real, c.pingSubtractMs) : real;
    }
    @Override public void onInitializeClient() {
        AutoConfig.register(Options.class, GsonConfigSerializer::new);
        active = AutoConfig.getConfigHolder(Options.class).getConfig();
        HudRenderCallback.EVENT.register((draw, tick) -> renderHud(draw));
        // Works even without Mod Menu. Wait for the chat screen's own close action.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(literal("fpspinglarper").executes(ctx -> { openRequested = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openRequested) {
                openRequested = false;
                client.setScreen(SettingsScreen.make(client.currentScreen));
            }
        });
    }
    private static String cachedLabel;
    private static int lastFps, lastPing;
    private static boolean lastRu;
    static void renderHud(DrawContext draw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.options.hudHidden) return;
        Options c = active;
        if (c == null || !c.enabled || !c.showHud) return;
        int ping = -1;
        if (!mc.isInSingleplayer() && mc.getNetworkHandler() != null) {
            PlayerListEntry row = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (row != null) ping = row.getLatency();
        }
        // Both getters already pass through the mixins; never scale twice.
        int fps = mc.getCurrentFps();
        boolean ru = "ru_ru".equals(mc.getLanguageManager().getLanguage());
        if (cachedLabel == null || fps != lastFps || ping != lastPing || ru != lastRu) {
            cachedLabel = fps + " FPS  |  " + (ping < 0 ? "—" : ping + (ru ? " мс" : " ms"));
            lastFps = fps; lastPing = ping; lastRu = ru;
        }
        int w = mc.textRenderer.getWidth(cachedLabel) + 10;
        int x = c.rightAligned ? Math.max(0, draw.getScaledWindowWidth() - 4 - w) : 4;
        int y = 4;
        if (c.background) {
            draw.fill(x, y, x + w, y + mc.textRenderer.fontHeight + 6, 0xC31B1A21);
            draw.fill(x, y, x + 2, y + mc.textRenderer.fontHeight + 6, 0xFFED598B);
        }
        draw.drawTextWithShadow(mc.textRenderer, cachedLabel, x + 5, y + 3, 0xFFF4F3F7);
    }
}
