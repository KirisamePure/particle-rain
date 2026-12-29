package pigcart.particlerain.particle.render;

//? if fabric && 1.21.9 {
/*import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.feature.ParticleFeatureRenderer;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import pigcart.particlerain.ParticleSpawner;
import pigcart.particlerain.VersionUtil;
import pigcart.particlerain.compat.IrisCompat;

import java.util.OptionalDouble;
import java.util.OptionalInt;

import static net.minecraft.client.renderer.RenderPipelines.PARTICLE_SNIPPET;

/// Minecraft draws particles after translucent blocks, which write depth, so weather behind stained glass gets hidden.
/// This keeps a copy of the depth from before translucent blocks were drawn, then uses it to draw only the hidden parts.
/// Everything in front of translucent blocks is still drawn by the usual particle pass.
public class BehindTranslucentRenderer {

    // identical to the vanilla translucent particle pipeline, but separate so weather gets its own particle layer
    public static final RenderPipeline WEATHER_PARTICLE = RenderPipelines.register(
            RenderPipeline.builder(PARTICLE_SNIPPET)
                    .withLocation(VersionUtil.getId("pipeline/particle_weather"))
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build()
    );
    private static final RenderPipeline WEATHER_PARTICLE_BEHIND = RenderPipelines.register(
            RenderPipeline.builder(PARTICLE_SNIPPET)
                    .withLocation(VersionUtil.getId("pipeline/particle_weather_behind"))
                    .withFragmentShader(VersionUtil.getId("core/particle_behind"))
                    .withSampler("TranslucentDepth")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build()
    );
    public static final SingleQuadParticle.Layer LAYER =
            new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, WEATHER_PARTICLE);

    private static GpuTexture opaqueDepth;
    private static GpuTextureView opaqueDepthView;
    private static boolean hasDepth = false;

    /// Call before translucent blocks are drawn
    public static void copyOpaqueDepth() {
        hasDepth = false;
        final Minecraft minecraft = Minecraft.getInstance();
        if (ParticleSpawner.particleCount <= 0
                || minecraft.levelRenderer.getParticlesTarget() != null // fabulous graphics already sorts this out
                || IrisCompat.shadersEnabled() // shader packs control particle ordering themselves
        ) return;
        final RenderTarget main = minecraft.getMainRenderTarget();
        final GpuTexture mainDepth = main.getDepthTexture();
        if (mainDepth == null) return;
        final int width = mainDepth.getWidth(0);
        final int height = mainDepth.getHeight(0);
        final GpuDevice device = RenderSystem.getDevice();
        if (opaqueDepth == null || opaqueDepth.getWidth(0) != width || opaqueDepth.getHeight(0) != height) {
            if (opaqueDepth != null) {
                opaqueDepthView.close();
                opaqueDepth.close();
            }
            opaqueDepth = device.createTexture(() -> "Particle Rain opaque depth",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.DEPTH32, width, height, 1, 1);
            opaqueDepthView = device.createTextureView(opaqueDepth);
        }
        device.createCommandEncoder().copyTextureToTexture(mainDepth, opaqueDepth, 0, 0, 0, 0, 0, width, height);
        hasDepth = true;
    }

    /// Call after particle buffers are prepared, but before any are drawn and change the depth
    public static void render(QuadParticleRenderState.PreparedBuffers buffers, ParticleFeatureRenderer.ParticleBufferCache cache) {
        if (!hasDepth) return;
        final QuadParticleRenderState.PreparedLayer layer = buffers.layers().get(LAYER);
        if (layer == null) return;
        hasDepth = false;
        final Minecraft minecraft = Minecraft.getInstance();
        final RenderTarget main = minecraft.getMainRenderTarget();
        final RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "Particle Rain behind translucent",
                main.getColorTextureView(), OptionalInt.empty(),
                opaqueDepthView, OptionalDouble.empty()
        )) {
            pass.setPipeline(WEATHER_PARTICLE_BEHIND);
            pass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
            pass.setUniform("Fog", RenderSystem.getShaderFog());
            pass.setUniform("DynamicTransforms", buffers.dynamicTransforms());
            pass.bindSampler("Sampler0", minecraft.getTextureManager().getTexture(LAYER.textureAtlasLocation()).getTextureView());
            pass.bindSampler("Sampler2", minecraft.gameRenderer.lightTexture().getTextureView());
            pass.bindSampler("TranslucentDepth", main.getDepthTextureView());
            pass.setVertexBuffer(0, cache.get());
            pass.setIndexBuffer(indices.getBuffer(buffers.indexCount()), indices.type());
            pass.drawIndexed(layer.vertexOffset(), 0, layer.indexCount(), 1);
        }
    }
}
*///?}
