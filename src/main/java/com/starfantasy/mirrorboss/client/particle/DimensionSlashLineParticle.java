package com.starfantasy.mirrorboss.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public final class DimensionSlashLineParticle extends Particle {
    private static final int APPEAR_TICKS = 3;
    private static final int BURST_TICKS = 5;
    private static final int FADE_TICKS = 9;

    private final double startX;
    private final double startY;
    private final double startZ;
    private final double lineX;
    private final double lineY;
    private final double lineZ;
    private final int delay;
    private final int releaseTick;
    private final float holdWidth;
    private final float appearWidth;
    private final float burstWidth;
    private final boolean heroLine;

    public DimensionSlashLineParticle(ClientLevel level, double x, double y, double z,
                                      double lineX, double lineY, double lineZ,
                                      int delay, int releaseTick, float holdWidth,
                                      float appearWidth, float burstWidth, boolean heroLine) {
        super(level, x, y, z);
        this.lifetime = releaseTick + BURST_TICKS + FADE_TICKS;
        this.hasPhysics = false;
        this.startX = x;
        this.startY = y;
        this.startZ = z;
        this.lineX = lineX;
        this.lineY = lineY;
        this.lineZ = lineZ;
        this.delay = delay;
        this.releaseTick = releaseTick;
        this.holdWidth = holdWidth;
        this.appearWidth = appearWidth;
        this.burstWidth = burstWidth;
        this.heroLine = heroLine;
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public void tick() {
        if (this.age++ > this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        float global = this.age + partialTick;
        float local = global - this.delay;
        if (local < 0.0F) {
            return;
        }

        float width;
        float alpha;
        float lengthScale;
        if (global < this.releaseTick) {
            float appear = smooth(local / APPEAR_TICKS);
            width = Mth.lerp(appear, this.appearWidth, this.holdWidth);
            alpha = Mth.clamp(local / 3.0F, 0.0F, 1.0F);
            lengthScale = Mth.lerp(appear, this.heroLine ? 0.25F : 0.45F, 1.0F);
        } else if (global < this.releaseTick + BURST_TICKS) {
            float t = smooth((global - this.releaseTick) / BURST_TICKS);
            width = Mth.lerp(t, this.holdWidth, this.burstWidth);
            alpha = 1.0F;
            lengthScale = Mth.lerp(t, 1.0F, 1.18F);
        } else {
            float t = Mth.clamp((global - this.releaseTick - BURST_TICKS) / FADE_TICKS, 0.0F, 1.0F);
            float fade = 1.0F - smooth(t);
            width = Mth.lerp(t, this.burstWidth, this.holdWidth * 0.35F);
            alpha = fade;
            lengthScale = Mth.lerp(t, 1.18F, 1.35F);
        }

        if (alpha <= 0.01F || width <= 0.001F) {
            return;
        }

        Vec3 cameraPosition = camera.getPosition();
        Vector3f start = new Vector3f(
                (float) (this.startX - cameraPosition.x()),
                (float) (this.startY - cameraPosition.y()),
                (float) (this.startZ - cameraPosition.z()));
        Vector3f dir = new Vector3f((float) this.lineX, (float) this.lineY, (float) this.lineZ);
        dir.mul(lengthScale);
        Vector3f mid = new Vector3f(start).add(new Vector3f(dir).mul(0.5F));
        Vector3f right = new Vector3f(mid);
        right.cross(dir);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(0.0F, 1.0F, 0.0F);
            right.cross(dir);
        }
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();

        int glowAlpha = alphaInt(alpha * (this.heroLine ? 0.58F : 0.44F));
        int shellAlpha = alphaInt(alpha * (this.heroLine ? 0.76F : 0.62F));
        int coreAlpha = alphaInt(alpha * (this.heroLine ? 1.0F : 0.85F));
        drawBeam(buffer, start, dir, right, width * 3.8F, width * 1.3F, 145, 28, 255, glowAlpha);
        drawBeam(buffer, start, dir, right, width * 1.8F, width * 0.75F, 255, 45, 205, shellAlpha);
        drawBeam(buffer, start, dir, right, width * 0.45F, width * 0.2F, 255, 255, 255, coreAlpha);
    }

    private static void drawBeam(VertexConsumer buffer, Vector3f start, Vector3f dir, Vector3f right,
                                 float startWidth, float endWidth, int red, int green, int blue, int alpha) {
        if (alpha <= 0) {
            return;
        }

        Vector3f end = new Vector3f(start).add(dir);
        Vector3f startRight = new Vector3f(right).mul(startWidth);
        Vector3f endRight = new Vector3f(right).mul(endWidth);
        vertex(buffer, new Vector3f(start).add(startRight), red, green, blue, alpha);
        vertex(buffer, new Vector3f(start).sub(startRight), red, green, blue, alpha);
        vertex(buffer, new Vector3f(end).sub(endRight), red, green, blue, alpha);
        vertex(buffer, new Vector3f(end).add(endRight), red, green, blue, alpha);
    }

    private static void vertex(VertexConsumer buffer, Vector3f point, int red, int green, int blue, int alpha) {
        buffer.vertex(point.x(), point.y(), point.z())
                .color(red, green, blue, alpha)
                .endVertex();
    }

    private static int alphaInt(float value) {
        return Math.max(0, Math.min(255, Math.round(255.0F * value)));
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return DimensionSlashParticleRenderTypes.ADDITIVE_POSITION_COLOR;
    }
}
