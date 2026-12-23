package com.starfantasy.mirrorboss.client.particle;

import com.starfantasy.mirrorboss.client.DimensionSlashScreenShakeHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public final class DimensionSlashEmitterParticle extends NoRenderParticle {
    private static final int DEFAULT_FINE_LINE_COUNT = 26;
    private static final int DEFAULT_HERO_LINE_COUNT = 5;
    private static final double DEFAULT_EFFECT_RANGE_SCALE = 1.0D;
    private static final int MAX_FINE_LINE_COUNT = 128;
    private static final int MAX_HERO_LINE_COUNT = 64;
    private static final int LINE_SPAWN_TICKS = 9;
    private static final float ENDPOINT_EXTENSION = 0.2F;
    private static final int RELEASE_TICK = 48;
    private static final int TOTAL_TICKS = 78;

    private final float effectRangeScale;
    private final int fineLineCount;
    private final int heroLineCount;
    private boolean released;
    private int fineLinesSpawned;
    private int heroLinesSpawned;
    private double anchorSumX;
    private double anchorSumY;
    private double anchorSumZ;
    private int anchorSamples;
    private Vec3 releaseAnchor;

    public DimensionSlashEmitterParticle(ClientLevel level, double x, double y, double z) {
        this(level, x, y, z, DEFAULT_EFFECT_RANGE_SCALE, DEFAULT_FINE_LINE_COUNT, DEFAULT_HERO_LINE_COUNT);
    }

    public DimensionSlashEmitterParticle(ClientLevel level, double x, double y, double z,
                                         double effectRangeScale, int fineLineCount, int heroLineCount) {
        super(level, x, y, z);
        this.effectRangeScale = (float) Mth.clamp(effectRangeScale, 0.1D, 4.0D);
        this.fineLineCount = Mth.clamp(fineLineCount, 0, MAX_FINE_LINE_COUNT);
        this.heroLineCount = Mth.clamp(heroLineCount, 0, MAX_HERO_LINE_COUNT);
        this.lifetime = TOTAL_TICKS;
        this.hasPhysics = false;
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public void tick() {
        spawnSlashLinesForTick();

        if (this.age < RELEASE_TICK) {
            spawnSuspendedMotes();
        } else if (!this.released) {
            this.released = true;
            this.releaseAnchor = resolveSlashAnchor();
            spawnReleaseBurst(this.releaseAnchor);
        }

        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    private void spawnSlashLinesForTick() {
        int fineDue = Math.min(this.fineLineCount, (this.age + 1) * this.fineLineCount / LINE_SPAWN_TICKS);
        int heroDue = Math.min(this.heroLineCount, (this.age + 3) * this.heroLineCount / LINE_SPAWN_TICKS);

        while (this.fineLinesSpawned < fineDue) {
            spawnLine(false, Mth.nextInt(this.random, 0, 3), this.fineLinesSpawned % 4);
            ++this.fineLinesSpawned;
        }
        while (this.heroLinesSpawned < heroDue) {
            spawnLine(true, Mth.nextInt(this.random, 0, 2), this.heroLinesSpawned % 4);
            ++this.heroLinesSpawned;
        }
    }

    private void spawnLine(boolean heroLine, int delay, int family) {
        float yaw = familyYaw(family) + Mth.nextFloat(this.random, -0.22F, 0.22F);
        Vector3f flat = new Vector3f(Mth.sin(yaw), 0.0F, Mth.cos(yaw)).normalize();
        Vector3f side = new Vector3f(flat.z(), 0.0F, -flat.x()).normalize();
        float range = this.effectRangeScale;
        float halfSpan = Mth.nextFloat(this.random, (heroLine ? 10.0F : 7.5F) * range,
                (heroLine ? 17.0F : 14.0F) * range);
        float topLateral = Mth.nextFloat(this.random, (heroLine ? -7.5F : -9.5F) * range,
                (heroLine ? 7.5F : 9.5F) * range);
        float bottomLateral = Mth.nextFloat(this.random, (heroLine ? -7.5F : -9.5F) * range,
                (heroLine ? 7.5F : 9.5F) * range);
        float topForward = Mth.nextFloat(this.random, -4.5F * range, 4.5F * range);
        float bottomForward = Mth.nextFloat(this.random, -4.5F * range, 4.5F * range);
        float skyHeight = Mth.nextFloat(this.random, (heroLine ? 9.0F : 7.0F) * range,
                (heroLine ? 15.0F : 13.0F) * range);
        float groundDepth = Mth.nextFloat(this.random, (heroLine ? 6.0F : 4.2F) * range,
                (heroLine ? 10.0F : 8.0F) * range);
        Vec3 origin = currentOrigin();

        double startX = origin.x - flat.x() * halfSpan + side.x() * topLateral + flat.x() * topForward;
        double startY = origin.y + skyHeight;
        double startZ = origin.z - flat.z() * halfSpan + side.z() * topLateral + flat.z() * topForward;
        double endX = origin.x + flat.x() * halfSpan + side.x() * bottomLateral + flat.x() * bottomForward;
        double endY = origin.y - groundDepth;
        double endZ = origin.z + flat.z() * halfSpan + side.z() * bottomLateral + flat.z() * bottomForward;

        if (this.random.nextBoolean()) {
            double tx = startX;
            double ty = startY;
            double tz = startZ;
            startX = endX;
            startY = endY;
            startZ = endZ;
            endX = tx;
            endY = ty;
            endZ = tz;
        }

        double baseDirX = endX - startX;
        double baseDirY = endY - startY;
        double baseDirZ = endZ - startZ;
        startX -= baseDirX * ENDPOINT_EXTENSION;
        startY -= baseDirY * ENDPOINT_EXTENSION;
        startZ -= baseDirZ * ENDPOINT_EXTENSION;
        endX += baseDirX * ENDPOINT_EXTENSION;
        endY += baseDirY * ENDPOINT_EXTENSION;
        endZ += baseDirZ * ENDPOINT_EXTENSION;
        recordSlashAnchor((startX + endX) * 0.5D, (startY + endY) * 0.5D, (startZ + endZ) * 0.5D);

        Vector3f dir = new Vector3f((float) (endX - startX), (float) (endY - startY), (float) (endZ - startZ));
        float holdWidth = Mth.nextFloat(this.random, heroLine ? 0.026F : 0.012F, heroLine ? 0.042F : 0.024F);
        float appearWidth = holdWidth * Mth.nextFloat(this.random, heroLine ? 5.5F : 3.4F, heroLine ? 8.2F : 5.6F);
        float burstWidth = holdWidth * Mth.nextFloat(this.random, heroLine ? 7.0F : 2.2F, heroLine ? 11.0F : 4.2F);
        int lineReleaseTick = Math.max(8, RELEASE_TICK - this.age);
        Particle line = new DimensionSlashLineParticle(
                this.level,
                startX,
                startY,
                startZ,
                dir.x(),
                dir.y(),
                dir.z(),
                delay,
                lineReleaseTick,
                holdWidth,
                appearWidth,
                burstWidth,
                heroLine);
        Minecraft.getInstance().particleEngine.add(line);
    }

    private float familyYaw(int family) {
        float baseYaw = currentPlayerYaw();
        return baseYaw + (switch (family & 3) {
            case 0 -> 0.62F;
            case 1 -> 2.38F;
            case 2 -> -0.82F;
            default -> -2.15F;
        });
    }

    private Vec3 currentOrigin() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return new Vec3(this.x, this.y, this.z);
        }
        return new Vec3(player.getX(), player.getY() + 1.1D, player.getZ());
    }

    private float currentPlayerYaw() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0.0F;
        }
        return player.getYRot() * Mth.DEG_TO_RAD;
    }

    private void recordSlashAnchor(double x, double y, double z) {
        this.anchorSumX += x;
        this.anchorSumY += y;
        this.anchorSumZ += z;
        ++this.anchorSamples;
    }

    private Vec3 resolveSlashAnchor() {
        if (this.releaseAnchor != null) {
            return this.releaseAnchor;
        }
        if (this.anchorSamples <= 0) {
            return currentOrigin();
        }
        return new Vec3(
                this.anchorSumX / this.anchorSamples,
                this.anchorSumY / this.anchorSamples,
                this.anchorSumZ / this.anchorSamples);
    }

    private Vector3f randomDirection(float pitchLimit) {
        float yaw = Mth.nextFloat(this.random, 0.0F, Mth.TWO_PI);
        float pitch = Mth.nextFloat(this.random, -pitchLimit, pitchLimit);
        float flat = Mth.cos(pitch);
        return new Vector3f(Mth.sin(yaw) * flat, Mth.sin(pitch), Mth.cos(yaw) * flat).normalize();
    }

    private void spawnSuspendedMotes() {
        if (this.random.nextFloat() > 0.45F) {
            return;
        }

        Vec3 origin = currentOrigin();
        float range = this.effectRangeScale;
        double px = origin.x + Mth.nextFloat(this.random, -7.5F * range, 7.5F * range);
        double py = origin.y + Mth.nextFloat(this.random, -1.0F * range, 3.6F * range);
        double pz = origin.z + Mth.nextFloat(this.random, -7.5F * range, 7.5F * range);
        this.level.addParticle(ParticleTypes.WITCH, px, py, pz, 0.0D, 0.004D, 0.0D);
    }

    private void spawnReleaseBurst(Vec3 origin) {
        DimensionSlashScreenShakeHandler.trigger(10);
        this.level.addParticle(ParticleTypes.FLASH, origin.x, origin.y + 0.3D, origin.z, 0.0D, 0.0D, 0.0D);
        float range = this.effectRangeScale;

        for (int i = 0; i < 34; ++i) {
            Vector3f dir = randomDirection(0.85F);
            float length = Mth.nextFloat(this.random, 3.0F * range, 8.4F * range);
            float width = Mth.nextFloat(this.random, 0.12F, 0.38F);
            Particle ray = new DimensionSlashBurstRayParticle(
                    this.level,
                    origin.x,
                    origin.y + Mth.nextFloat(this.random, -0.3F * range, 1.2F * range),
                    origin.z,
                    dir.x() * length,
                    dir.y() * length,
                    dir.z() * length,
                    width);
            Minecraft.getInstance().particleEngine.add(ray);
        }

    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.NO_RENDER;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            double rangeScale = xSpeed > 0.0D ? xSpeed : DEFAULT_EFFECT_RANGE_SCALE;
            int fineLineCount = decodeLineCount(ySpeed, DEFAULT_FINE_LINE_COUNT, MAX_FINE_LINE_COUNT);
            int heroLineCount = decodeLineCount(zSpeed, DEFAULT_HERO_LINE_COUNT, MAX_HERO_LINE_COUNT);
            return new DimensionSlashEmitterParticle(level, x, y, z, rangeScale, fineLineCount, heroLineCount);
        }
    }

    private static int decodeLineCount(double encodedCount, int fallback, int max) {
        if (encodedCount <= 0.0D || Double.isNaN(encodedCount)) {
            return fallback;
        }
        return Mth.clamp(Mth.floor(encodedCount + 0.5D) - 1, 0, max);
    }
}
