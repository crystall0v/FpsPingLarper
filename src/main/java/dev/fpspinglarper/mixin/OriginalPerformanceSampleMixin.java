package dev.fpspinglarper.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.telemetry.events.PerformanceMetricsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla telemetry should report what the game measured, never this toy's number.
 * No enabling/disabling of reporting, packet hooks, or network code. */
@Mixin(PerformanceMetricsEvent.class)
abstract class OriginalPerformanceSampleMixin {
    @Redirect(method = "takeSample", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;getFps()I"))
    private int fpspinglarper$preserveSample(Minecraft ignored) {
        return VanillaFpsAccess.fpspinglarper$readUnmodifiedFps();
    }
}
