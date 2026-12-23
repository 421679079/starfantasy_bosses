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

public final class DimensionSlashBurstRayParticle extends Particle {
    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double rayX;
    private final double rayY;
    private final double rayZ;
    private final float width;

    public DimensionSlashBurstRayParticle(ClientLevel level, double x, double y, double z,
                                          double rayX, double rayY, double rayZ, float width) {
        super(level, x, y, z);
        this.lifetime = 7;
        this.hasPhysics = false;
        this.centerX = x;
        this.centerY = y;
        this.centerZ = z;
        this.rayX = rayX;
        this.rayY = rayY;
        this.rayZ = rayZ;
        this.width = width;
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
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        float grow = 1.0F - (1.0F - t) * (1.0F - t);
        float fade = 1.0F - t;
        if (fade <= 0.02F) {
            return;
        }

        Vec3 cameraPosition = camera.getPosition();
        Vector3f start = new Vector3f(
                (float) (this.centerX - cameraPosition.x()),
                (float) (this.centerY - cameraPosition.y()),
                (float) (this.centerZ - cameraPosition.z()));
        Vector3f dir = new Vector3f((float) this.rayX, (float) this.rayY, (float) this.rayZ);
        dir.mul(grow);
        Vector3f right = new Vector3f(start).add(new Vector3f(dir).mul(0.45F));
        right.cross(dir);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(0.0F, 1.0F, 0.0F);
            right.cross(dir);
        }
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();

        drawBeam(buffer, start, dir, right, this.width * 1.7F * fade, this.width * 0.15F * fade,
                175, 25, 255, alpha(fade * 0.48F));
        drawBeam(buffer, start, dir, right, this.width * 0.75F * fade, this.width * 0.05F * fade,
                255, 55, 215, alpha(fade * 0.7F));
        drawBeam(buffer, start, dir, right, this.width * 0.28F * fade, 0.0F,
                255, 255, 255, alpha(fade));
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

    private static int alpha(float value) {
        return Math.max(0, Math.min(255, Math.round(255.0F * value)));
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return DimensionSlashParticleRenderTypes.ADDITIVE_POSITION_COLOR;
    }
}
