package net.rasanovum.roxy.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.rasanovum.roxy.compat.RoxyLodEntityOcclusion;
import net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
//? if <=1.19.2 {
/*@Mixin(targets = "net.coderbot.iris.pipeline.PipelineManager", remap = false)
*///?} else {
@Mixin(targets = "net.irisshaders.iris.pipeline.PipelineManager", remap = false)
//?}
public abstract class RoxyIrisPipelineManagerMixin {
    @WrapMethod(method = "destroyPipeline", remap = false, require = 0)
    private void roxy$wrapDestroyPipeline(Operation<Void> original) {
        RoxyLodEntityOcclusion.reset();
        RoxyVoxyRendererReloadCompat.beginIrisPipelineDestroy(this);
        try {
            original.call();
        } finally {
            RoxyVoxyRendererReloadCompat.finishIrisReload();
        }
    }
}
