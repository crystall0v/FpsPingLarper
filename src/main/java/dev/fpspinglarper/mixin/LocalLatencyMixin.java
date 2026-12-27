package dev.fpspinglarper.mixin;

import dev.fpspinglarper.FpsPingLarper;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListEntry.class)
abstract class LocalLatencyMixin {
    @Inject(method = "getLatency", at = @At("RETURN"), cancellable = true)
    private void fpspinglarper$displayLatency(CallbackInfoReturnable<Integer> result) {
        int original = result.getReturnValueI();
        int shown = FpsPingLarper.displayedLatency((PlayerListEntry)(Object)this, original);
        if (shown != original) result.setReturnValue(shown);
    }
}
