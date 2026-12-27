package dev.fpspinglarper.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access solely to preserve the vanilla optional performance sample. */
@Mixin(Minecraft.class)
public interface VanillaFpsAccess {
    @Accessor("fps")
    static int fpspinglarper$readUnmodifiedFps() { throw new AssertionError("Mixin not applied"); }
}
