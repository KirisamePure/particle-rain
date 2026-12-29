package pigcart.particlerain.particle;

//? if >= 1.21.9 {
/*import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state./^?>=26.1{^//^level.^//^?}^/QuadParticleRenderState;
*///?} else {
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import com.mojang.blaze3d.vertex.VertexConsumer;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pigcart.particlerain.ParticleSpawner;
import pigcart.particlerain.VersionUtil;
import pigcart.particlerain.config.ParticleData;

import static pigcart.particlerain.config.ConfigManager.getConfig;

public abstract class WeatherParticle extends /*? if >=1.21.9 {*/ /*SingleQuadParticle *//*?} else {*/TextureSheetParticle /*?}*/ {

    protected BlockPos.MutableBlockPos pos;
    protected BlockPos.MutableBlockPos oPos;
    boolean doCollisionAnim = false;
    float oQuadSize;
    // reused every frame. per instance rather than static in case another mod renders particles off-thread
    protected final Quaternionf rotation = new Quaternionf();
    //? if <=1.20.1 {
    private final Vector3f scratchVertex = new Vector3f();
    //?}
    private static final int LIGHT_NOT_CACHED = -1;
    private int cachedLight = LIGHT_NOT_CACHED;

    protected WeatherParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z /*? if >=1.21.9 {*//*,sprite*//*?}*/);
        this.setSprite(sprite);

        this.hasPhysics = false;

        this.setSize(quadSize, quadSize);
        this.lifetime = getConfig().perf.particleDistance * 100;
        this.pos = new BlockPos.MutableBlockPos(x, y, z);
        this.oPos = new BlockPos.MutableBlockPos(x, y, z);

        ParticleSpawner.particleCount++;
    }

    @Override
    public void remove() {
        if (this.isAlive()) ParticleSpawner.particleCount--;
        super.remove();
    }

    @Override
    //? if >=1.21.9 {
    /*public SingleQuadParticle.Layer getLayer() {
    *///?} else {
    public ParticleRenderType getRenderType() {
     //?}
        return ParticleData.RenderType.TRANSLUCENT.get();
    }

    @Override
    public void tick() {
        super.tick();
        cachedLight = LIGHT_NOT_CACHED;
        oQuadSize = quadSize;
        pos.set(x, y, z);
        if (doCollisionAnim) {
            tickCollisionAnim();
        }
    }

    @Override
    public void move(double x, double y, double z) {
        // Sable wraps this method to apply velocity from the intersecting sub-level
        // easy fix is to just ignore it
        if (hasPhysics) {
            super.move(x, y, z);
        } else {
            setPos(this.x + this.xd, this.y + this.yd, this.z + this.zd);
        }
    }

    @Override
    public float getQuadSize(float scaleFactor) {
        return Mth.lerp(scaleFactor, oQuadSize, quadSize);
    }

    // light is sampled from the particle's position, which only changes when it ticks
    @Override
    public int getLightColor(float tickPercent) {
        if (cachedLight == LIGHT_NOT_CACHED) cachedLight = super.getLightColor(tickPercent);
        return cachedLight;
    }

    public abstract void tickCollisionAnim();

    public Quaternionf turnBackfaceFlipways(Quaternionf q, float offsetX, float offsetY, float offsetZ) {
        // the direction the quad is facing, (0, 0, 1) rotated by q
        float normalX = 2 * (q.x * q.z + q.w * q.y);
        float normalY = 2 * (q.y * q.z - q.w * q.x);
        float normalZ = 1 - 2 * (q.x * q.x + q.y * q.y);
        float dot = normalX * offsetX + normalY * offsetY + normalZ * offsetZ;
        return dot > 0 ? q.rotateY(Mth.PI) : q;
    }

    //? if <=1.20.1 {
    protected void renderRotatedQuad(VertexConsumer vertexConsumer, Quaternionf quaternionf, float x, float y, float z, float tickPercent) {
        quaternionf.rotateY(Mth.PI);
        float size = this.getQuadSize(tickPercent);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int lightColor = this.getLightColor(tickPercent);

        addVertex(vertexConsumer, quaternionf, x, y, z, -1.0F, -1.0F, size, u1, v1, lightColor);
        addVertex(vertexConsumer, quaternionf, x, y, z, -1.0F, 1.0F, size, u1, v0, lightColor);
        addVertex(vertexConsumer, quaternionf, x, y, z, 1.0F, 1.0F, size, u0, v0, lightColor);
        addVertex(vertexConsumer, quaternionf, x, y, z, 1.0F, -1.0F, size, u0, v1, lightColor);
    }

    protected void addVertex(VertexConsumer buffer, Quaternionf quaternion, float x, float y, float z, float xOffset, float yOffset, float size, float u, float v, int packedLight) {
        Vector3f vec = scratchVertex.set(xOffset, yOffset, 0.0F).rotate(quaternion).mul(size).add(x, y, z);
        buffer.vertex(vec.x(), vec.y(), vec.z()).uv(u, v).color(rCol, gCol, bCol, alpha).uv2(packedLight).endVertex();
    }
    //?} else if >=1.21.9 {
    /*public void renderRotatedQuad(QuadParticleRenderState h, Quaternionf quaternion, float offsetX, float offsetY, float offsetZ, float tickPercent) {
        this.extractRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
    }
    *///?}
}