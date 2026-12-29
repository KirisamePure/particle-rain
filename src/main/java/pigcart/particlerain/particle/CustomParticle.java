package pigcart.particlerain.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import org.joml.Math;
//? if > 1.20.1 {
/*import pigcart.particlerain.mixin.access.SingleQuadParticleAccessor;
*///?}
//? if >=1.21.9 {
/*import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state./^?>=26.1{^//^level.^//^?}^/QuadParticleRenderState;
import net.minecraft.util.RandomSource;
*///?} else {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.particle.ParticleRenderType;
//?}

import pigcart.particlerain.ParticleLoader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import pigcart.particlerain.WindManager;
import pigcart.particlerain.compat.RainShieldCompat;
import pigcart.particlerain.compat.WindLinkCompat;
import pigcart.particlerain.VersionUtil;
import pigcart.particlerain.config.ParticleData;

import java.util.Set;
import java.util.List;

import static pigcart.particlerain.config.ConfigManager.getConfig;

public class CustomParticle extends WeatherParticle {

    private static final Set<String> dontTintTheseWhenWaterTintDisabled = Set.of(
            "particlerain:rain_0", "particlerain:rain_1", "particlerain:rain_2", "particlerain:rain_3",
            "particlerain:rain_4", "particlerain:rain_5", "particlerain:rain_6", "particlerain:rain_7",
            "particlerain:rain_8", "particlerain:rain_9", "particlerain:rain_10", "particlerain:rain_11",
            "particlerain:rain_12", "particlerain:rain_13", "particlerain:rain_14", "particlerain:rain_15",
            "particlerain:heavy_rain_0", "particlerain:heavy_rain_1","particlerain:heavy_rain_2", "particlerain:heavy_rain_3"
    );
    /// These mods add collision that isn't part of the level's own blocks, so the heightmap doesn't account for it
    private static final boolean HEIGHTMAP_IS_RELIABLE = !VersionUtil.isModLoaded("sable") && !VersionUtil.isModLoaded("valkyrienskies");
    /// Checking more columns than this isn't worth it over raycasting
    private static final int MAX_COLUMNS = 9;

    public ParticleData data;
    public float oCollisionAnimProgress = 1;
    public float collisionAnimProgress = 1;
    public float speed = 0;
    float rotationVariation;
    BlockHitResult collision = null;
    float baseTemp;
    float distance;
    int maxEdgeBounces = 3;
    float baseSize;
    int edgeBounces = 0;

    private static float sizeFor(ParticleData data) {
        float lent = WindLinkCompat.spriteSizeFor(data.id);
        return (lent > 0 ? lent : data.size) * WindLinkCompat.sizeScale(data.id);
    }

    private static TextureAtlasSprite pickSprite(ClientLevel level, ParticleData data) {
        List<String> sprites = WindLinkCompat.spritesFor(data.id);
        if (sprites == null) sprites = data.spriteLocations;
        return VersionUtil.getSprite(VersionUtil.parseId(sprites.get(level.getRandom().nextInt(sprites.size()))));
    }

    public CustomParticle(ClientLevel level, double x, double y, double z, ParticleData data) {
        super(level, x, y, z, pickSprite(level, data));

        this.data = data;
        this.gravity = data.gravity;
        this.yd = (data.spawnPos.equals(ParticleData.SpawnPos.SKY)) ? -gravity : data.bounciness;
        WindManager.applySpawnWind(this, data, level);
        this.baseSize = sizeFor(data);
        this.quadSize = baseSize;
        this.alpha = 0;
        this.hasPhysics = false;
        this.setSize(quadSize, quadSize);
        this.lifetime = getConfig().perf.particleDistance * 100;
        this.pos = new BlockPos.MutableBlockPos(x, y, z);
        this.oPos = new BlockPos.MutableBlockPos(x, y, z);
        this.baseTemp = level.getBiome(this.pos).value().getBaseTemperature();
        this.lifetime = data.lifetime;
        this.rotationVariation = data.rotationAmount * ((random.nextFloat() - 0.5F) * 2.0F);
        if (data.distanceScaling != 0) {
            this.quadSize = getDistanceSize();
        } else {
            this.quadSize = baseSize;
        }
        // when waterTint disabled rain texture uses original color and tint wont work correctly
        if (getConfig().compat.waterTint || !dontTintTheseWhenWaterTintDisabled.contains(this.sprite.contents().name().toString())) {
            data.tintType.applyTint(this, level, this.pos, data);
        }
        if (data.rotationType == ParticleData.RotationType.HORIZONTAL) this.roll = Mth.HALF_PI * level.getRandom().nextInt(4);
        this.oRoll = this.roll;
    }

