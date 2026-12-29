package pigcart.particlerain.mixin.render;

import org.spongepowered.asm.mixin.Mixin;
//? if fabric && 1.21.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import org.spongepowered.asm.mixin.injection.At;
import pigcart.particlerain.particle.render.BehindTranslucentRenderer;

@Mixin(ParticleFeatureRenderer.class)
public class ParticleFeatureRendererMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector$ParticleGroupRenderer;prepare(Lnet/minecraft/client/renderer/feature/ParticleFeatureRenderer$ParticleBufferCache;)Lnet/minecraft/client/renderer/state/QuadParticleRenderState$PreparedBuffers;"
    ))
    private QuadParticleRenderState.PreparedBuffers renderBehindTranslucentBlocks(SubmitNodeCollector.ParticleGroupRenderer instance, ParticleFeatureRenderer.ParticleBufferCache cache, Operation<QuadParticleRenderState.PreparedBuffers> original) {
        QuadParticleRenderState.PreparedBuffers buffers = original.call(instance, cache);
        if (buffers != null) BehindTranslucentRenderer.render(buffers, cache);
        return buffers;
    }
}
*///?} else {
import net.minecraft.client.renderer.LevelRenderer;

// this renderer doesn't exist in other versions, so target something that does and do nothing
@Mixin(LevelRenderer.class)
public class ParticleFeatureRendererMixin {
}
//?}
