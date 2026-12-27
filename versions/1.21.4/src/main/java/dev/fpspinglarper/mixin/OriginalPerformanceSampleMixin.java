package dev.fpspinglarper.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.telemetry.PerformanceMetricsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla telemetry should report what the game measured, never this toy's number.
 * No enabling/disabling of reporting, packet hooks, or network code. */
@Mixin(PerformanceMetricsEvent.class)
abstract class OriginalPerformanceSampleMixin {
    @Redirect(method = "sample", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MinecraftClient;getCurrentFps()I"))
    private int fpspinglarper$preserveSample(MinecraftClient ignored) {
        return VanillaFpsAccess.fpspinglarper$readUnmodifiedFps();
    }
}