    public void tick() {
        oQuadSize = quadSize;
        super.tick();
        distance = (float) VersionUtil.camPos(Minecraft.getInstance().gameRenderer.getMainCamera()).distanceTo(new Vec3(x, y, z));
        if (distance > data.spawnPos.renderDistance() + 0.5) {
            remove();
        }
        if (!pos.equals(oPos)) {
            onPositionUpdate();
            oPos.set(pos);
        }
        speed = (float) new Vec3(xd, yd, zd).length();
        tickFading();
        if (data.distanceScaling != 0 && !doCollisionAnim) quadSize = getDistanceSize();
        if (data.rotationAmount != 0) {
            oRoll = roll;
            roll += rotationVariation * speed;
        }
        if (data.animateSprites) {
            int i = (this.age - 1) % (data.spriteLocations.size() - 1);
            String sprite = data.spriteLocations.get(i);
            this.setSprite(VersionUtil.getSprite(VersionUtil.parseId(sprite)));
        }
        // reapply tint to fog particles if the fog color is changing with the weather
        float rainLevel = level.getRainLevel(1);
        if (data.tintType == ParticleData.TintType.FOG && rainLevel > 0 && rainLevel < 1) {
            data.tintType.applyTint(this, level, pos, data);
        }
        WindManager.applyWind(this, data, level);
        tickCollisions();
    }

    public void tickFading() {
        switch (data.fadeType) {
            case IN_AND_OUT -> {
                int halfLife = lifetime / 2;
                this.alpha = (age < halfLife ? (float) age / (halfLife) : (float) (-age + lifetime) / halfLife) * data.opacity;
            }
            case OUT -> {
                int halfLife = lifetime / 2;
                this.alpha = (float) (-age + lifetime) / halfLife * data.opacity;
            }
            case DISTANCE -> {
                float renderDistance = data.spawnPos.renderDistance();
                int falloff = 3;
                float falloffDist = renderDistance / falloff;
                float delta = ((distance + falloffDist) / falloffDist) - falloff;
                alpha = Mth.lerp(Math.clamp(0, 1, delta), data.opacity, 0);
            }
        }
        if (data.rotationType == ParticleData.RotationType.VERTICAL) {
            float angle = getPitchAngleToCamera();
            float newAlpha = -(Math.min(angle, QUARTER_PI) / QUARTER_PI) + 1;
            alpha = Math.min(alpha, newAlpha);
        } else if (data.rotationType == ParticleData.RotationType.HORIZONTAL) {
            float angle = getPitchAngleToCamera();
            float newAlpha = Math.min(angle, 0.4f) / 0.4f;
            alpha = Math.min(alpha, newAlpha);
        }
        alpha *= data.weather.getWeatherLevel(level);
    }
    private static final float QUARTER_PI = 0.7853982f;
    private float getPitchAngleToCamera() {
        Vec3 camPos = VersionUtil.camPos(Minecraft.getInstance().gameRenderer.getMainCamera());
        float offsetX = (float) (this.x - camPos.x());
        float offsetY = (float) (this.y - camPos.y());
        float offsetZ = (float) (this.z - camPos.z());
        float localZ = Vector2f.length(offsetX, offsetZ);
        return Mth.abs(Math.atan2(offsetY, localZ));
    }

    public static boolean weatherNotAllowed(Level level, BlockPos blockPos) {
        return RainShieldCompat.cancelRain(level, blockPos);
    }
    public boolean climateChanged() {
        return !getConfig().compat.crossBiomeBorder
                && level.getBiome(pos).value().getBaseTemperature() != baseTemp
                && !data.precipitation.contains(VersionUtil.getPrecipitationAt(level, level.getBiome(pos), pos));
    }

