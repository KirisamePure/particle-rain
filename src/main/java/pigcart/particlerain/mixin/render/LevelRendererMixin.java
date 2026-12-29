package pigcart.particlerain.mixin.render;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if fabric && 1.21.9 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pigcart.particlerain.particle.render.BehindTranslucentRenderer;
*///?}

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    //? if fabric && 1.21.9 {
    /*// lambda in addMainPass. ordinal 0 is the opaque group and 1 is translucent
    @Inject(method = "method_62214", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;)V"
    ))
    private void beforeTranslucentBlocks(CallbackInfo ci) {
        BehindTranslucentRenderer.copyOpaqueDepth();
    }
    *///?}
}
