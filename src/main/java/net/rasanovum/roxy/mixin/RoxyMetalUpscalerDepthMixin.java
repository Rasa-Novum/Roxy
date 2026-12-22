package net.rasanovum.roxy.mixin;

import net.rasanovum.roxy.compat.RoxyMetalUpscalerCompat;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.metalupscaler.compat.DhDepthSource", remap = false)
public abstract class RoxyMetalUpscalerDepthMixin {
    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void roxy$provideVoxyDepth(Matrix4fc mcProjection, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) && RoxyMetalUpscalerCompat.provideVoxyDepth()) {
            cir.setReturnValue(true);
        }
    }
}
