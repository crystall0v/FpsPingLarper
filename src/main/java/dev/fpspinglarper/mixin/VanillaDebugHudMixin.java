package dev.fpspinglarper.mixin;

import dev.fpspinglarper.FpsPingLarper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 1.21.4 uses a separate raw cached FPS string rather than getCurrentFps() for F3. */
@Mixin(DebugHud.class)
abstract class VanillaDebugHudMixin {
    @Redirect(method = "getLeftText", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/MinecraftClient;fpsDebugString:Ljava/lang/String;"),
            require = 2)
    private String fpspinglarper$displayDebugString(MinecraftClient client) {
        return FpsPingLarper.displayedDebugString(client.fpsDebugString);
    }
}
