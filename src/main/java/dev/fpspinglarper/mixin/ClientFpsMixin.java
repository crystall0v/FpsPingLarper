package dev.fpspinglarper.mixin;

import dev.fpspinglarper.FpsPingLarper;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
abstract class ClientFpsMixin {
    @Inject(method = "getCurrentFps", at = @At("RETURN"), cancellable = true)
    private void fpspinglarper$displayFps(CallbackInfoReturnable<Integer> result) {
        int original = result.getReturnValueI();
        int shown = FpsPingLarper.displayedFps(original);
        if (shown != original) result.setReturnValue(shown);
    }
}
