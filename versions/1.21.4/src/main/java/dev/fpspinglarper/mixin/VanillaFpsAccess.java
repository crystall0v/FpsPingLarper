package dev.fpspinglarper.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access solely to preserve the vanilla optional performance sample. */
@Mixin(MinecraftClient.class)
public interface VanillaFpsAccess {
    @Accessor("currentFps")
    static int fpspinglarper$readUnmodifiedFps() { throw new AssertionError("Mixin not applied"); }
}
