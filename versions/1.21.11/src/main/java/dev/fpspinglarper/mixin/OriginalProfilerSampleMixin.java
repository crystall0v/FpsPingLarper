package dev.fpspinglarper.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla JFR profiling should record what the game measured, never this toy's number.
 * No enabling/disabling of reporting, packet hooks, or network code. */
@Mixin(ClientWorld.class)
abstract class OriginalProfilerSampleMixin {
    @Redirect(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/MinecraftClient;getCurrentFps()I"))
    private int fpspinglarper$preserveProfilerSample(MinecraftClient ignored) {
        return VanillaFpsAccess.fpspinglarper$readUnmodifiedFps();
    }
}