    public void onPositionUpdate() {
        if (climateChanged() || weatherNotAllowed(level, pos)
        ) {
            doCollisionAnim = true;
            return;
        }

        BlockState state = level.getBlockState(pos);
        boolean ignoresBlock = getConfig().compat.weatherIgnoreBlocks.contains(state.getBlockHolder());
        boolean isInFluid = !level.getFluidState(pos).isEmpty();

        if (!ignoresBlock || isInFluid) {
            if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
                this.remove();
            }
        }
    }

    /// True if the path only crosses blocks above the highest non-air block of every column, so can't hit anything
    private boolean isPathAboveSurface(Vec3 start, Vec3 end) {
        if (!HEIGHTMAP_IS_RELIABLE) return false;
        final double margin = 1.0E-5; // raycasts extend very slightly past each end
        int minX = Mth.floor(Math.min(start.x, end.x) - margin);
        int maxX = Mth.floor(Math.max(start.x, end.x) + margin);
        int minZ = Mth.floor(Math.min(start.z, end.z) - margin);
        int maxZ = Mth.floor(Math.max(start.z, end.z) + margin);
        if ((long) (maxX - minX + 1) * (maxZ - minZ + 1) > MAX_COLUMNS) return false;
        int minY = Mth.floor(Math.min(start.y, end.y) - margin);
        for (int blockX = minX; blockX <= maxX; blockX++) {
            for (int blockZ = minZ; blockZ <= maxZ; blockZ++) {
                int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, blockX, blockZ);
                // empty columns, unloaded chunks, and servers that send blank heightmaps
                if (height == 0 || height == -1 || height <= VersionUtil.getMinY(level)) return false;
                if (minY < height) return false;
            }
        }
        return true;
    }

    public void tickCollisions() {
        if (doCollisionAnim || (xd == 0 && yd == 0 && zd == 0)) return;
        Vec3 deltaMotion = new Vec3(xd, yd, zd);
        float length = (float) (quadSize + deltaMotion.length());
        Vec3 quadCenterPos = new Vec3(x, y, z);
        Vec3 quadEdgePos = deltaMotion.normalize().multiply(length, length, length).add(x, y, z);
        if (isPathAboveSurface(quadCenterPos, quadEdgePos)) return;
        final BlockHitResult hitResult = level.clip(VersionUtil.getClipContext(quadCenterPos, quadEdgePos));
        if (!hitResult.getType().equals(HitResult.Type.MISS)) {
            onCollision(hitResult);
        }
    }

    public void onCollision(BlockHitResult hitResult) {

        BlockState state = level.getBlockState(hitResult.getBlockPos());
        if(getConfig().compat.weatherIgnoreBlocks.contains(state.getBlockHolder())) {
            return;
        }

        if (!state.getFluidState().isSource() && data.bounciness != 0) {
            final Vector3f normal = hitResult.getDirection().step();
            final float bounciness = data.bounciness * speed * 6;
            if (normal.y == 0) {
                if (edgeBounces++ >= maxEdgeBounces) doCollisionAnim = true; // prevents getting stuck
                this.yd += 0.5 * bounciness; // always try to move up, mimics wind rising over a hill or obstacle
            }
            this.xd += normal.x * bounciness;
            this.yd += normal.y * bounciness;
            this.zd += normal.z * bounciness;
        } else {
            collision = hitResult;
            doCollisionAnim = true;
        }
    }

    public void tickCollisionAnim() {
        float distanceTravelled = speed;
        oCollisionAnimProgress = collisionAnimProgress;
        collisionAnimProgress -= distanceTravelled;
        if (!data.rotationType.equals(ParticleData.RotationType.RELATIVE_VELOCITY)) {
            quadSize = Math.max(quadSize - distanceTravelled, 0);
        }
        if (collisionAnimProgress <= 0) { remove(); }
    }

    public float getDistanceSize() {
        float scaledSize = baseSize * distance * data.distanceScaling;
        float size = baseSize + scaledSize;
        if (data.distanceScaling != 1) return size;
        // distanceScaling 1 means the particle is always the same size on the screen. scaling by fov ensures that remains true.
        float max = 70; // i prefer it to not trigger for sprint/speed. capping at 70 is... good enough. mostlys
        float fov = Math.min(VersionUtil.getFOV(), max) / max;
        return size * fov;
    }

    @Override
    //? if >=1.21.9 {
    /*public SingleQuadParticle.Layer getLayer() {
        return data.renderType.get();
    }
    *///?} else {
    public ParticleRenderType getRenderType() {
        return data.renderType.get();
    }
    //?}

    @Override
    //~ if >=1.21.9 'render(VertexConsumer' -> 'extract(QuadParticleRenderState'
    public void render(VertexConsumer h, Camera camera, float tickPercent) {
        data.rotationType.render(h, camera, tickPercent, this);
    }

    //~ if >=1.21.9 VertexConsumer -> QuadParticleRenderState {
    public void renderVerticalQuad(VertexConsumer h, Camera camera, float tickPercent) {
        Vec3 camPos = VersionUtil.camPos(camera);
        float offsetX = (float) (Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
        float offsetY = (float) (Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
        float offsetZ = (float) (Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());

        Quaternionf quaternion = rotation.rotationY(Math.atan2(offsetX, offsetZ));
        quaternion.rotateZ(Mth.lerp(tickPercent, this.oRoll, this.roll));
        turnBackfaceFlipways(quaternion, offsetX, offsetY, offsetZ);
        this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
    }

    public void renderRelativeVelocityQuad(VertexConsumer h, Camera camera, float tickPercent) {
        final Vec3 camD = Minecraft.getInstance().getCameraEntity().getDeltaMovement();
        renderVelocityQuad(h, camera, tickPercent, (float) (this.xd - camD.x), (float) (this.yd - camD.y), (float) (this.zd - camD.z));
    }

    public void renderWorldVelocityQuad(VertexConsumer h, Camera camera, float tickPercent) {
        renderVelocityQuad(h, camera, tickPercent, (float) xd, (float) yd, (float) zd);
    }

    public void renderVelocityQuad(VertexConsumer h, Camera camera, float tickPercent, float motionX, float motionY, float motionZ) {
        Vec3 camPos = VersionUtil.camPos(camera);
        float offsetX = (float) (Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
        float offsetY = (float) (Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
        float offsetZ = (float) (Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());
        float speedSquared = motionX * motionX + motionY * motionY + motionZ * motionZ;
        velocityRotation(rotation, motionX, motionY, motionZ, speedSquared, offsetX, offsetY, offsetZ);
        // decide particle length from speed or collision progress
        float stretchFactor = Math.clamp(0.25F, 1.0F, speedSquared);
        if (doCollisionAnim) {
            float collisionProg = Mth.lerp(tickPercent, oCollisionAnimProgress, collisionAnimProgress);
            if (collisionProg < stretchFactor) stretchFactor = collisionProg;
        }
        // bung it in the oven
        renderSquishyRotatedQuad(h, rotation, offsetX, offsetY, offsetZ, tickPercent, stretchFactor);
    }

    /// Points the quad along the velocity and turns it around that axis to face the camera.
    /// Runs for every rain particle every frame, so it works in plain floats to avoid allocating vectors.
    static void velocityRotation(Quaternionf dest, float motionX, float motionY, float motionZ, float speedSquared, float offsetX, float offsetY, float offsetZ) {
        // angle between the velocity and straight up. assume falling if there's no usable velocity
        float cos = -1;
        if (Float.isFinite(speedSquared) && speedSquared > 1.0e-20F) {
            cos = Math.clamp(-1.0F, 1.0F, motionY / Math.sqrt(speedSquared));
        }
        float sin = Math.sqrt(1 - cos * cos);
        // horizontal axis perpendicular to the velocity
        float axisX = 1;
        float axisZ = 0;
        float horizontalSquared = motionX * motionX + motionZ * motionZ;
        if (Float.isFinite(horizontalSquared) && horizontalSquared > 1.0e-20F) {
            float inverseLength = 1 / Math.sqrt(horizontalSquared);
            axisX = -motionZ * inverseLength;
            axisZ = motionX * inverseLength;
        }
        // camera offset rotated so the velocity points up
        float dot = (axisX * offsetX + axisZ * offsetZ) * (1 - cos);
        float localX = offsetX * cos - axisZ * offsetY * sin + axisX * dot;
        float localZ = offsetZ * cos + axisX * offsetY * sin + axisZ * dot;
        // rotate by the negative angle using half angle identities
        float halfSin = Math.sqrt((1 - cos) * 0.5F);
        float halfCos = Math.sqrt((1 + cos) * 0.5F);
        dest.set(-axisX * halfSin, 0, -axisZ * halfSin, halfCos);
        dest.rotateY(Math.atan2(localX, localZ) + Mth.PI);
    }

    public void renderCameraCopyQuad(VertexConsumer h, Camera camera, float tickPercent) {
        Vec3 camPos = VersionUtil.camPos(camera);
        float offsetX = (float) (Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
        float offsetY = (float) (Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
        float offsetZ = (float) (Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());

        Quaternionf quaternion = rotation.set(camera.rotation());
        if (roll != 0) quaternion.rotateZ(Mth.lerp(tickPercent, oRoll, roll));
        //? if <= 1.20.1 {
        quaternion.rotateY(Mth.PI);
        //?}
        this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
    }

    public void renderHorizontalQuad(VertexConsumer h, Camera camera, float tickPercent) {
        Vec3 camPos = VersionUtil.camPos(camera);
        float offsetX = (float) (Mth.lerp(tickPercent, this.xo, this.x) - camPos.x());
        float offsetY = (float) (Mth.lerp(tickPercent, this.yo, this.y) - camPos.y());
        float offsetZ = (float) (Mth.lerp(tickPercent, this.zo, this.z) - camPos.z());

        Quaternionf quaternion = rotation.rotationX(-Mth.HALF_PI);
        if (roll != 0) quaternion.rotateZ(Mth.lerp(tickPercent, oRoll, roll));
        turnBackfaceFlipways(quaternion, offsetX, offsetY, offsetZ);
        this.renderRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
    }

    private void renderSquishyRotatedQuad(VertexConsumer h, Quaternionf quaternion, float x, float y, float z, float tickPercent, float squish) {
        //? if >=1.21.9 {
        /*this.extractRotatedQuad(h, quaternion, x, y, z, tickPercent);
        // doesnt seem to be an easy way to dig into a particles size now.
        *///?} else {
        float size = this.getQuadSize(tickPercent);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int color = this.getLightColor(tickPercent);
        this.renderVertex(h, quaternion, x, y, z,  1.0F, -squish, size, u1, v1, color);
        this.renderVertex(h, quaternion, x, y, z,  1.0F,  squish, size, u1, v0, color);
        this.renderVertex(h, quaternion, x, y, z, -1.0F,  squish, size, u0, v0, color);
        this.renderVertex(h, quaternion, x, y, z, -1.0F, -squish, size, u0, v1, color);
        //?}
    }
    //~ }

    //? if >=1.21.9 {
    /*public void renderRotatedQuad(QuadParticleRenderState h, Quaternionf quaternion, float offsetX, float offsetY, float offsetZ, float tickPercent) {
        this.extractRotatedQuad(h, quaternion, offsetX, offsetY, offsetZ, tickPercent);
    }
    *///?}

    //? if <1.21.9 {
    private void renderVertex(VertexConsumer buffer, Quaternionf quaternion, float x, float y, float z, float xOffset, float yOffset, float quadSize, float u, float v, int packedLight) {
        //? if <= 1.20.1 {
        addVertex(buffer, quaternion, x, y, z, xOffset, yOffset, quadSize, u, v, packedLight);
        //?} else {
        /*SingleQuadParticleAccessor p = (SingleQuadParticleAccessor) this;
        p.callRenderVertex(buffer, quaternion, x, y, z, xOffset, yOffset, quadSize, u, v, packedLight);
        *///?}
    }
    //?}

    // TODO complex particle type provider
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        ParticleData data;

        public Provider(ParticleData data) {
            this.data = data;
        }

        public Particle createParticle(SimpleParticleType parameters, ClientLevel level, double x, double y, double z, double velocityX, double velocityY, double velocityZ/*? if >=1.21.9 {*//*, RandomSource random*//*?}*/) {
            // grab latest particle options before spawning particle
            data = ParticleLoader.particles.get(data.id);
            return new CustomParticle(level, x, y, z, data);
        }
    }
}
