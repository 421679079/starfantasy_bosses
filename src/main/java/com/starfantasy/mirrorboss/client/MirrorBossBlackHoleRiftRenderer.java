package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossBlackHoleRiftEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class MirrorBossBlackHoleRiftRenderer extends EntityRenderer<MirrorBossBlackHoleRiftEntity> {
    private static final ResourceLocation TEXTURE =
            StarFantasyBossesMod.id("textures/entity/black_hole.png");
    private static final float TAU = (float) (Math.PI * 2.0D);
    private static final int SPHERE_RINGS = 14;
    private static final int SPHERE_SEGMENTS = 36;
    private static final int BAND_SEGMENTS = 96;

    public MirrorBossBlackHoleRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(MirrorBossBlackHoleRiftEntity entity, Frustum frustum,
                                double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public void render(MirrorBossBlackHoleRiftEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        renderVisual(entity, entityYaw, partialTick, poseStack, buffer);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    public static void renderVisual(MirrorBossBlackHoleRiftEntity entity, float entityYaw, float partialTick,
                                    PoseStack poseStack, MultiBufferSource buffer) {
        float age = entity.tickCount + partialTick;
        float alpha = entity.getVisualAlpha(partialTick);
        float visualSize = entity.getVisualSize(partialTick);
        if (alpha <= 0.01F || visualSize <= 0.01F) {
            return;
        }

        float pulse = 1.0F + 0.03F * Mth.sin(age * 0.12F + entity.getSeed());
        float scale = visualSize * pulse;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        poseStack.scale(scale, scale, scale);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer core = buffer.getBuffer(MirrorBossBlackHoleRiftRenderTypes.blackHoleSurface());
        VertexConsumer overlay = buffer.getBuffer(MirrorBossBlackHoleRiftRenderTypes.blackHoleOverlay());

        renderCore(core, matrix, alpha);
        renderGlowSphere(overlay, matrix, 0.58F, 0.12F, 0.42F, 1.00F, alpha * 0.28F);
        renderGlowSphere(overlay, matrix, 0.74F, 0.05F, 0.24F, 0.82F, alpha * 0.13F);
        renderAccretionBands(overlay, matrix, age, entity.getSeed(), alpha);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossBlackHoleRiftEntity entity) {
        return TEXTURE;
    }

    private static void renderCore(VertexConsumer consumer, Matrix4f matrix, float alpha) {
        renderSphere(consumer, matrix, 0.46F, 0.0F, 0.0F, 0.0F, alpha, true);
    }

    private static void renderGlowSphere(VertexConsumer consumer, Matrix4f matrix, float radius,
                                         float red, float green, float blue, float alpha) {
        renderSphere(consumer, matrix, radius, red, green, blue, alpha, false);
    }

    private static void renderSphere(VertexConsumer consumer, Matrix4f matrix, float radius,
                                     float red, float green, float blue, float alpha, boolean core) {
        for (int ring = 0; ring < SPHERE_RINGS; ring++) {
            float theta0 = -Mth.HALF_PI + Mth.PI * ring / SPHERE_RINGS;
            float theta1 = -Mth.HALF_PI + Mth.PI * (ring + 1) / SPHERE_RINGS;
            for (int segment = 0; segment < SPHERE_SEGMENTS; segment++) {
                float phi0 = TAU * segment / SPHERE_SEGMENTS;
                float phi1 = TAU * (segment + 1) / SPHERE_SEGMENTS;
                Point3 p00 = spherePoint(theta0, phi0, radius);
                Point3 p01 = spherePoint(theta0, phi1, radius);
                Point3 p11 = spherePoint(theta1, phi1, radius);
                Point3 p10 = spherePoint(theta1, phi0, radius);

                sphereVertex(consumer, matrix, p00, radius, red, green, blue, alpha, core);
                sphereVertex(consumer, matrix, p01, radius, red, green, blue, alpha, core);
                sphereVertex(consumer, matrix, p11, radius, red, green, blue, alpha, core);
                sphereVertex(consumer, matrix, p10, radius, red, green, blue, alpha, core);
            }
        }
    }

    private static void renderAccretionBands(VertexConsumer consumer, Matrix4f matrix,
                                             float age, float seed, float alpha) {
        float phase = seed * 0.01F + Mth.sin(age * 0.06F + seed) * 0.08F;
        float bandPulse = 0.88F + 0.12F * Mth.sin(age * 0.14F + seed * 0.31F);
        float tilt = -0.08F;
        renderBand(consumer, matrix, 0.48F, 1.24F, 0.0F, tilt, phase,
                0.22F, 0.58F, 1.00F, alpha * 0.74F * bandPulse);
        renderBand(consumer, matrix, 0.50F, 0.94F, 0.0F, tilt, phase + 0.8F,
                0.90F, 1.00F, 1.00F, alpha * 0.92F * bandPulse);
        renderBand(consumer, matrix, 0.62F, 1.55F, 0.0F, tilt + 0.03F, -phase * 0.5F,
                0.12F, 0.32F, 0.82F, alpha * 0.42F * bandPulse);
    }

    private static void renderBand(VertexConsumer consumer, Matrix4f matrix,
                                   float innerRadius, float outerRadius, float halfHeight,
                                   float tilt, float phase,
                                   float red, float green, float blue, float alpha) {
        for (int i = 0; i < BAND_SEGMENTS; i++) {
            float a0 = TAU * i / BAND_SEGMENTS + phase;
            float a1 = TAU * (i + 1) / BAND_SEGMENTS + phase;
            float wave = 0.82F + 0.18F * Mth.sin(a0 * 3.0F - phase * 4.0F);
            float localAlpha = alpha * wave;

            float planeY0 = Mth.sin(a0 * 2.0F + phase) * halfHeight;
            float planeY1 = Mth.sin(a1 * 2.0F + phase) * halfHeight;
            Point3 p00 = bandPoint(a0, innerRadius, planeY0, tilt);
            Point3 p01 = bandPoint(a1, innerRadius, planeY1, tilt);
            Point3 p11 = bandPoint(a1, outerRadius, planeY1, tilt);
            Point3 p10 = bandPoint(a0, outerRadius, planeY0, tilt);
            vertex(consumer, matrix, p00, red, green, blue, localAlpha * 1.18F);
            vertex(consumer, matrix, p01, red, green, blue, localAlpha * 1.18F);
            vertex(consumer, matrix, p11, red * 0.62F, green * 0.78F, blue, localAlpha * 0.72F);
            vertex(consumer, matrix, p10, red * 0.62F, green * 0.78F, blue, localAlpha * 0.72F);
        }
    }

    private static Point3 spherePoint(float theta, float phi, float radius) {
        float cosTheta = Mth.cos(theta);
        return new Point3(
                Mth.cos(phi) * cosTheta * radius,
                Mth.sin(theta) * radius,
                Mth.sin(phi) * cosTheta * radius);
    }

    private static Point3 bandPoint(float angle, float y, float z, float tilt) {
        float x = Mth.cos(angle) * y;
        float baseZ = Mth.sin(angle) * y;
        float sinTilt = Mth.sin(tilt);
        float cosTilt = Mth.cos(tilt);
        return new Point3(x, z * cosTilt - baseZ * sinTilt, baseZ * cosTilt + z * sinTilt);
    }

    private static void sphereVertex(VertexConsumer consumer, Matrix4f matrix, Point3 point, float radius,
                                     float red, float green, float blue, float alpha, boolean core) {
        float rim = Mth.clamp((Mth.sqrt(point.x * point.x + point.z * point.z) / radius - 0.45F) / 0.55F, 0.0F, 1.0F);
        float top = Mth.clamp(point.y / radius * 0.5F + 0.5F, 0.0F, 1.0F);
        if (core) {
            float shade = 0.006F + rim * rim * 0.020F + top * 0.006F;
            vertex(consumer, matrix, point, shade * 0.16F, shade * 0.26F, shade, alpha);
            return;
        }

        float glowAlpha = alpha * (0.18F + rim * rim * 0.92F);
        vertex(consumer, matrix, point, red, green, blue, glowAlpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Point3 point,
                               float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, point.x, point.y, point.z)
                .color(Mth.clamp(red, 0.0F, 1.0F), Mth.clamp(green, 0.0F, 1.0F),
                        Mth.clamp(blue, 0.0F, 1.0F), Mth.clamp(alpha, 0.0F, 1.0F))
                .endVertex();
    }

    private record Point3(float x, float y, float z) {
    }
}
