package dev.fpspinglarper;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class FpsPingLarper implements ClientModInitializer {
    private static boolean openRequested;
    // Getters can be called before Fabric initializes the client: return their original answer then.
    private static volatile Options active;
    public static int displayedFps(int real) {
        Options c = active;
        return c != null && c.enabled ? Metrics.fps(real, c.fpsMultiplier) : real;
    }
    public static int displayedLatency(PlayerInfo entry, int real) {
        Options c = active;
        if (c == null || !c.enabled || real < 0) return real;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.hasSingleplayerServer()) return real;
        var player = mc.player;
        var network = mc.getConnection();
        if (player == null || network == null) return real;
        // Compare by exact local player-list entry identity; never change teammates/opponents.
        return network.getPlayerInfo(player.getUUID()) == entry
                ? Metrics.ping(real, c.pingSubtractMs) : real;
    }
    @Override public void onInitializeClient() {
        AutoConfig.register(Options.class, GsonConfigSerializer::new);
        active = AutoConfig.getConfigHolder(Options.class).getConfig();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("fpspinglarper", "metrics"),
                (draw, tick) -> renderHud(draw));
        // Works even without Mod Menu. Wait for the chat screen's own close action.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(literal("fpspinglarper").executes(ctx -> { openRequested = true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openRequested) {
                openRequested = false;
                client.gui.setScreen(SettingsScreen.make(client.gui.screen()));
            }
        });
    }
    private static String cachedLabel;
    private static int lastFps, lastPing;
    private static boolean lastRu;
    static void renderHud(GuiGraphicsExtractor draw) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.hud.isHidden()) return;
        Options c = active;
        if (c == null || !c.enabled || !c.showHud) return;
        int ping = -1;
        if (!mc.hasSingleplayerServer() && mc.getConnection() != null) {
            PlayerInfo row = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (row != null) ping = row.getLatency();
        }
        // Both getters already pass through the mixins; never scale twice.
        int fps = mc.getFps();
        boolean ru = "ru_ru".equals(mc.getLanguageManager().getSelected());
        if (cachedLabel == null || fps != lastFps || ping != lastPing || ru != lastRu) {
            cachedLabel = fps + " FPS  |  " + (ping < 0 ? "—" : ping + (ru ? " мс" : " ms"));
            lastFps = fps; lastPing = ping; lastRu = ru;
        }
        int w = mc.font.width(cachedLabel) + 10;
        int x = c.rightAligned ? Math.max(0, draw.guiWidth() - 4 - w) : 4;
        int y = 4;
        if (c.background) {
            draw.fill(x, y, x + w, y + mc.font.lineHeight + 6, 0xC31B1A21);
            draw.fill(x, y, x + 2, y + mc.font.lineHeight + 6, 0xFFED598B);
        }
        draw.text(mc.font, cachedLabel, x + 5, y + 3, 0xFFF4F3F7);
    }
}
